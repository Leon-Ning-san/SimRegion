package dev.simregion.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.simregion.app.core.model.CheckState
import dev.simregion.app.core.model.DiagnosticCheck
import dev.simregion.app.core.model.SimSlotSnapshot
import dev.simregion.app.ui.theme.AnalogueColors
import dev.simregion.app.ui.theme.AnalogueType
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min

/**
 * Pure programmatic 5x7 dot-matrix bitmap font.
 * Strictly rendered ONLY behind black pixel display glass (#0A0A0A) — never on white paper.
 */
object PixelFont5x7 {
    private val glyphs: Map<Char, IntArray> = mapOf(
        '0' to intArrayOf(0b01110, 0b10001, 0b10011, 0b10101, 0b11001, 0b10001, 0b01110),
        '1' to intArrayOf(0b00100, 0b01100, 0b00100, 0b00100, 0b00100, 0b00100, 0b01110),
        '2' to intArrayOf(0b01110, 0b10001, 0b00001, 0b00110, 0b01000, 0b10000, 0b11111),
        '3' to intArrayOf(0b11110, 0b00001, 0b00001, 0b01110, 0b00001, 0b00001, 0b11110),
        '4' to intArrayOf(0b00010, 0b00110, 0b01010, 0b10010, 0b11111, 0b00010, 0b00010),
        '5' to intArrayOf(0b11111, 0b10000, 0b11110, 0b00001, 0b00001, 0b10001, 0b01110),
        '6' to intArrayOf(0b01110, 0b10000, 0b11110, 0b10001, 0b10001, 0b10001, 0b01110),
        '7' to intArrayOf(0b11111, 0b00001, 0b00010, 0b00100, 0b01000, 0b01000, 0b01000),
        '8' to intArrayOf(0b01110, 0b10001, 0b10001, 0b01110, 0b10001, 0b10001, 0b01110),
        '9' to intArrayOf(0b01110, 0b10001, 0b10001, 0b01111, 0b00001, 0b00001, 0b01110),
        'A' to intArrayOf(0b01110, 0b10001, 0b10001, 0b11111, 0b10001, 0b10001, 0b10001),
        'B' to intArrayOf(0b11110, 0b10001, 0b10001, 0b11110, 0b10001, 0b10001, 0b11110),
        'C' to intArrayOf(0b01110, 0b10001, 0b10000, 0b10000, 0b10000, 0b10001, 0b01110),
        'D' to intArrayOf(0b11100, 0b10010, 0b10001, 0b10001, 0b10001, 0b10010, 0b11100),
        'E' to intArrayOf(0b11111, 0b10000, 0b10000, 0b11110, 0b10000, 0b10000, 0b11111),
        'F' to intArrayOf(0b11111, 0b10000, 0b10000, 0b11110, 0b10000, 0b10000, 0b10000),
        'G' to intArrayOf(0b01110, 0b10001, 0b10000, 0b10111, 0b10001, 0b10001, 0b01110),
        'H' to intArrayOf(0b10001, 0b10001, 0b10001, 0b11111, 0b10001, 0b10001, 0b10001),
        'I' to intArrayOf(0b01110, 0b00100, 0b00100, 0b00100, 0b00100, 0b00100, 0b01110),
        'J' to intArrayOf(0b00111, 0b00010, 0b00010, 0b00010, 0b10010, 0b10010, 0b01100),
        'K' to intArrayOf(0b10001, 0b10010, 0b10100, 0b11000, 0b10100, 0b10010, 0b10001),
        'L' to intArrayOf(0b10000, 0b10000, 0b10000, 0b10000, 0b10000, 0b10000, 0b11111),
        'M' to intArrayOf(0b10001, 0b11011, 0b10101, 0b10101, 0b10001, 0b10001, 0b10001),
        'N' to intArrayOf(0b10001, 0b11001, 0b10101, 0b10011, 0b10001, 0b10001, 0b10001),
        'O' to intArrayOf(0b01110, 0b10001, 0b10001, 0b10001, 0b10001, 0b10001, 0b01110),
        'P' to intArrayOf(0b11110, 0b10001, 0b10001, 0b11110, 0b10000, 0b10000, 0b10000),
        'Q' to intArrayOf(0b01110, 0b10001, 0b10001, 0b10001, 0b10101, 0b10010, 0b01101),
        'R' to intArrayOf(0b11110, 0b10001, 0b10001, 0b11110, 0b10100, 0b10010, 0b10001),
        'S' to intArrayOf(0b01111, 0b10000, 0b10000, 0b01110, 0b00001, 0b00001, 0b11110),
        'T' to intArrayOf(0b11111, 0b00100, 0b00100, 0b00100, 0b00100, 0b00100, 0b00100),
        'U' to intArrayOf(0b10001, 0b10001, 0b10001, 0b10001, 0b10001, 0b10001, 0b01110),
        'V' to intArrayOf(0b10001, 0b10001, 0b10001, 0b10001, 0b10001, 0b01010, 0b00100),
        'W' to intArrayOf(0b10001, 0b10001, 0b10001, 0b10101, 0b10101, 0b11011, 0b10001),
        'X' to intArrayOf(0b10001, 0b10001, 0b01010, 0b00100, 0b01010, 0b10001, 0b10001),
        'Y' to intArrayOf(0b10001, 0b10001, 0b01010, 0b00100, 0b00100, 0b00100, 0b00100),
        'Z' to intArrayOf(0b11111, 0b00001, 0b00010, 0b00100, 0b01000, 0b10000, 0b11111),
        '-' to intArrayOf(0b00000, 0b00000, 0b00000, 0b11111, 0b00000, 0b00000, 0b00000),
        '+' to intArrayOf(0b00000, 0b00100, 0b00100, 0b11111, 0b00100, 0b00100, 0b00000),
        '.' to intArrayOf(0b00000, 0b00000, 0b00000, 0b00000, 0b00000, 0b01100, 0b01100),
        '/' to intArrayOf(0b00001, 0b00010, 0b00010, 0b00100, 0b01000, 0b01000, 0b10000),
        '%' to intArrayOf(0b11001, 0b11010, 0b00010, 0b00100, 0b01000, 0b01011, 0b10011),
        ' ' to intArrayOf(0b00000, 0b00000, 0b00000, 0b00000, 0b00000, 0b00000, 0b00000)
    )

