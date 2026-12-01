package com.minimal.scratchpad.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationEndReason
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

private const val HOLD_DURATION_MS = 3000
private const val CANCEL_RESET_MS = 150

/**
 * Top-right 3-second hold-to-clear trash icon drawn purely with Compose Canvas.
 * Displays a circular red progress arc (base08) during press; triggers LongPress haptic and [onClear] at 3s.
 */
@Composable
fun HoldToClearButton(
    onClear: () -> Unit,
    modifier: Modifier = Modifier
) {
    val progress = remember { Animatable(0f) }
    var isHolding by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val currentOnClear by rememberUpdatedState(onClear)

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(44.dp)
            .semantics {
                contentDescription = "Hold 3 seconds to clear scratchpad"
                role = Role.Button
            }
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    isHolding = true

                    val holdJob = scope.launch {
                        try {
                            val result = progress.animateTo(
                                targetValue = 1f,
                                animationSpec = tween(
                                    durationMillis = HOLD_DURATION_MS,
                                    easing = LinearEasing
                                )
                            )
                            if (result.endReason == AnimationEndReason.Finished && progress.value >= 1f) {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                currentOnClear()
                                isHolding = false
                                progress.snapTo(0f)
                            }
                        } catch (_: CancellationException) {
                            // Released before 3 seconds; reset handled below.
                        }
                    }

                    waitForUpOrCancellation()
                    isHolding = false
                    if (holdJob.isActive) {
                        holdJob.cancel()
                        scope.launch {
                            progress.animateTo(
                                targetValue = 0f,
                                animationSpec = tween(durationMillis = CANCEL_RESET_MS)
                            )
                        }
                    }
                }
            }
    ) {
        Canvas(modifier = Modifier.size(40.dp)) {
            val strokeWidth = 2.dp.toPx()
            val ringStroke = 2.5.dp.toPx()
            val currentProgress = progress.value
            val iconColor = if (isHolding || currentProgress > 0f) {
                Base16Palette.base08
            } else {
                Base16Palette.base03
            }

            // Circular progress track & active red arc (base08)
            if (currentProgress > 0f) {
                val inset = ringStroke / 2f
                val arcSize = Size(size.width - ringStroke, size.height - ringStroke)
                drawArc(
                    color = Base16Palette.base01,
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(width = ringStroke)
                )
                drawArc(
                    color = Base16Palette.base08,
                    startAngle = -90f,
                    sweepAngle = 360f * currentProgress,
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(width = ringStroke, cap = StrokeCap.Round)
                )
            }

            // Minimal Canvas-drawn trash can icon centered inside the ring
            val cx = size.width / 2f
            val cy = size.height / 2f
            val iconW = size.width * 0.36f
            val iconH = size.height * 0.42f
            val left = cx - iconW / 2f
            val right = cx + iconW / 2f
            val top = cy - iconH / 2f
            val bottom = cy + iconH / 2f

            val lidY = top + iconH * 0.18f
            val handleW = iconW * 0.40f

            // Lid handle
            drawLine(
                color = iconColor,
                start = Offset(cx - handleW / 2f, top),
                end = Offset(cx + handleW / 2f, top),
                strokeWidth = strokeWidth,
                cap = StrokeCap.Round
            )
            // Lid horizontal bar
            drawLine(
                color = iconColor,
                start = Offset(left - iconW * 0.12f, lidY),
                end = Offset(right + iconW * 0.12f, lidY),
                strokeWidth = strokeWidth,
                cap = StrokeCap.Round
            )
            // Can body outline (left, bottom, right)
            val bodyInset = iconW * 0.08f
            drawLine(
                color = iconColor,
                start = Offset(left + bodyInset, lidY),
                end = Offset(left + bodyInset * 1.6f, bottom),
                strokeWidth = strokeWidth,
                cap = StrokeCap.Round
            )
            drawLine(
                color = iconColor,
                start = Offset(left + bodyInset * 1.6f, bottom),
                end = Offset(right - bodyInset * 1.6f, bottom),
                strokeWidth = strokeWidth,
                cap = StrokeCap.Round
            )
            drawLine(
                color = iconColor,
                start = Offset(right - bodyInset * 1.6f, bottom),
                end = Offset(right - bodyInset, lidY),
                strokeWidth = strokeWidth,
                cap = StrokeCap.Round
            )
            // Two subtle inner vertical ribs
            val ribTop = lidY + iconH * 0.22f
            val ribBottom = bottom - iconH * 0.18f
            val ribOffset = iconW * 0.16f
            drawLine(
                color = iconColor,
                start = Offset(cx - ribOffset, ribTop),
                end = Offset(cx - ribOffset, ribBottom),
                strokeWidth = strokeWidth * 0.85f,
                cap = StrokeCap.Round
            )
            drawLine(
                color = iconColor,
                start = Offset(cx + ribOffset, ribTop),
                end = Offset(cx + ribOffset, ribBottom),
                strokeWidth = strokeWidth * 0.85f,
                cap = StrokeCap.Round
            )
        }
    }
}
