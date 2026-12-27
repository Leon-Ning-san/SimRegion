package dev.simregion.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.simregion.app.core.model.SimSlotSnapshot
import dev.simregion.app.ui.theme.AnalogueColors
import dev.simregion.app.ui.theme.AnalogueType

/**
 * Top eyebrow bar: mono code on left, Chinese status/context on right.
 */
@Composable
fun EyebrowHeader(
    monoLeft: String,
    zhRight: String,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = monoLeft, style = AnalogueType.MonoEyebrow)
        Text(text = zhRight, style = AnalogueType.LabelZh)
    }
}

/**
 * Studio Sweep + Technical Line Drawing (FIG. 01 on Region screen).
 * Grey horizon backdrop (#EFEFEF -> #DEDEDE), Nano-SIM hardware silhouette with contact shadow
 * and precision dimension lines (12.3 mm x 8.8 mm).
 */
@Composable
fun StudioSweepSimFigure(
    targetIso: String,
    slotCode: String,
    modifier: Modifier = Modifier
) {
    val isoLabel = targetIso.takeIf { it.matches(Regex("[A-Z]{2}")) } ?: "--"

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(216.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(
                Brush.verticalGradient(
                    0.0f to AnalogueColors.SweepWall,
                    0.64f to AnalogueColors.SweepWall,
                    0.76f to AnalogueColors.SweepFloor,
                    1.0f to AnalogueColors.SweepFloor
                )
            )
            .padding(16.dp)
    ) {
        // Technical diagram canvas: Nano-SIM + dimension lines + subtle 22% contact shadow
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(168.dp)
                .align(Alignment.Center)
        ) {
            val w = size.width
            val h = size.height
            val simW = (w * 0.44f).coerceAtMost(156.dp.toPx())
            val simH = simW * (8.8f / 12.3f)
            val left = (w - simW) / 2f
            val top = (h - simH) / 2f + 4.dp.toPx()
            val notch = simH * 0.20f

            // Subtle 22% contact shadow right under SIM bottom edge
            drawOval(
                color = Color.Black.copy(alpha = 0.22f),
                topLeft = Offset(left + simW * 0.08f, top + simH - 2.dp.toPx()),
                size = Size(simW * 0.84f, 8.dp.toPx())
            )

            // Nano-SIM white hardware body with precision corner notch
            val simPath = Path().apply {
                moveTo(left, top)
                lineTo(left + simW - notch, top)
                lineTo(left + simW, top + notch)
                lineTo(left + simW, top + simH)
                lineTo(left, top + simH)
                close()
            }
            drawPath(path = simPath, color = Color(0xFFFAFAFA))
            drawPath(
                path = simPath,
                color = AnalogueColors.Ink.copy(alpha = 0.72f),
                style = Stroke(width = 1.2.dp.toPx())
            )

            // Metallic contact plate centered inside the Nano-SIM
            val padMarginX = simW * 0.14f
            val padMarginY = simH * 0.16f
            val padW = simW - padMarginX * 2f
            val padH = simH - padMarginY * 2f
            val padLeft = left + padMarginX
            val padTop = top + padMarginY

            drawRoundRect(
                color = Color(0xFFE7E5E0),
                topLeft = Offset(padLeft, padTop),
                size = Size(padW, padH),
                cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
            )
            drawRoundRect(
                color = AnalogueColors.WarmGrey,
                topLeft = Offset(padLeft, padTop),
                size = Size(padW, padH),
                cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
                style = Stroke(width = 0.9.dp.toPx())
            )

            // Contact grid tracks
            val col1 = padLeft + padW * 0.34f
            val col2 = padLeft + padW * 0.66f
            val row1 = padTop + padH * 0.34f
            val row2 = padTop + padH * 0.66f
            val trackStroke = 0.8.dp.toPx()
            drawLine(AnalogueColors.WarmGrey, Offset(col1, padTop), Offset(col1, padTop + padH), trackStroke)
            drawLine(AnalogueColors.WarmGrey, Offset(col2, padTop), Offset(col2, padTop + padH), trackStroke)
            drawLine(AnalogueColors.WarmGrey, Offset(padLeft, row1), Offset(col1, row1), trackStroke)
            drawLine(AnalogueColors.WarmGrey, Offset(col2, row1), Offset(padLeft + padW, row1), trackStroke)
            drawLine(AnalogueColors.WarmGrey, Offset(padLeft, row2), Offset(col1, row2), trackStroke)
            drawLine(AnalogueColors.WarmGrey, Offset(col2, row2), Offset(padLeft + padW, row2), trackStroke)

            // Top architectural dimension line (12.3 mm)
            val dimStroke = 0.75.dp.toPx()
            val dashEffect = PathEffect.dashPathEffect(floatArrayOf(4f, 4f))
            val topDimY = top - 16.dp.toPx()
            drawLine(AnalogueColors.Sub, Offset(left, topDimY - 4.dp.toPx()), Offset(left, topDimY + 4.dp.toPx()), dimStroke)
            drawLine(AnalogueColors.Sub, Offset(left + simW, topDimY - 4.dp.toPx()), Offset(left + simW, topDimY + 4.dp.toPx()), dimStroke)
            drawLine(AnalogueColors.Sub, Offset(left, topDimY), Offset(left + simW * 0.30f, topDimY), dimStroke)
            drawLine(AnalogueColors.Sub, Offset(left + simW * 0.70f, topDimY), Offset(left + simW, topDimY), dimStroke)
            drawLine(AnalogueColors.Sub.copy(alpha = 0.45f), Offset(left, topDimY + 5.dp.toPx()), Offset(left, top - 2.dp.toPx()), dimStroke, pathEffect = dashEffect)
            drawLine(AnalogueColors.Sub.copy(alpha = 0.45f), Offset(left + simW, topDimY + 5.dp.toPx()), Offset(left + simW, top + notch - 2.dp.toPx()), dimStroke, pathEffect = dashEffect)

            // Right architectural dimension line (8.8 mm)
            val rightDimX = left + simW + 16.dp.toPx()
            drawLine(AnalogueColors.Sub, Offset(rightDimX - 4.dp.toPx(), top), Offset(rightDimX + 4.dp.toPx(), top), dimStroke)
            drawLine(AnalogueColors.Sub, Offset(rightDimX - 4.dp.toPx(), top + simH), Offset(rightDimX + 4.dp.toPx(), top + simH), dimStroke)
            drawLine(AnalogueColors.Sub, Offset(rightDimX, top), Offset(rightDimX, top + simH), dimStroke)
        }

        // Top dimension mono readout
        Text(
            text = "12.3 MM",
            style = AnalogueType.MonoEyebrow,
            color = AnalogueColors.Ink,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 12.dp)
        )

        // Right dimension mono readout
        Text(
            text = "8.8 MM",
            style = AnalogueType.MonoEyebrow,
            color = AnalogueColors.Ink,
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 2.dp)
        )

        // Centered ISO mark embossed on card
        Text(
            text = isoLabel,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Medium,
            fontSize = 15.sp,
            letterSpacing = 1.2.sp,
            color = AnalogueColors.Ink,
            modifier = Modifier
                .align(Alignment.Center)
                .padding(top = 8.dp)
        )

        // Bottom technical figure captions
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(text = "FIG. 01", style = AnalogueType.MonoEyebrow, color = AnalogueColors.SubDark)
            Text(text = "$slotCode · 系统层国家码", style = AnalogueType.LabelZh, color = AnalogueColors.SubDark)
        }
    }
}

