package dev.simregion.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.simregion.app.core.data.RegionCatalog
import dev.simregion.app.core.model.DiagnosticReport
import dev.simregion.app.core.model.OperationOutcome
import dev.simregion.app.core.model.SimSlotSnapshot
import dev.simregion.app.ui.components.BlackPillButton
import dev.simregion.app.ui.components.EyebrowHeader
import dev.simregion.app.ui.components.FootnoteBlock
import dev.simregion.app.ui.components.MainPixelDisplay
import dev.simregion.app.ui.components.OutlinePillButton
import dev.simregion.app.ui.theme.AnalogueColors
import dev.simregion.app.ui.theme.AnalogueType

@Composable
fun SlotsScreen(
    report: DiagnosticReport,
    selectedSim: SimSlotSnapshot?,
    lastOutcome: OperationOutcome?,
    isBusy: Boolean,
    onSelectSim: (Int) -> Unit,
    onGoToRegion: () -> Unit,
    onGoToDiagnostics: () -> Unit,
    onRequestPhonePermission: () -> Unit,
    onRequestShizukuPermission: () -> Unit,
    onOpenShizuku: () -> Unit,
    onRefresh: () -> Unit
) {
    val activeIso = selectedSim?.simCountryIso?.takeIf { it.matches(Regex("[A-Z]{2}")) } ?: "--"
    val activeRegionName = if (activeIso == "--") "未读取" else RegionCatalog.displayNameFor(activeIso)
    val eyebrowLeft = selectedSim?.let { "${it.slotCode} / SUB %02d".format(it.subId) } ?: "SIM_00 / STANDBY"
    val eyebrowRight = when {
        report.isReadyForWrite -> "Shizuku 已就绪"
        !report.phonePermissionGranted -> "缺少电话权限"
        !report.shizukuRunning -> "Shizuku 未启动"
        else -> "等待 Shizuku 授权"
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AnalogueColors.Paper)
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(top = 14.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(22.dp)
    ) {
        // Eyebrow + Analogue two-line declarative headline
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            EyebrowHeader(monoLeft = eyebrowLeft, zhRight = eyebrowRight)
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = selectedSim?.let { "卡槽 ${it.slotNumber}。" } ?: "卡槽待机。",
                    style = AnalogueType.HeroTitle
                )
                Text(
                    text = if (selectedSim != null) {
                        "$activeRegionName，$activeIso。"
                    } else {
                        "等待读取已激活 SIM。"
                    },
                    style = AnalogueType.HeroSubtitle
                )
            }
        }

        // Signature 10:9 Hardware Display Module
        MainPixelDisplay(
            selectedSim = selectedSim,
            shizukuReady = report.shizukuRunning && report.shizukuPermissionGranted,
            shizukuUid = report.shizukuUid,
            apiLevel = report.apiLevel,
            simCount = report.activeSimCount
        )

        // Inline setup guidance when Phone permission or Shizuku is not ready
        if (!report.isReadyForWrite) {
            SetupGuideCard(
                report = report,
                onRequestPhonePermission = onRequestPhonePermission,
                onRequestShizukuPermission = onRequestShizukuPermission,
                onOpenShizuku = onOpenShizuku,
                onRefresh = onRefresh
            )
        }

        // Last operation banner (concise, monochrome)
        if (lastOutcome != null) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(AnalogueColors.Sweep)
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = if (lastOutcome.ok) "LAST OP · OK" else "LAST OP · ERR",
                        style = AnalogueType.MonoCode,
                        color = AnalogueColors.Ink
                    )
                    Text(
                        text = "${lastOutcome.elapsedMs} MS",
                        style = AnalogueType.MonoEyebrow
                    )
                }
                Text(text = lastOutcome.message, style = AnalogueType.RowBody, color = AnalogueColors.Ink)
            }
        }

        // Section bar: Active SIM list (styled after Screen 1's bottom spec list)
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    Text(
                        text = "卡槽 ${report.activeSimCount}",
                        style = AnalogueType.RowTitle
                    )
                    Text(
                        text = "已覆盖 ${report.overriddenCount}",
                        style = AnalogueType.RowBody
                    )
                    Text(
                        text = "快照 ${report.snapshotCount}",
                        style = AnalogueType.RowBody
                    )
                }
                Text(
                    text = "刷新",
                    style = AnalogueType.LabelZh,
                    color = AnalogueColors.Ink,
                    modifier = Modifier.clickable(enabled = !isBusy) { onRefresh() }
                )
            }

            HorizontalDivider(thickness = 0.5.dp, color = AnalogueColors.Rule)

            if (report.sims.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 22.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = if (!report.phonePermissionGranted) {
                            "尚未授予电话状态权限，无法列出已激活卡槽。"
                        } else {
                            "当前设备未检测到已激活的 SIM 卡。"
                        },
                        style = AnalogueType.RowBody
                    )
                    Text(
                        text = "插入 SIM 卡并授权后，双卡将分别独立显示。",
                        style = AnalogueType.Footnote
                    )
                }
            } else {
                report.sims.forEach { sim ->
                    SimSlotRow(
                        sim = sim,
                        selected = sim.subId == selectedSim?.subId,
                        enabled = !isBusy,
                        onClick = { onSelectSim(sim.subId) }
                    )
                    HorizontalDivider(thickness = 0.5.dp, color = AnalogueColors.Rule)
                }
            }
        }

        // Quick action capsules
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinePillButton(
                text = "链路诊断",
                onClick = onGoToDiagnostics,
                modifier = Modifier.weight(1f)
            )
            BlackPillButton(
                text = "选择伪装地区",
                onClick = onGoToRegion,
                enabled = selectedSim != null && !isBusy,
                modifier = Modifier.weight(1.35f)
            )
        }

        FootnoteBlock(
            notes = listOf(
                "¹ 本应用仅修改系统报告的 SIM 国家码，不改动实体 SIM、MCC/MNC、IMSI 或运营商名称。",
                "² 配置为非持久覆盖，重启、SIM 刷新或系统更新后可能失效。"
            )
        )
    }
}

