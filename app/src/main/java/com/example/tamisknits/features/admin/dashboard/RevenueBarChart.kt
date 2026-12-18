package com.example.tamisknits.features.admin.dashboard

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import com.example.tamisknits.features.client.common.ClientFormat
import com.example.tamisknits.theme.AppColors
import com.example.tamisknits.theme.AppTextStyles

// Revenue per slot. The highest bar is labelled by default; tapping a bar labels that one instead.
@Composable
fun RevenueBarChart(
    bars: List<RevenueBar>,
    selectedIndex: Int?,
    onBarTapped: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val textMeasurer = rememberTextMeasurer()
    val axisStyle = AppTextStyles.Caption.copy(color = AppColors.TextMuted)
    val valueStyle = AppTextStyles.LabelSmall.copy(color = AppColors.Terracotta)
    val maxValue = bars.maxOfOrNull { it.value } ?: 0.0
    val highestIndex = if (maxValue > 0.0) bars.indexOfFirst { it.value == maxValue } else -1
    val labelledIndex = selectedIndex?.takeIf { it in bars.indices } ?: highestIndex
    // A month has up to 31 bars: label every 5th day (plus the 1st) so the axis stays readable.
    val labelEvery = if (bars.size > 12) 5 else 1
    val summary = remember(bars) {
        bars.filter { it.value > 0 }.joinToString { "${it.label}: ${ClientFormat.price(it.value)}" }
            .ifBlank { "No revenue in this period" }
    }

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(190.dp)
            .semantics { contentDescription = "Revenue chart. $summary" }
            .pointerInput(bars.size) {
                detectTapGestures { offset ->
                    if (bars.isNotEmpty()) {
                        val slot = (offset.x / (size.width / bars.size)).toInt()
                        onBarTapped(slot.coerceIn(0, bars.lastIndex))
                    }
                }
            }
    ) {
        if (bars.isEmpty()) return@Canvas
        val topPadding = 22.dp.toPx()
        val bottomPadding = 20.dp.toPx()
        val chartHeight = size.height - topPadding - bottomPadding
        val slotWidth = size.width / bars.size
        val barWidth = (slotWidth * 0.62f).coerceAtMost(28.dp.toPx())
        val baseline = topPadding + chartHeight

        // Baseline
        drawLine(
            color = AppColors.Outline,
            start = Offset(0f, baseline),
            end = Offset(size.width, baseline),
            strokeWidth = 1.dp.toPx()
        )

        bars.forEachIndexed { index, bar ->
            val centerX = slotWidth * index + slotWidth / 2
            val height = if (maxValue > 0) (bar.value / maxValue).toFloat() * chartHeight else 0f
            // Empty days still get a hairline so the timeline reads as continuous.
            val drawnHeight = height.coerceAtLeast(2.dp.toPx())
            val isLabelled = index == labelledIndex
            // After a tap, the other bars fade a little so the tapped one stands out.
            val dimmed = selectedIndex != null && !isLabelled
            drawRoundRect(
                color = when {
                    bar.value <= 0 -> AppColors.OutlineSoft
                    dimmed -> AppColors.Terracotta.copy(alpha = 0.45f)
                    else -> AppColors.Terracotta
                },
                topLeft = Offset(centerX - barWidth / 2, baseline - drawnHeight),
                size = Size(barWidth, drawnHeight),
                cornerRadius = CornerRadius(4.dp.toPx())
            )

            if (index % labelEvery == 0 || index == bars.lastIndex && labelEvery == 1) {
                val label = textMeasurer.measure(bar.label, axisStyle)
                drawText(
                    label,
                    topLeft = Offset(
                        (centerX - label.size.width / 2f).coerceIn(
                            0f,
                            size.width - label.size.width
                        ),
                        baseline + 4.dp.toPx()
                    )
                )
            }

            if (isLabelled) {
                val value = textMeasurer.measure(ClientFormat.price(bar.value), valueStyle)
                drawText(
                    value,
                    topLeft = Offset(
                        (centerX - value.size.width / 2f).coerceIn(
                            0f,
                            size.width - value.size.width
                        ),
                        (baseline - drawnHeight - value.size.height - 2.dp.toPx()).coerceAtLeast(0f)
                    )
                )
            }
        }
    }
}