/**
 * Hardware Rating Plate (Screen 4):
 * 0.75dp #242424 crisp frame, 2x2 fixed 64dp cells, and deterministic Code-128 style barcode.
 */
@Composable
fun RatingPlateCard(
    deviceModel: String,
    androidSpec: String,
    packageName: String,
    versionSpec: String,
    serialCode: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .border(0.75.dp, AnalogueColors.Ink, RoundedCornerShape(8.dp))
            .background(AnalogueColors.Paper)
    ) {
        // Row 1 (strict fixed 64dp height)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
        ) {
            RatingPlateCell(
                label = "机型",
                value = deviceModel.ifBlank { "Android" },
                monoSub = null,
                modifier = Modifier.weight(1f)
            )
            Box(
                modifier = Modifier
                    .width(0.5.dp)
                    .fillMaxHeight()
                    .background(AnalogueColors.Rule)
            )
            RatingPlateCell(
                label = "系统",
                value = androidSpec,
                monoSub = null,
                modifier = Modifier.weight(1f)
            )
        }

        HorizontalDivider(thickness = 0.5.dp, color = AnalogueColors.Rule)

        // Row 2 (strict fixed 64dp height)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
        ) {
            RatingPlateCell(
                label = "包名",
                value = packageName,
                monoSub = null,
                isMonoValue = true,
                modifier = Modifier.weight(1f)
            )
            Box(
                modifier = Modifier
                    .width(0.5.dp)
                    .fillMaxHeight()
                    .background(AnalogueColors.Rule)
            )
            RatingPlateCell(
                label = "版本",
                value = versionSpec,
                monoSub = "APACHE-2.0",
                modifier = Modifier.weight(1f)
            )
        }

        HorizontalDivider(thickness = 0.5.dp, color = AnalogueColors.Rule)

        // Barcode row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(42.dp)
                .padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            DeterministicBarcode(
                seed = "$packageName:$serialCode",
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            )
            Spacer(Modifier.width(14.dp))
            Text(
                text = serialCode,
                style = AnalogueType.MonoCode,
                color = AnalogueColors.Ink
            )
        }
    }
}