    fun glyph(ch: Char): IntArray = glyphs[ch.uppercaseChar()] ?: glyphs['-']!!

    fun totalColumns(text: String): Int {
        if (text.isEmpty()) return 1
        return text.length * 5 + (text.length - 1)
    }
}

/**
 * Renders 5x7 dot-matrix glyphs strictly within bounds by computing cell size from max width.
 */
@Composable
fun BoundedPixelText(
    text: String,
    maxCellDp: Dp,
    litColor: Color = Color.White,
    unlitColor: Color = AnalogueColors.PixelOff,
    modifier: Modifier = Modifier
) {
    val sanitized = text.ifEmpty { "--" }
    val cols = PixelFont5x7.totalColumns(sanitized)

    BoxWithConstraints(modifier = modifier) {
        val maxCellPx = with(androidx.compose.ui.platform.LocalDensity.current) { maxCellDp.toPx() }
        val availableWidthPx = constraints.maxWidth.toFloat().coerceAtLeast(1f)
        val cellPx = min(maxCellPx, floor(availableWidthPx / cols.toFloat()).coerceAtLeast(1.5f))
        val totalWidthDp = with(androidx.compose.ui.platform.LocalDensity.current) {
            (cellPx * cols).toDp()
        }
        val totalHeightDp = with(androidx.compose.ui.platform.LocalDensity.current) {
            (cellPx * 7f).toDp()
        }

        Canvas(modifier = Modifier.size(width = totalWidthDp, height = totalHeightDp)) {
            val gap = (cellPx * 0.22f).coerceAtLeast(0.6f)
            val dotSize = (cellPx - gap).coerceAtLeast(1f)
            var colOffset = 0
            sanitized.forEachIndexed { idx, ch ->
                val rows = PixelFont5x7.glyph(ch)
                for (r in 0 until 7) {
                    val bits = rows[r]
                    for (c in 0 until 5) {
                        val isLit = ((bits shr (4 - c)) and 1) == 1
                        drawRect(
                            color = if (isLit) litColor else unlitColor,
                            topLeft = Offset((colOffset + c) * cellPx, r * cellPx),
                            size = Size(dotSize, dotSize)
                        )
                    }
                }
                colOffset += 5
                if (idx < sanitized.lastIndex) {
                    for (r in 0 until 7) {
                        drawRect(
                            color = unlitColor,
                            topLeft = Offset(colOffset * cellPx, r * cellPx),
                            size = Size(dotSize, dotSize)
                        )
                    }
                    colOffset += 1
                }
            }
        }
    }
}