@Composable
private fun SimSlotRow(
    sim: SimSlotSnapshot,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit
) {
    val iso = sim.simCountryIso.takeIf { it.matches(Regex("[A-Z]{2}")) } ?: "--"
    val net = sim.networkCountryIso.takeIf { it.matches(Regex("[A-Z]{2}")) } ?: "--"

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 66.dp)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "%02d".format(sim.slotNumber),
            style = AnalogueType.MonoCode,
            color = if (selected) AnalogueColors.Ink else AnalogueColors.Mute,
            modifier = Modifier.width(26.dp)
        )

        // Monochrome SIM hardware badge (object stand-in, zero emoji)
        Box(
            modifier = Modifier
                .size(width = 40.dp, height = 36.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(if (selected) AnalogueColors.Ink else AnalogueColors.Sweep)
                .border(
                    width = 0.75.dp,
                    color = if (selected) AnalogueColors.Ink else AnalogueColors.Rule,
                    shape = RoundedCornerShape(8.dp)
                ),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = iso,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Medium,
                fontSize = 12.sp,
                color = if (selected) Color.White else AnalogueColors.Ink
            )
        }

        Spacer(Modifier.width(12.dp))

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = sim.carrierName,
                    style = AnalogueType.RowTitle,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (sim.isDefaultData) {
                    Text(
                        text = "数据卡",
                        style = AnalogueType.Footnote,
                        color = AnalogueColors.Ink,
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(AnalogueColors.Sweep)
                            .padding(horizontal = 5.dp, vertical = 1.dp)
                    )
                }
            }
            Text(
                text = "编号 ${sim.operatorNumeric.ifBlank { "--" }} · 网络 $net · ${if (sim.isOverridden) "已覆盖" else "原始值"}",
                style = AnalogueType.RowBody,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Spacer(Modifier.width(10.dp))

        Column(horizontalAlignment = Alignment.End) {
            Text(
                text = iso,
                fontFamily = FontFamily.SansSerif,
                fontWeight = FontWeight.Medium,
                fontSize = 19.sp,
                color = AnalogueColors.Ink
            )
            Text(
                text = if (selected) "ACTIVE" else "SUB ${sim.subId}",
                style = AnalogueType.MonoEyebrow,
                color = if (selected) AnalogueColors.Ink else AnalogueColors.Mute
            )
        }
    }
}

@Composable
private fun SetupGuideCard(
    report: DiagnosticReport,
    onRequestPhonePermission: () -> Unit,
    onRequestShizukuPermission: () -> Unit,
    onOpenShizuku: () -> Unit,
    onRefresh: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .border(0.75.dp, AnalogueColors.Ink, RoundedCornerShape(16.dp))
            .background(AnalogueColors.Paper)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("SETUP REQUIRED", style = AnalogueType.MonoCode, color = AnalogueColors.Ink)
            Text("启动前准备", style = AnalogueType.LabelZh)
        }

        val guideMessage = when {
            !report.phonePermissionGranted ->
                "第一步，授予电话状态权限以读取已激活 SIM 卡槽与运营商编码。"
            !report.shizukuInstalled ->
                "未检测到 Shizuku，请先安装 Shizuku 并通过无线调试或 ADB 启动。"
            !report.shizukuRunning ->
                "已安装 Shizuku，但后台服务未启动。打开 Shizuku 启动服务后点击刷新。"
            else ->
                "Shizuku 正在运行，授予本应用一次权限即可在 Android 17 安全写入国家码。"
        }
        Text(text = guideMessage, style = AnalogueType.RowBody, color = AnalogueColors.Ink)

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            when {
                !report.phonePermissionGranted -> {
                    BlackPillButton(
                        text = "授予电话权限",
                        onClick = onRequestPhonePermission,
                        modifier = Modifier.weight(1f)
                    )
                }
                !report.shizukuRunning -> {
                    if (report.shizukuInstalled) {
                        BlackPillButton(
                            text = "打开 Shizuku",
                            onClick = onOpenShizuku,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    OutlinePillButton(
                        text = "刷新检测",
                        onClick = onRefresh,
                        modifier = Modifier.weight(1f)
                    )
                }
                !report.shizukuPermissionGranted -> {
                    BlackPillButton(
                        text = "请求 Shizuku 授权",
                        onClick = onRequestShizukuPermission,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinePillButton(
                        text = "刷新",
                        onClick = onRefresh,
                        modifier = Modifier.width(92.dp)
                    )
                }
            }
        }
    }
}
