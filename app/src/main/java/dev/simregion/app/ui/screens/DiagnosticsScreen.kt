package dev.simregion.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.simregion.app.core.model.CheckState
import dev.simregion.app.core.model.DiagnosticCheck
import dev.simregion.app.core.model.DiagnosticReport
import dev.simregion.app.ui.components.BlackPillButton
import dev.simregion.app.ui.components.DiagnosticPixelDisplay
import dev.simregion.app.ui.components.EyebrowHeader
import dev.simregion.app.ui.components.FloatingActionDock
import dev.simregion.app.ui.components.FootnoteBlock
import dev.simregion.app.ui.components.OutlinePillButton
import dev.simregion.app.ui.theme.AnalogueColors
import dev.simregion.app.ui.theme.AnalogueType

@Composable
fun DiagnosticsScreen(
    report: DiagnosticReport,
    isProbing: Boolean,
    onRunProbe: () -> Unit,
    onCopyJson: () -> Unit,
    onRequestPhonePermission: () -> Unit,
    onRequestShizukuPermission: () -> Unit,
    onOpenShizuku: () -> Unit
) {
    val passed = report.checks.count { it.state == CheckState.PASS }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(AnalogueColors.Paper)
            .statusBarsPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(top = 14.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // Top eyebrow + Screen 3 declarative title
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                EyebrowHeader(
                    monoLeft = "DIAG / API ${report.apiLevel}",
                    zhRight = "已通过 $passed / ${report.checks.size} 项"
                )
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(text = "链路诊断。", style = AnalogueType.HeroTitle)
                    Text(text = "五段式权限与接口校验。", style = AnalogueType.HeroSubtitle)
                }
            }

            // Screen 3 signature black pixel display (3-column telemetry + 5-stage curve)
            DiagnosticPixelDisplay(
                apiLevel = report.apiLevel,
                shizukuReady = report.shizukuRunning && report.shizukuPermissionGranted,
                probeOk = report.probeResult?.ok,
                checks = report.checks
            )

            // D_01 .. D_05 Pipeline spec list
            Column {
                report.checks.forEach { check ->
                    val actionLabel: String? = when {
                        check.code == "D_01" && !report.phonePermissionGranted -> "授权"
                        check.code == "D_02" && !report.shizukuRunning && report.shizukuInstalled -> "打开"
                        check.code == "D_03" && report.shizukuRunning && !report.shizukuPermissionGranted -> "申请"
                        else -> null
                    }
                    val actionHandler: (() -> Unit)? = when {
                        check.code == "D_01" && !report.phonePermissionGranted -> onRequestPhonePermission
                        check.code == "D_02" && !report.shizukuRunning && report.shizukuInstalled -> onOpenShizuku
                        check.code == "D_03" && report.shizukuRunning && !report.shizukuPermissionGranted -> onRequestShizukuPermission
                        else -> null
                    }
                    DiagnosticStageRow(
                        check = check,
                        actionLabel = actionLabel,
                        onAction = actionHandler
                    )
                    HorizontalDivider(thickness = 0.5.dp, color = AnalogueColors.Rule)
                }
            }

            // Live JSON preview snippet (ApkToolSkills structured-JSON philosophy)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(AnalogueColors.Sweep)
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("SCHEMA", style = AnalogueType.MonoCode, color = AnalogueColors.Ink)
                    Text(report.schemaVersion, style = AnalogueType.MonoEyebrow)
                }
                Text(
                    text = "结构化 JSON 输出与配套 CLI 及 Skills 共用同一事实源，便于排障与自动化检测。",
                    style = AnalogueType.Footnote
                )
            }

            FootnoteBlock(
                notes = listOf(
                    "¹ Android 17 及部分厂商固件拦截 shell UID 直接调用 overrideConfig，链路探测可验证短时 instrumentation 委托是否可用。",
                    "² Android 14 及以下会在启动前检查是否已有其他 shell 权限委托，避免干扰其他工具。"
                )
            )
        }

        // Bottom floating capsule bar
        FloatingActionDock(modifier = Modifier.align(Alignment.BottomCenter)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinePillButton(
                    text = "复制 JSON",
                    onClick = onCopyJson,
                    modifier = Modifier.weight(0.85f)
                )
                BlackPillButton(
                    text = if (isProbing) "探测中" else "运行链路自检",
                    onClick = onRunProbe,
                    enabled = report.shizukuRunning && report.shizukuPermissionGranted && !isProbing,
                    modifier = Modifier.weight(1.35f)
                )
            }
        }
    }
}

@Composable
private fun DiagnosticStageRow(
    check: DiagnosticCheck,
    actionLabel: String?,
    onAction: (() -> Unit)?
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 66.dp)
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = check.code,
            style = AnalogueType.MonoCode,
            color = if (check.state == CheckState.PASS) AnalogueColors.Ink else AnalogueColors.Mute,
            modifier = Modifier
                .width(44.dp)
                .padding(top = 2.dp)
        )

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(text = check.title, style = AnalogueType.RowTitle)
                if (check.state == CheckState.PASS) {
                    Text(
                        text = "通过",
                        style = AnalogueType.Footnote,
                        color = Color.White,
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(AnalogueColors.Ink)
                            .padding(horizontal = 6.dp, vertical = 1.dp)
                    )
                }
            }
            Text(
                text = check.detail,
                style = AnalogueType.RowBody,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }

        Spacer(Modifier.width(10.dp))

        Column(
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = check.metric,
                style = AnalogueType.MonoCode,
                color = if (check.state == CheckState.PASS) AnalogueColors.Ink else AnalogueColors.Sub
            )
            if (actionLabel != null && onAction != null) {
                Text(
                    text = actionLabel,
                    style = AnalogueType.LabelZh,
                    color = AnalogueColors.Ink,
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(AnalogueColors.Sweep)
                        .clickable { onAction() }
                        .padding(horizontal = 8.dp, vertical = 2.dp)
                )
            } else {
                Text(
                    text = check.state.zhLabel,
                    style = AnalogueType.Footnote
                )
            }
        }
    }
}