/**
 * Primary 10:9 Hardware Pixel Display Module (Screen 1 hero object).
 * Nested inside a #F3F3F3 24dp outer bezel with a 6dp black glass window and zero dead zones.
 */
@Composable
fun MainPixelDisplay(
    selectedSim: SimSlotSnapshot?,
    shizukuReady: Boolean,
    shizukuUid: Int,
    apiLevel: Int,
    simCount: Int,
    modifier: Modifier = Modifier
) {
    val isoText = selectedSim?.simCountryIso?.takeIf { it.matches(Regex("[A-Z]{2}")) } ?: "--"
    val netText = selectedSim?.networkCountryIso?.takeIf { it.matches(Regex("[A-Z]{2}")) } ?: "--"
    val numericText = selectedSim?.operatorNumeric?.ifBlank { "-----" } ?: "-----"
    val subText = selectedSim?.let { "SUB %02d".format(it.subId) } ?: "SUB --"
    val restoreText = selectedSim?.restoreTargetIso ?: "--"
    val statusCode = when {
        !shizukuReady -> "S_00 STANDBY"
        selectedSim == null -> "S_01 NO SIM"
        selectedSim.isOverridden -> "S_02 OVERRIDE"
        else -> "S_01 READY"
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(AnalogueColors.Sweep)
            .padding(10.dp)
    ) {
        // 10:9 Hardware Screen Glass
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(10f / 9f)
                .clip(RoundedCornerShape(6.dp))
                .background(AnalogueColors.Screen)
                .padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Layer 1: Status bar with single glow LED (Spot #1 of <= 2)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(if (shizukuReady) AnalogueColors.Glow else AnalogueColors.SubDark)
                    )
                    Spacer(Modifier.width(7.dp))
                    Text(
                        text = statusCode,
                        style = AnalogueType.ScreenMono,
                        color = Color.White
                    )
                }
                Text(
                    text = "API $apiLevel · $subText",
                    style = AnalogueType.ScreenMonoSub
                )
            }

            // Layer 2: Giant 5x7 dot-matrix ISO + right-hand telemetry column (no dead black space)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                BoundedPixelText(
                    text = isoText,
                    maxCellDp = 9.5.dp,
                    litColor = Color.White,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(12.dp))
                Column(
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                    horizontalAlignment = Alignment.End
                ) {
                    TelemetryMiniRow("NET", netText)
                    TelemetryMiniRow("MCC", numericText)
                    TelemetryMiniRow("ORIG", restoreText)
                }
            }

            // Layer 3: Dot-matrix spectrum/slot telemetry graph (Spot #2 of <= 2 glow highlight)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(vertical = 8.dp),
                verticalArrangement = Arrangement.Bottom
            ) {
                PixelMatrixBarPlot(
                    activeSlot = selectedSim?.slotNumber ?: 0,
                    isOverridden = selectedSim?.isOverridden == true,
                    shizukuReady = shizukuReady,
                    simCount = simCount,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                )
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("PHY", style = AnalogueType.ScreenMonoSub)
                    Text("BRIDGE", style = AnalogueType.ScreenMonoSub)
                    Text("ISO", style = AnalogueType.ScreenMonoSub)
                    Text("RELOAD", style = AnalogueType.ScreenMonoSub)
                }
            }

            // Layer 4: Bottom nameplate inside glass
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = selectedSim?.carrierName?.take(14) ?: "未检测到激活卡槽",
                    fontFamily = FontFamily.SansSerif,
                    fontSize = 11.sp,
                    color = Color(0xFFD0D0D0),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = if (selectedSim?.isOverridden == true) "TRANSIENT" else "PHYSICAL",
                    style = AnalogueType.ScreenMono,
                    color = if (selectedSim?.isOverridden == true) AnalogueColors.Glow else AnalogueColors.ScreenTextSub
                )
            }
        }

        // Bezel hardware nameplate below glass
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("SR-17", style = AnalogueType.MonoCode, color = AnalogueColors.Ink)
                Spacer(Modifier.width(8.dp))
                Text("非持久国家码覆盖", style = AnalogueType.LabelZh)
            }
            Text(
                text = if (shizukuUid >= 0) "UID $shizukuUid" else "SHIZUKU --",
                style = AnalogueType.MonoEyebrow
            )
        }
    }
}