@Composable
private fun RatingPlateCell(
    label: String,
    value: String,
    monoSub: String?,
    isMonoValue: Boolean = false,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxHeight()
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, style = AnalogueType.LabelZh)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = value,
                fontFamily = if (isMonoValue) FontFamily.Monospace else FontFamily.SansSerif,
                fontWeight = FontWeight.Medium,
                fontSize = if (isMonoValue) 12.sp else 14.sp,
                color = AnalogueColors.Ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false)
            )
            if (monoSub != null) {
                Text(text = monoSub, style = AnalogueType.MonoEyebrow)
            }
        }
    }
}

@Composable
private fun DeterministicBarcode(seed: String, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val bits = buildList {
            // Start guard bars
            add(1); add(1); add(0); add(1); add(0)
            seed.forEachIndexed { idx, ch ->
                val v = (ch.code * 31 + idx * 17) and 0xFF
                for (b in 0 until 5) {
                    add((v shr b) and 1)
                }
            }
            // Stop guard bars
            add(1); add(0); add(1); add(1)
        }
        val unitW = size.width / bits.size.coerceAtLeast(1)
        bits.forEachIndexed { i, bit ->
            if (bit == 1) {
                drawRect(
                    color = AnalogueColors.Ink,
                    topLeft = Offset(i * unitW, 0f),
                    size = Size((unitW * 0.85f).coerceAtLeast(1f), size.height)
                )
            }
        }
    }
}

/**
 * FIG. 02 SIM Hardware Swatch Tray (Screen 4).
 */
@Composable
fun SimSwatchTray(
    sims: List<SimSlotSnapshot>,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(AnalogueColors.Sweep)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("FIG. 02", style = AnalogueType.MonoEyebrow, color = AnalogueColors.SubDark)
            Text("物理卡槽与系统国家码对照", style = AnalogueType.LabelZh, color = AnalogueColors.SubDark)
        }

        val displaySlots = if (sims.isEmpty()) listOf(null, null) else sims
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            displaySlots.forEachIndexed { idx, sim ->
                val slotNum = sim?.slotNumber ?: (idx + 1)
                val iso = sim?.simCountryIso?.ifBlank { "--" } ?: "--"
                val isOverridden = sim?.isOverridden == true

                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(68.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (sim != null) AnalogueColors.Ink else AnalogueColors.Rule)
                            .padding(10.dp)
                    ) {
                        Text(
                            text = iso,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Medium,
                            fontSize = 18.sp,
                            letterSpacing = 1.sp,
                            color = if (sim != null) Color.White else AnalogueColors.Sub,
                            modifier = Modifier.align(Alignment.TopStart)
                        )
                        Text(
                            text = if (sim == null) "EMPTY" else if (isOverridden) "OVERRIDE" else "ORIG",
                            style = AnalogueType.ScreenMonoSub,
                            color = if (isOverridden) AnalogueColors.Glow else Color(0xFFA0A0A0),
                            modifier = Modifier.align(Alignment.BottomEnd)
                        )
                    }
                    Text(
                        text = "SIM_%02d".format(slotNum),
                        style = AnalogueType.MonoEyebrow,
                        color = if (sim != null) AnalogueColors.Ink else AnalogueColors.Mute
                    )
                }
            }
        }
    }
}

/**
 * Standard Technical Spec Grid Row (>= 44dp height, 0.5dp #D9D9D9 divider).
 */
