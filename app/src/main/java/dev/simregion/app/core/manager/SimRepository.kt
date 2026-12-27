package dev.simregion.app.core.manager

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.telephony.SubscriptionManager
import android.telephony.TelephonyManager
import dev.simregion.app.BuildConfig
import dev.simregion.app.core.compat.CountryOverrideCoordinator
import dev.simregion.app.core.data.GlobalMccTable
import dev.simregion.app.core.model.CheckState
import dev.simregion.app.core.model.DiagnosticCheck
import dev.simregion.app.core.model.DiagnosticReport
import dev.simregion.app.core.model.OperationOutcome
import dev.simregion.app.core.model.ProbeResult
import dev.simregion.app.core.model.SimSlotSnapshot
import rikka.shizuku.Shizuku
import java.util.Locale

/**
 * Single source of truth for SIM inventory, Shizuku status, runtime diagnostics,
 * and structured JSON reporting across UI and external exports.
 */
object SimRepository {
    private const val SHIZUKU_PACKAGE = "moe.shizuku.privileged.api"

    fun hasPhoneStatePermission(context: Context): Boolean =
        context.checkSelfPermission(Manifest.permission.READ_PHONE_STATE) ==
            PackageManager.PERMISSION_GRANTED

    fun isShizukuInstalled(context: Context): Boolean = runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.packageManager.getPackageInfo(
                SHIZUKU_PACKAGE,
                PackageManager.PackageInfoFlags.of(0)
            )
        } else {
            @Suppress("DEPRECATION")
            context.packageManager.getPackageInfo(SHIZUKU_PACKAGE, 0)
        }
        true
    }.getOrDefault(false)

    fun isShizukuRunning(): Boolean = runCatching {
        Shizuku.pingBinder()
    }.getOrDefault(false)

    fun isShizukuPermissionGranted(): Boolean = runCatching {
        Shizuku.pingBinder() && !Shizuku.isPreV11() &&
            Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED
    }.getOrDefault(false)

    fun getShizukuUid(): Int = runCatching {
        if (Shizuku.pingBinder()) Shizuku.getUid() else -1
    }.getOrDefault(-1)

    fun launchShizukuIntent(context: Context): Intent? =
        context.packageManager.getLaunchIntentForPackage(SHIZUKU_PACKAGE)

    fun readSimSlots(context: Context): List<SimSlotSnapshot> {
        if (!hasPhoneStatePermission(context)) return emptyList()
        val subscriptions = runCatching {
            context.getSystemService(SubscriptionManager::class.java)
                ?.activeSubscriptionInfoList
                .orEmpty()
        }.getOrDefault(emptyList())

        val telephony = context.getSystemService(TelephonyManager::class.java)
            ?: return emptyList()
        val defaultDataSubId = SubscriptionManager.getDefaultDataSubscriptionId()

        return subscriptions.mapNotNull { info ->
            runCatching {
                val subId = info.subscriptionId
                if (!SubscriptionManager.isValidSubscriptionId(subId) || info.simSlotIndex < 0) {
                    return@runCatching null
                }
                val phone = telephony.createForSubscriptionId(subId)
                val numeric = phone.simOperator.orEmpty()
                val mcc = if (numeric.length >= 3) numeric.substring(0, 3) else ""
                val mnc = if (numeric.length > 3) numeric.substring(3) else ""
                val inferred = GlobalMccTable.strictCountryIsoForOperator(numeric)
                    ?.uppercase(Locale.ROOT)
                val restoreTarget = CountryOverrideCoordinator
                    .restoreTarget(context, subId, numeric)
                    ?.uppercase(Locale.ROOT)

                SimSlotSnapshot(
                    slotNumber = info.simSlotIndex + 1,
                    subId = subId,
                    carrierName = info.carrierName?.toString()?.takeIf { it.isNotBlank() }
                        ?: phone.networkOperatorName.orEmpty().ifBlank { "未知运营商" },
                    simCountryIso = phone.simCountryIso.orEmpty().uppercase(Locale.ROOT),
                    networkCountryIso = phone.networkCountryIso.orEmpty().uppercase(Locale.ROOT),
                    operatorNumeric = numeric,
                    mcc = mcc,
                    mnc = mnc,
                    inferredPhysicalIso = inferred,
                    hasRestoreSnapshot = CountryOverrideCoordinator.hasSnapshot(context, subId),
                    restoreTargetIso = restoreTarget,
                    isDefaultData = subId == defaultDataSubId,
                    isReady = phone.simState == TelephonyManager.SIM_STATE_READY
                )
            }.getOrNull()
        }.sortedBy { it.slotNumber }
    }

    fun buildDiagnostics(
        context: Context,
        sims: List<SimSlotSnapshot>,
        probeResult: ProbeResult?
    ): DiagnosticReport {
        val phoneGranted = hasPhoneStatePermission(context)
        val shizukuInstalled = isShizukuInstalled(context)
        val shizukuRunning = isShizukuRunning()
        val shizukuGranted = isShizukuPermissionGranted()
        val shizukuUid = getShizukuUid()

        val checks = listOf(
            DiagnosticCheck(
                code = "D_01",
                title = "电话状态权限",
                detail = if (phoneGranted) {
                    "已授权读取已激活 SIM 槽位与运营商数字编码。"
                } else {
                    "需要 READ_PHONE_STATE 以读取卡槽列表与国家码。"
                },
                metric = if (phoneGranted) "GRANTED" else "DENIED",
                state = if (phoneGranted) CheckState.PASS else CheckState.FAIL
            ),
            DiagnosticCheck(
                code = "D_02",
                title = "Shizuku 服务通道",
                detail = when {
                    shizukuRunning -> "Binder 存活，当前宿主 UID ${if (shizukuUid >= 0) shizukuUid else "--"}。"
                    shizukuInstalled -> "已安装 Shizuku，但服务尚未启动。"
                    else -> "未检测到 Shizuku，请先安装并通过无线调试或 ADB 启动。"
                },
                metric = when {
                    shizukuRunning -> "UID $shizukuUid"
                    shizukuInstalled -> "STOPPED"
                    else -> "MISSING"
                },
                state = when {
                    shizukuRunning -> CheckState.PASS
                    shizukuInstalled -> CheckState.WARN
                    else -> CheckState.FAIL
                }
            ),
            DiagnosticCheck(
                code = "D_03",
                title = "Shizuku 授权状态",
                detail = if (shizukuGranted) {
                    "已获得短时 UserService 绑定权限。"
                } else if (shizukuRunning) {
                    "Shizuku 正在运行，等待用户授予本应用权限。"
                } else {
                    "需先启动 Shizuku 后申请授权。"
                },
                metric = if (shizukuGranted) "AUTH OK" else "UNAUTH",
                state = if (shizukuGranted) CheckState.PASS else if (shizukuRunning) CheckState.WARN else CheckState.FAIL
            ),
            DiagnosticCheck(
                code = "D_04",
                title = "Android 17 委托链路",
                detail = when {
                    probeResult == null -> "尚未执行实时探测，点击下方按钮验证 am instrument 与权限委托。"
                    probeResult.ok -> "探测通过，方法签名 ${probeResult.carrierConfigMethod}。"
                    else -> "探测失败，${probeResult.error ?: "请检查 Shizuku 与设备兼容性"}。"
                },
                metric = when {
                    probeResult == null -> "IDLE"
                    probeResult.ok -> "UID ${probeResult.instrumentationUid}"
                    else -> "ERROR"
                },
                state = when {
                    probeResult == null -> CheckState.PENDING
                    probeResult.ok -> CheckState.PASS
                    else -> CheckState.FAIL
                }
            ),
            DiagnosticCheck(
                code = "D_05",
                title = "全球 MCC 安全还原表",
                detail = "内置 ${GlobalMccTable.supportedMccCount()} 组单一国家 MCC 映射，仅写入非持久键，绝不传空清除。",
                metric = "${GlobalMccTable.supportedMccCount()} MCC",
                state = CheckState.PASS
            )
        )

        return DiagnosticReport(
            packageName = BuildConfig.APPLICATION_ID,
            versionName = BuildConfig.VERSION_NAME,
            versionCode = BuildConfig.VERSION_CODE,
            deviceModel = "${Build.MANUFACTURER} ${Build.MODEL}".trim(),
            androidRelease = Build.VERSION.RELEASE ?: "unknown",
            apiLevel = Build.VERSION.SDK_INT,
            phonePermissionGranted = phoneGranted,
            shizukuInstalled = shizukuInstalled,
            shizukuRunning = shizukuRunning,
            shizukuPermissionGranted = shizukuGranted,
            shizukuUid = shizukuUid,
            sims = sims,
            checks = checks,
            probeResult = probeResult,
            generatedAtEpochMs = System.currentTimeMillis()
        )
    }

    fun runRuntimeProbe(context: Context): ProbeResult = runCatching {
        val json = CountryOverrideCoordinator.probe(context)
        ProbeResult(
            ok = json.optBoolean("ok", false),
            instrumentationUid = json.optInt("instrumentationUid", -1),
            carrierConfigMethod = json.optString("carrierConfigMethod", "unknown"),
            apiLevel = json.optInt("apiLevel", Build.VERSION.SDK_INT),
            rawMessage = json.optString("message", "")
        )
    }.getOrElse { error ->
        ProbeResult(
            ok = false,
            instrumentationUid = -1,
            carrierConfigMethod = "unavailable",
            apiLevel = Build.VERSION.SDK_INT,
            rawMessage = "",
            error = error.message ?: error.javaClass.simpleName
        )
    }

    fun applyCountry(context: Context, subId: Int, countryCode: String): OperationOutcome {
        val start = System.currentTimeMillis()
        return runCatching {
            val json = CountryOverrideCoordinator.apply(context, subId, countryCode)
            OperationOutcome(
                ok = true,
                action = "apply",
                subId = subId,
                targetIso = countryCode.uppercase(Locale.ROOT),
                verifiedIso = json.optString("verifiedIso", countryCode).uppercase(Locale.ROOT),
                reloadObserved = json.optBoolean("reloadObserved", false),
                message = "系统国家码已切换为 ${countryCode.uppercase(Locale.ROOT)}。",
                elapsedMs = System.currentTimeMillis() - start
            )
        }.getOrElse { error ->
            OperationOutcome(
                ok = false,
                action = "apply",
                subId = subId,
                targetIso = countryCode.uppercase(Locale.ROOT),
                verifiedIso = "",
                reloadObserved = false,
                message = error.message ?: error.javaClass.simpleName,
                elapsedMs = System.currentTimeMillis() - start
            )
        }
    }

    fun restoreCountry(context: Context, subId: Int): OperationOutcome {
        val start = System.currentTimeMillis()
        return runCatching {
            val json = CountryOverrideCoordinator.restore(context, subId)
            val restored = json.optString("verifiedIso", "").uppercase(Locale.ROOT)
            OperationOutcome(
                ok = true,
                action = "restore",
                subId = subId,
                targetIso = restored,
                verifiedIso = restored,
                reloadObserved = json.optBoolean("reloadObserved", true),
                message = "已还原系统国家码为 $restored，其余运营商配置未改动。",
                elapsedMs = System.currentTimeMillis() - start
            )
        }.getOrElse { error ->
            OperationOutcome(
                ok = false,
                action = "restore",
                subId = subId,
                targetIso = "",
                verifiedIso = "",
                reloadObserved = false,
                message = error.message ?: error.javaClass.simpleName,
                elapsedMs = System.currentTimeMillis() - start
            )
        }
    }
}