@Composable
private fun TelemetryMiniRow(label: String, value: String) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = label, style = AnalogueType.ScreenMonoSub)
        Text(text = value, style = AnalogueType.ScreenMono, color = Color.White)
    }
}

@Composable
private fun PixelMatrixBarPlot(
    activeSlot: Int,
    isOverridden: Boolean,
    shizukuReady: Boolean,
    simCount: Int,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val cols = 30
        val rows = 10
        val cellW = size.width / cols
        val cellH = size.height / rows
        val cell = min(cellW, cellH)
        val gap = (cell * 0.24f).coerceAtLeast(0.8f)
        val dot = (cell - gap).coerceAtLeast(1f)

        val activeCol = when {
            !shizukuReady -> 6
            isOverridden -> 22
            simCount > 0 -> 14
            else -> 4
        }

        for (c in 0 until cols) {
            // Smooth stepped profile inspired by hardware kiln/spectrum readout
            val profileHeight = when {
                c <= 8 -> 2 + (c * 3) / 8
                c <= 18 -> 5 + ((c - 8) * 3) / 10
                c <= 24 -> 8 + ((c - 18) / 4)
                else -> 9 - ((c - 24) / 3)
            }.coerceIn(1, rows)

            for (r in 0 until rows) {
                val fromBottom = rows - 1 - r
                val isUnderCurve = fromBottom < profileHeight
                val isBeforeCursor = c < activeCol
                val isCursor = c == activeCol
                val color = when {
                    isCursor && isUnderCurve && shizukuReady -> AnalogueColors.Glow
                    isBeforeCursor && isUnderCurve -> Color(0xFF9C9C9C)
                    isUnderCurve -> Color(0xFF282828)
                    else -> AnalogueColors.PixelOff
                }
                drawRect(
                    color = color,
                    topLeft = Offset(c * cellW + gap / 2f, r * cellH + gap / 2f),
                    size = Size(dot, dot)
                )
            }
        }
    }
}

/**
 * Screen 3 Diagnostics Black Pixel Display:
 * 3-column dot-matrix telemetry + 5-stage pipeline waveform (D_01 .. D_05).
 */
