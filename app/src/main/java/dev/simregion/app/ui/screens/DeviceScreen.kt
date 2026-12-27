package dev.simregion.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.simregion.app.core.data.GlobalMccTable
import dev.simregion.app.core.model.DiagnosticReport
import dev.simregion.app.ui.components.EyebrowHeader
import dev.simregion.app.ui.components.FootnoteBlock
import dev.simregion.app.ui.components.RatingPlateCard
import dev.simregion.app.ui.components.ReadoutStrip
import dev.simregion.app.ui.components.SimSwatchTray
import dev.simregion.app.ui.components.SpecRow
import dev.simregion.app.ui.theme.AnalogueColors
import dev.simregion.app.ui.theme.AnalogueType

@Composable
fun DeviceScreen(report: DiagnosticReport) {
    val serial = "SR17-API${report.apiLevel}-V${report.versionCode}"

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
        // Eyebrow + Screen 4 hardware backplate heading
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            EyebrowHeader(
                monoLeft = "SR-17 / BUILD ${report.versionCode}",
                zhRight = "机身规格铭牌"
            )
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(text = "SimRegion。", style = AnalogueType.HeroTitle)
                Text(text = "最小权限，非持久覆写。", style = AnalogueType.HeroSubtitle)
            }
        }

        // Signature Rating Plate (2x2 fixed 64dp cells + barcode)
        RatingPlateCard(
            deviceModel = report.deviceModel,
            androidSpec = "Android ${report.androidRelease} · API ${report.apiLevel}",
            packageName = report.packageName,
            versionSpec = "v${report.versionName}",
            serialCode = serial
        )

        // Signature Compact Readout Strip (3-column dot matrix behind glass)
        ReadoutStrip(
            activeSlots = report.activeSimCount,
            overriddenCount = report.overriddenCount,
            snapshotCount = report.snapshotCount,
            shizukuReady = report.shizukuRunning && report.shizukuPermissionGranted
        )

        // FIG. 02 SIM Hardware Swatch Tray
        SimSwatchTray(sims = report.sims)

        // Safety Boundary & Architecture Specification Table
        Column {
            Text(
                text = "安全边界与审计规范",
                style = AnalogueType.SectionTitle,
                modifier = Modifier.padding(bottom = 8.dp)
            )
            HorizontalDivider(thickness = 0.5.dp, color = AnalogueColors.Rule)
            SpecRow(
                label = "声明权限",
                value = "仅电话状态",
                monoValue = "READ_PHONE_STATE"
            )
            SpecRow(
                label = "网络与备份",
                value = "零网络 · 禁备份",
                monoValue = "OFFLINE"
            )
            SpecRow(
                label = "写入范围",
                value = "仅单键非持久",
                monoValue = "PERSISTENT=FALSE"
            )
            SpecRow(
                label = "全球 MCC 还原表",
                value = "${GlobalMccTable.supportedMccCount()} 组单一国家码",
                monoValue = "ITU E.212"
            )
            SpecRow(
                label = "隔离架构",
                value = "独立 :ui 与短时宿主",
                monoValue = "3-PROC",
                showDivider = true
            )
        }

        FootnoteBlock(
            notes = listOf(
                "¹ 灵感与架构致谢：Ackites/Nrfr（Apache-2.0）、JHR-deve/Nrfr-Android17、Ritel-T/SamsungRegionOverride（MIT）。",
                "² 安全门禁与 AI 原生 CLI 范式参考 android-security-engineer/ApkToolSkills（Apache-2.0）。"
            )
        )
    }
}
