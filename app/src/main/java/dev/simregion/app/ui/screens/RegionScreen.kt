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
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.simregion.app.core.data.RegionCatalog
import dev.simregion.app.core.data.RegionGroup
import dev.simregion.app.core.data.RegionPreset
import dev.simregion.app.core.model.DiagnosticReport
import dev.simregion.app.core.model.SimSlotSnapshot
import dev.simregion.app.ui.components.BlackPillButton
import dev.simregion.app.ui.components.EyebrowHeader
import dev.simregion.app.ui.components.FloatingActionDock
import dev.simregion.app.ui.components.FootnoteBlock
import dev.simregion.app.ui.components.OutlinePillButton
import dev.simregion.app.ui.components.SpecRow
import dev.simregion.app.ui.components.StudioSweepSimFigure
import dev.simregion.app.ui.theme.AnalogueColors
import dev.simregion.app.ui.theme.AnalogueType
import java.util.Locale

@Composable
fun RegionScreen(
    report: DiagnosticReport,
    selectedSim: SimSlotSnapshot?,
    targetCountryCode: String,
    isBusy: Boolean,
    onSelectSim: (Int) -> Unit,
    onTargetCodeChange: (String) -> Unit,
    onApply: () -> Unit,
    onRestore: () -> Unit
) {
    val focusManager = LocalFocusManager.current
    var searchQuery by remember { mutableStateOf("") }
    var selectedGroup by remember { mutableStateOf(RegionGroup.ALL) }
    var customMode by remember { mutableStateOf(false) }

    val validTarget = targetCountryCode.matches(Regex("[A-Z]{2}"))
    val targetPreset = RegionCatalog.findByCode(targetCountryCode)
    val targetTitle = when {
        targetPreset != null -> "${targetPreset.zhName}。"
        validTarget -> "自定义地区 $targetCountryCode。"
        else -> "选择目标国家码。"
    }
    val restoreTarget = selectedSim?.restoreTargetIso
    val canRestore = selectedSim != null && report.isReadyForWrite && !isBusy &&
        restoreTarget != null &&
        (selectedSim.hasRestoreSnapshot ||
            !selectedSim.simCountryIso.equals(restoreTarget, ignoreCase = true))
    val canApply = selectedSim != null && report.isReadyForWrite && !isBusy && validTarget

    val filteredRegions = remember(searchQuery, selectedGroup) {
        RegionCatalog.presets.filter { preset ->
            val groupMatch = selectedGroup == RegionGroup.ALL || preset.group == selectedGroup
            val queryMatch = searchQuery.isBlank() ||
                preset.zhName.contains(searchQuery, ignoreCase = true) ||
                preset.enName.contains(searchQuery, ignoreCase = true) ||
                preset.code.contains(searchQuery, ignoreCase = true) ||
                preset.serial.contains(searchQuery, ignoreCase = true)
            groupMatch && queryMatch
        }
    }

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
            // Top bar matching Screen 2 rhythm
            EyebrowHeader(
                monoLeft = selectedSim?.let { "${it.slotCode} · SUB %02d".format(it.subId) } ?: "NO SIM",
                zhRight = if (report.sims.size > 1) "双卡独立配置" else "${RegionCatalog.presets.size} 常用地区"
            )

            // Quick dual-SIM switcher strip if > 1 SIM active
            if (report.sims.size > 1) {
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    report.sims.forEach { sim ->
                        val isCurrent = sim.subId == selectedSim?.subId
                        Column(
                            modifier = Modifier.clickable(enabled = !isBusy) { onSelectSim(sim.subId) },
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "卡槽 ${sim.slotNumber} · ${sim.simCountryIso.ifBlank { "--" }}",
                                style = AnalogueType.RowTitle,
                                color = if (isCurrent) AnalogueColors.Ink else AnalogueColors.Mute
                            )
                            Spacer(Modifier.height(4.dp))
                            Box(
                                modifier = Modifier
                                    .size(width = 24.dp, height = 1.5.dp)
                                    .background(if (isCurrent) AnalogueColors.Ink else AnalogueColors.Paper)
                            )
                        }
                    }
                }
            }

            // Studio Sweep + Nano-SIM Technical Line Drawing (FIG. 01)
            StudioSweepSimFigure(
                targetIso = targetCountryCode.ifEmpty { selectedSim?.simCountryIso.orEmpty() },
                slotCode = selectedSim?.slotCode ?: "SIM_00"
            )

            // Target region declarative heading
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(text = targetTitle, style = AnalogueType.HeroTitle)
                Text(
                    text = if (selectedSim != null) {
                        "仅覆写系统报告的 SIM 国家码，不改动实体卡内容¹。"
                    } else {
                        "请先授予电话权限并确认已插入可用 SIM 卡。"
                    },
                    style = AnalogueType.RowBody
                )
            }

            // Technical Specification Grid (Screen 2 signature component)
            Column {
                HorizontalDivider(thickness = 0.5.dp, color = AnalogueColors.Rule)
                SpecRow(
                    label = "当前报告",
                    value = RegionCatalog.displayNameFor(selectedSim?.simCountryIso.orEmpty()),
                    monoValue = selectedSim?.simCountryIso?.ifBlank { "--" } ?: "--"
                )
                SpecRow(
                    label = "接入网络",
                    value = RegionCatalog.displayNameFor(selectedSim?.networkCountryIso.orEmpty()),
                    monoValue = selectedSim?.networkCountryIso?.ifBlank { "--" } ?: "--"
                )
                SpecRow(
                    label = "安全还原目标",
                    value = restoreTarget?.let { RegionCatalog.displayNameFor(it) } ?: "无可靠基准",
                    monoValue = restoreTarget ?: "--"
                )
                SpecRow(
                    label = "写入模式",
                    value = "非持久覆写",
                    monoValue = "TRANSIENT"
                )
                SpecRow(
                    label = "目标键名",
                    value = "",
                    monoValue = "sim_country_iso_override_string",
                    showDivider = true
                )
            }

            // Region selector controls: filter tabs + search + custom 2-letter ISO
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(text = "地区目录", style = AnalogueType.SectionTitle)
                    Text(
                        text = if (customMode) "返回预设列表" else "自定义两位码",
                        style = AnalogueType.LabelZh,
                        color = AnalogueColors.Ink,
                        modifier = Modifier.clickable { customMode = !customMode }
                    )
                }

                if (customMode) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .border(0.75.dp, AnalogueColors.Ink, RoundedCornerShape(12.dp))
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "CUSTOM ISO 3166-1 ALPHA-2",
                            style = AnalogueType.MonoEyebrow,
                            color = AnalogueColors.Ink
                        )
                        BasicTextField(
                            value = targetCountryCode,
                            onValueChange = { input ->
                                val filtered = input.filter { it in 'A'..'Z' || it in 'a'..'z' }
                                    .take(2)
                                    .uppercase(Locale.ROOT)
                                onTargetCodeChange(filtered)
                            },
                            singleLine = true,
                            textStyle = AnalogueType.HeroTitle.copy(
                                fontFamily = FontFamily.Monospace,
                                letterSpacing = 2.sp
                            ),
                            cursorBrush = SolidColor(AnalogueColors.Ink),
                            keyboardOptions = KeyboardOptions(
                                capitalization = KeyboardCapitalization.Characters,
                                keyboardType = KeyboardType.Ascii,
                                imeAction = ImeAction.Done
                            ),
                            keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
                            decorationBox = { inner ->
                                Box(modifier = Modifier.fillMaxWidth()) {
                                    if (targetCountryCode.isEmpty()) {
                                        Text(
                                            text = "输入两位代码，如 JP / US / SG",
                                            style = AnalogueType.RowBody,
                                            color = AnalogueColors.Mute
                                        )
                                    }
                                    inner()
                                }
                            }
                        )
                        Text(
                            text = "仅接受两位 ASCII 英文字母，写入时自动转为小写。",
                            style = AnalogueType.Footnote
                        )
                    }
                } else {
                    // Clean monochrome search input
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(AnalogueColors.Sweep)
                            .padding(horizontal = 14.dp, vertical = 12.dp)
                    ) {
                        BasicTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            singleLine = true,
                            textStyle = AnalogueType.RowTitle,
                            cursorBrush = SolidColor(AnalogueColors.Ink),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                            keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
                            modifier = Modifier.fillMaxWidth(),
                            decorationBox = { inner ->
                                if (searchQuery.isEmpty()) {
                                    Text(
                                        text = "搜索国家、英文名或两位 ISO 代码",
                                        style = AnalogueType.RowBody,
                                        color = AnalogueColors.Mute
                                    )
                                }
                                inner()
                            }
                        )
                    }

                    // Group text filter strip
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        RegionGroup.entries.forEach { group ->
                            val active = group == selectedGroup
                            Text(
                                text = group.zhLabel,
                                style = AnalogueType.RowBody,
                                fontWeight = if (active) FontWeight.Medium else FontWeight.Normal,
                                color = if (active) AnalogueColors.Ink else AnalogueColors.Mute,
                                modifier = Modifier.clickable { selectedGroup = group }
                            )
                        }
                    }

                    HorizontalDivider(thickness = 0.5.dp, color = AnalogueColors.Rule)

                    // Region list rows (R_01 .. R_36)
                    Column {
                        filteredRegions.forEach { preset ->
                            RegionListRow(
                                preset = preset,
                                selected = preset.code.equals(targetCountryCode, ignoreCase = true),
                                isCurrentSimValue = preset.code.equals(
                                    selectedSim?.simCountryIso,
                                    ignoreCase = true
                                ),
                                onClick = { onTargetCodeChange(preset.code) }
                            )
                            HorizontalDivider(thickness = 0.5.dp, color = AnalogueColors.Rule)
                        }
                    }
                }
            }

            FootnoteBlock(
                notes = listOf(
                    "¹ 写入调用 CarrierConfigManager.overrideConfig(..., persistent = false)，不会持久化写入系统分区。",
                    "² 还原仅写回物理 MCC 或本地快照对应的国家码，绝不传入空配置覆盖其他工具写入的键。"
                )
            )
        }

        // Bottom floating capsule dock with soft white fade
        FloatingActionDock(modifier = Modifier.align(Alignment.BottomCenter)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinePillButton(
                    text = if (isBusy) "处理中" else "还原默认",
                    onClick = onRestore,
                    enabled = canRestore,
                    modifier = Modifier.weight(0.85f)
                )
                BlackPillButton(
                    text = when {
                        isBusy -> "正在写入"
                        validTarget -> "写入国家码 $targetCountryCode"
                        else -> "保存生效"
                    },
                    onClick = onApply,
                    enabled = canApply,
                    modifier = Modifier.weight(1.35f)
                )
            }
        }
    }
}

@Composable
private fun RegionListRow(
    preset: RegionPreset,
    selected: Boolean,
    isCurrentSimValue: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = preset.serial,
            style = AnalogueType.MonoCode,
            color = if (selected) AnalogueColors.Ink else AnalogueColors.Mute,
            modifier = Modifier.width(42.dp)
        )

        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = preset.zhName,
                    style = AnalogueType.RowTitle,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                )
                if (isCurrentSimValue) {
                    Text(
                        text = "当前",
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
                text = "${preset.enName} · MCC ${preset.primaryMcc}",
                style = AnalogueType.Footnote
            )
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = preset.code,
                style = AnalogueType.MonoValue,
                color = if (selected) AnalogueColors.Ink else AnalogueColors.Sub
            )
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .background(if (selected) AnalogueColors.Ink else AnalogueColors.Rule)
            )
        }
    }
}
