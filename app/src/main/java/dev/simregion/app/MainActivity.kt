package dev.simregion.app

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import dev.simregion.app.core.manager.SimRepository
import dev.simregion.app.core.model.DiagnosticReport
import dev.simregion.app.core.model.OperationOutcome
import dev.simregion.app.core.model.ProbeResult
import dev.simregion.app.ui.components.AnalogueBottomTabBar
import dev.simregion.app.ui.components.SimRegionTab
import dev.simregion.app.ui.screens.DeviceScreen
import dev.simregion.app.ui.screens.DiagnosticsScreen
import dev.simregion.app.ui.screens.RegionScreen
import dev.simregion.app.ui.screens.SlotsScreen
import dev.simregion.app.ui.theme.AnalogueColors
import dev.simregion.app.ui.theme.SimRegionTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import rikka.shizuku.Shizuku

class MainActivity : ComponentActivity() {
    private var refreshTick by mutableIntStateOf(0)
    private var lastProbe by mutableStateOf<ProbeResult?>(null)
    private var lastOutcome by mutableStateOf<OperationOutcome?>(null)
    private var requestedTab by mutableStateOf<SimRegionTab?>(null)

    private val phonePermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            requestShizukuIfAvailable()
        } else {
            Toast.makeText(this, "需要电话状态权限以读取已激活 SIM 卡槽。", Toast.LENGTH_LONG).show()
        }
        refreshTick++
    }

    private val shizukuPermissionListener = Shizuku.OnRequestPermissionResultListener { _, result ->
        if (result != PackageManager.PERMISSION_GRANTED) {
            Toast.makeText(this, "未授予 Shizuku 权限，仅可只读查看状态。", Toast.LENGTH_LONG).show()
        }
        refreshTick++
    }

    private val shizukuBinderReceivedListener = Shizuku.OnBinderReceivedListener {
        if (SimRepository.hasPhoneStatePermission(this)) {
            requestShizukuIfAvailable()
        }
        refreshTick++
    }

    private val shizukuBinderDeadListener = Shizuku.OnBinderDeadListener {
        refreshTick++
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        Shizuku.addRequestPermissionResultListener(shizukuPermissionListener)
        Shizuku.addBinderReceivedListener(shizukuBinderReceivedListener)
        Shizuku.addBinderDeadListener(shizukuBinderDeadListener)
        applyTabIntent(intent)

        if (!SimRepository.hasPhoneStatePermission(this)) {
            phonePermissionLauncher.launch(Manifest.permission.READ_PHONE_STATE)
        } else {
            requestShizukuIfAvailable()
        }

        setContent {
            SimRegionTheme {
                val scope = rememberCoroutineScope()
                var currentTab by rememberSaveable { mutableStateOf(requestedTab ?: SimRegionTab.SLOTS) }
                var selectedSubId by rememberSaveable { mutableIntStateOf(-1) }
                var targetCountryCode by rememberSaveable { mutableStateOf("") }
                var isBusy by mutableStateOf(false)
                var isProbing by mutableStateOf(false)

                val pendingTab = requestedTab
                LaunchedEffect(pendingTab) {
                    if (pendingTab != null) {
                        currentTab = pendingTab
                        requestedTab = null
                    }
                }

                val sims = androidx.compose.runtime.remember(refreshTick) {
                    SimRepository.readSimSlots(this)
                }
                val report: DiagnosticReport = androidx.compose.runtime.remember(refreshTick, lastProbe, sims) {
                    SimRepository.buildDiagnostics(this, sims, lastProbe)
                }
                val selectedSim = sims.find { it.subId == selectedSubId }
                    ?: sims.find { it.isDefaultData }
                    ?: sims.firstOrNull()

                // Auto-run non-mutating runtime probe once when entering Diagnostics with Shizuku ready
                LaunchedEffect(currentTab, report.shizukuRunning, report.shizukuPermissionGranted) {
                    if (currentTab == SimRegionTab.DIAGNOSTICS
                        && report.shizukuRunning
                        && report.shizukuPermissionGranted
                        && lastProbe == null
                        && !isProbing
                    ) {
                        isProbing = true
                        val probe = withContext(Dispatchers.IO) {
                            SimRepository.runRuntimeProbe(this@MainActivity)
                        }
                        lastProbe = probe
                        refreshTick++
                        isProbing = false
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(AnalogueColors.Paper)
                ) {
                    Box(modifier = Modifier.weight(1f)) {
                        when (currentTab) {
                            SimRegionTab.SLOTS -> SlotsScreen(
                                report = report,
                                selectedSim = selectedSim,
                                lastOutcome = lastOutcome,
                                isBusy = isBusy,
                                onSelectSim = { subId ->
                                    selectedSubId = subId
                                    targetCountryCode = ""
                                },
                                onGoToRegion = { currentTab = SimRegionTab.REGION },
                                onGoToDiagnostics = { currentTab = SimRegionTab.DIAGNOSTICS },
                                onRequestPhonePermission = {
                                    phonePermissionLauncher.launch(Manifest.permission.READ_PHONE_STATE)
                                },
                                onRequestShizukuPermission = { requestShizukuIfAvailable() },
                                onOpenShizuku = { openShizukuApp() },
                                onRefresh = { refreshTick++ }
                            )

                            SimRegionTab.REGION -> RegionScreen(
                                report = report,
                                selectedSim = selectedSim,
                                targetCountryCode = targetCountryCode,
                                isBusy = isBusy,
                                onSelectSim = { subId ->
                                    selectedSubId = subId
                                    targetCountryCode = ""
                                },
                                onTargetCodeChange = { targetCountryCode = it },
                                onApply = {
                                    val sim = selectedSim ?: return@RegionScreen
                                    val iso = targetCountryCode
                                    isBusy = true
                                    scope.launch {
                                        val outcome = withContext(Dispatchers.IO) {
                                            SimRepository.applyCountry(this@MainActivity, sim.subId, iso)
                                        }
                                        lastOutcome = outcome
                                        Toast.makeText(
                                            this@MainActivity,
                                            outcome.message,
                                            Toast.LENGTH_LONG
                                        ).show()
                                        refreshTick++
                                        isBusy = false
                                    }
                                },
                                onRestore = {
                                    val sim = selectedSim ?: return@RegionScreen
                                    isBusy = true
                                    scope.launch {
                                        val outcome = withContext(Dispatchers.IO) {
                                            SimRepository.restoreCountry(this@MainActivity, sim.subId)
                                        }
                                        lastOutcome = outcome
                                        Toast.makeText(
                                            this@MainActivity,
                                            outcome.message,
                                            Toast.LENGTH_LONG
                                        ).show()
                                        refreshTick++
                                        isBusy = false
                                    }
                                }
                            )

                            SimRegionTab.DIAGNOSTICS -> DiagnosticsScreen(
                                report = report,
                                isProbing = isProbing,
                                onRunProbe = {
                                    isProbing = true
                                    scope.launch {
                                        val probe = withContext(Dispatchers.IO) {
                                            SimRepository.runRuntimeProbe(this@MainActivity)
                                        }
                                        lastProbe = probe
                                        val msg = if (probe.ok) {
                                            "链路探测通过，方法 ${probe.carrierConfigMethod}。"
                                        } else {
                                            "链路探测失败，${probe.error ?: "请检查 Shizuku"}。"
                                        }
                                        Toast.makeText(this@MainActivity, msg, Toast.LENGTH_LONG).show()
                                        refreshTick++
                                        isProbing = false
                                    }
                                },
                                onCopyJson = {
                                    copyToClipboard("SimRegion Diagnostics JSON", report.toPrettyJson())
                                },
                                onRequestPhonePermission = {
                                    phonePermissionLauncher.launch(Manifest.permission.READ_PHONE_STATE)
                                },
                                onRequestShizukuPermission = { requestShizukuIfAvailable() },
                                onOpenShizuku = { openShizukuApp() }
                            )

                            SimRegionTab.DEVICE -> DeviceScreen(report = report)
                        }
                    }

                    AnalogueBottomTabBar(
                        selectedTab = currentTab,
                        onSelect = { currentTab = it }
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        applyTabIntent(intent)
        refreshTick++
    }

    override fun onResume() {
        super.onResume()
        refreshTick++
    }

    private fun applyTabIntent(intent: Intent?) {
        val tab = intent?.getStringExtra("tab")?.lowercase() ?: return
        requestedTab = when (tab) {
            "slots" -> SimRegionTab.SLOTS
            "region" -> SimRegionTab.REGION
            "diagnostics", "diag" -> SimRegionTab.DIAGNOSTICS
            "device" -> SimRegionTab.DEVICE
            else -> null
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        Shizuku.removeRequestPermissionResultListener(shizukuPermissionListener)
        Shizuku.removeBinderReceivedListener(shizukuBinderReceivedListener)
        Shizuku.removeBinderDeadListener(shizukuBinderDeadListener)
    }

    private fun requestShizukuIfAvailable() {
        runCatching {
            if (Shizuku.pingBinder()
                && Shizuku.checkSelfPermission() != PackageManager.PERMISSION_GRANTED
            ) {
                Shizuku.requestPermission(0)
            }
        }
    }

    private fun openShizukuApp() {
        val intent = SimRepository.launchShizukuIntent(this)
        if (intent != null) {
            startActivity(intent)
        } else {
            Toast.makeText(this, "未找到已安装的 Shizuku 应用。", Toast.LENGTH_SHORT).show()
        }
    }

    private fun copyToClipboard(label: String, content: String) {
        val clipboard = getSystemService(ClipboardManager::class.java)
        if (clipboard != null) {
            clipboard.setPrimaryClip(ClipData.newPlainText(label, content))
            Toast.makeText(this, "已复制结构化 JSON 诊断报告。", Toast.LENGTH_SHORT).show()
        }
    }
}