@Composable
fun SpecRow(
    label: String,
    value: String,
    monoValue: String? = null,
    showDivider: Boolean = true,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 46.dp)
                .padding(vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(text = label, style = AnalogueType.RowBody)
            Spacer(Modifier.width(12.dp))
            Row(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (!monoValue.isNullOrEmpty()) {
                    Text(
                        text = monoValue,
                        style = AnalogueType.MonoCode,
                        color = AnalogueColors.Ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                }
                if (value.isNotEmpty()) {
                    Text(
                        text = value,
                        style = AnalogueType.RowTitle,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
        if (showDivider) {
            HorizontalDivider(thickness = 0.5.dp, color = AnalogueColors.Rule)
        }
    }
}

/**
 * Numbered footnote block at page bottom.
 */
@Composable
fun FootnoteBlock(notes: List<String>, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        notes.forEach { note ->
            Text(text = note, style = AnalogueType.Footnote)
        }
    }
}

/**
 * Primary Black Capsule Pill Button (#242424 fill, white Medium text, full pill radius).
 */
@Composable
fun BlackPillButton(
    text: String,
    onClick: () -> Unit,
    enabled: Boolean = true,
    modifier: Modifier = Modifier
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(50),
        colors = ButtonDefaults.buttonColors(
            containerColor = AnalogueColors.Ink,
            contentColor = AnalogueColors.Paper,
            disabledContainerColor = AnalogueColors.Rule,
            disabledContentColor = AnalogueColors.Sub
        ),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 0.dp),
        modifier = modifier.height(50.dp)
    ) {
        Text(
            text = text,
            color = if (enabled) AnalogueColors.Paper else AnalogueColors.Sub,
            fontFamily = FontFamily.SansSerif,
            fontWeight = FontWeight.Medium,
            fontSize = 15.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Secondary Outline Capsule Pill Button.
 */
@Composable
fun OutlinePillButton(
    text: String,
    onClick: () -> Unit,
    enabled: Boolean = true,
    modifier: Modifier = Modifier
) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(50),
        border = BorderStroke(
            width = 1.dp,
            color = if (enabled) AnalogueColors.Ink else AnalogueColors.Rule
        ),
        colors = ButtonDefaults.outlinedButtonColors(
            contentColor = AnalogueColors.Ink,
            disabledContentColor = AnalogueColors.Mute
        ),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 0.dp),
        modifier = modifier.height(50.dp)
    ) {
        Text(
            text = text,
            color = if (enabled) AnalogueColors.Ink else AnalogueColors.Mute,
            fontFamily = FontFamily.SansSerif,
            fontWeight = FontWeight.Medium,
            fontSize = 15.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Floating bottom action dock with soft white fade backdrop so it never harshly collides with specs.
 */
@Composable
fun FloatingActionDock(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    0.0f to AnalogueColors.Paper.copy(alpha = 0f),
                    0.28f to AnalogueColors.Paper.copy(alpha = 0.92f),
                    1.0f to AnalogueColors.Paper
                )
            )
            .padding(horizontal = 20.dp, vertical = 12.dp)
    ) {
        content()
    }
}

enum class SimRegionTab(val zhTitle: String) {
    SLOTS("卡槽"),
    REGION("地区"),
    DIAGNOSTICS("诊断"),
    DEVICE("本机")
}

/**
 * Signature pure-text 4-tab bar with 0.5dp top rule and 4dp square indicator under the active tab.
 */
@Composable
fun AnalogueBottomTabBar(
    selectedTab: SimRegionTab,
    onSelect: (SimRegionTab) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(AnalogueColors.Paper)
            .navigationBarsPadding()
    ) {
        HorizontalDivider(thickness = 0.5.dp, color = AnalogueColors.Rule)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SimRegionTab.entries.forEach { tab ->
                val isSelected = tab == selectedTab
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clickable { onSelect(tab) },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = tab.zhTitle,
                        fontFamily = FontFamily.SansSerif,
                        fontWeight = if (isSelected) FontWeight.Medium else FontWeight.Normal,
                        fontSize = 13.sp,
                        color = if (isSelected) AnalogueColors.Ink else AnalogueColors.Mute
                    )
                    Spacer(Modifier.height(5.dp))
                    Box(
                        modifier = Modifier
                            .size(4.dp)
                            .background(if (isSelected) AnalogueColors.Ink else Color.Transparent)
                    )
                }
            }
        }
    }
}