@Composable
fun DiagnosticPixelDisplay(
    apiLevel: Int,
    shizukuReady: Boolean,
    probeOk: Boolean?,
    checks: List<DiagnosticCheck>,
    modifier: Modifier = Modifier
) {
    val passedCount = checks.count { it.state == CheckState.PASS }
    val totalCount = max(checks.size, 5)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(AnalogueColors.Screen)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Header status row (Glow LED spot #1)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(
                            if (passedCount == totalCount) AnalogueColors.Glow
                            else if (shizukuReady) Color.White
                            else AnalogueColors.SubDark
                        )
                )
                Spacer(Modifier.width(7.dp))
                Text(
                    text = "DIAG $passedCount/$totalCount",
                    style = AnalogueType.ScreenMono,
                    color = Color.White
                )
            }
            Text(
                text = "A17 DELEGATE BRIDGE",
                style = AnalogueType.ScreenMonoSub
            )
        }

        // 3-column bounded pixel telemetry
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            DiagMetricCell(
                label = "API",
                value = apiLevel.toString(),
                litColor = Color.White,
                modifier = Modifier.weight(1f)
            )
            DiagMetricCell(
                label = "SHIZUKU",
                value = if (shizukuReady) "OK" else "--",
                litColor = if (shizukuReady) Color.White else AnalogueColors.PixelDim,
                modifier = Modifier.weight(1f)
            )
            DiagMetricCell(
                label = "PROBE",
                value = when (probeOk) {
                    true -> "PASS"
                    false -> "ERR"
                    null -> "IDLE"
                },
                litColor = if (probeOk == true) AnalogueColors.Glow else Color(0xFFB0B0B0),
                modifier = Modifier.weight(1f)
            )
        }

        // 5-stage dot-matrix progression curve
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(92.dp)
        ) {
            val cols = 35
            val rows = 12
            val cellW = size.width / cols
            val cellH = size.height / rows
            val dot = (min(cellW, cellH) * 0.72f).coerceAtLeast(1.2f)

            for (c in 0 until cols) {
                val stageIndex = ((c * totalCount) / cols).coerceIn(0, totalCount - 1)
                val state = checks.getOrNull(stageIndex)?.state ?: CheckState.PENDING
                val curveRow = (rows - 2) - ((c * (rows - 3)) / cols)

                for (r in 0 until rows) {
                    val onCurve = r == curveRow || (r == curveRow + 1 && c % 2 == 0)
                    val isStageDivider = c > 0 && c % (cols / totalCount) == 0 && r % 2 == 0
                    val color = when {
                        onCurve && state == CheckState.PASS -> Color.White
                        onCurve && state == CheckState.WARN -> Color(0xFF9A9A9A)
                        onCurve && state == CheckState.FAIL -> Color(0xFF454545)
                        onCurve -> Color(0xFF555555)
                        isStageDivider && stageIndex == passedCount -> AnalogueColors.Glow
                        isStageDivider -> Color(0xFF232323)
                        else -> AnalogueColors.PixelOff
                    }
                    drawRect(
                        color = color,
                        topLeft = Offset(c * cellW, r * cellH),
                        size = Size(dot, dot)
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            checks.forEach { check ->
                Text(
                    text = check.code,
                    style = AnalogueType.ScreenMonoSub,
                    color = if (check.state == CheckState.PASS) Color.White else AnalogueColors.ScreenTextSub
                )
            }
        }
    }
}

@Composable
private fun DiagMetricCell(
    label: String,
    value: String,
    litColor: Color,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Text(text = label, style = AnalogueType.ScreenMonoSub)
        BoundedPixelText(
            text = value,
            maxCellDp = 3.8.dp,
            litColor = litColor,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

/**
 * Screen 4 Compact Readout Strip (~96dp high, 3 dot-matrix columns separated by 1dp #222222 lines).
 * Cell size is bounded from available slot width so characters never overflow glass edges.
 */
@Composable
fun ReadoutStrip(
    activeSlots: Int,
    overriddenCount: Int,
    snapshotCount: Int,
    shizukuReady: Boolean,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(96.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(AnalogueColors.Screen)
            .padding(vertical = 12.dp)
    ) {
        ReadoutStripCell(
            zhLabel = "激活卡槽",
            value = "%02d".format(activeSlots),
            footer = "DUAL SIM",
            showGlowDot = shizukuReady,
            modifier = Modifier.weight(1f)
        )
        Box(
            modifier = Modifier
                .width(1.dp)
                .fillMaxHeight()
                .background(AnalogueColors.ScreenRule)
        )
        ReadoutStripCell(
            zhLabel = "已覆盖",
            value = "%02d".format(overriddenCount),
            footer = "ISO KEY",
            showGlowDot = false,
            modifier = Modifier.weight(1f)
        )
        Box(
            modifier = Modifier
                .width(1.dp)
                .fillMaxHeight()
                .background(AnalogueColors.ScreenRule)
        )
        ReadoutStripCell(
            zhLabel = "安全快照",
            value = "%02d".format(snapshotCount),
            footer = "RESTORE",
            showGlowDot = false,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun ReadoutStripCell(
    zhLabel: String,
    value: String,
    footer: String,
    showGlowDot: Boolean,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxHeight()
            .padding(horizontal = 12.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (showGlowDot) {
                Box(
                    modifier = Modifier
                        .size(5.dp)
                        .clip(CircleShape)
                        .background(AnalogueColors.Glow)
                )
                Spacer(Modifier.width(5.dp))
            }
            Text(
                text = zhLabel,
                fontFamily = FontFamily.SansSerif,
                fontSize = 11.sp,
                color = AnalogueColors.ScreenTextSub
            )
        }
        BoundedPixelText(
            text = value,
            maxCellDp = 3.4.dp,
            litColor = Color.White,
            modifier = Modifier.fillMaxWidth()
        )
        Text(
            text = footer,
            style = AnalogueType.ScreenMonoSub
        )
    }
}
