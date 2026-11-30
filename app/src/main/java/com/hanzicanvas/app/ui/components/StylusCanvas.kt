package com.hanzicanvas.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachPointer
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.hanzicanvas.app.model.GridStyle
import com.hanzicanvas.app.model.StrokePath
import com.hanzicanvas.app.model.StrokePoint

@Composable
fun StylusCanvas(
    strokes: List<StrokePath>,
    gridStyle: GridStyle,
    stylusOnly: Boolean,
    interactive: Boolean,
    overlayReferenceChar: Char? = null,
    onStrokeCompleted: (StrokePath) -> Unit = {},
    modifier: Modifier = Modifier
) {
    // Points are stored in normalized [0f..1f] coordinates so strokes scale cleanly
    // across orientation changes and the side-by-side flip comparison view.
    val activePoints = remember { mutableStateListOf<StrokePoint>() }
    val currentStylusOnly by rememberUpdatedState(stylusOnly)
    val currentOnStrokeCompleted by rememberUpdatedState(onStrokeCompleted)

    val canvasBg = MaterialTheme.colorScheme.surface
    val borderColor = MaterialTheme.colorScheme.outline
    val gridColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)
    val inkColor = MaterialTheme.colorScheme.onSurface
    val overlayColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)
    val density = LocalDensity.current

    BoxWithConstraints(
        modifier = modifier
            .aspectRatio(1f)
            .clip(RoundedCornerShape(20.dp))
            .background(canvasBg)
            .border(2.dp, borderColor, RoundedCornerShape(20.dp)),
        contentAlignment = Alignment.Center
    ) {
        if (overlayReferenceChar != null) {
            val fontSize = with(density) { (maxWidth.toPx() * 0.68f).toSp() }
            Text(
                text = overlayReferenceChar.toString(),
                color = overlayColor,
                fontSize = fontSize,
                fontWeight = FontWeight.Normal
            )
        }

        val inputModifier = if (interactive) {
            Modifier.pointerInput(Unit) {
                awaitEachPointer {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val isStylus = down.type == PointerType.Stylus || down.type == PointerType.Eraser
                    if (currentStylusOnly && !isStylus) {
                        return@awaitEachPointer
                    }

                    val w = size.width.toFloat().coerceAtLeast(1f)
                    val h = size.height.toFloat().coerceAtLeast(1f)

                    down.consume()
                    activePoints.clear()
                    activePoints.add(
                        StrokePoint(
                            offset = Offset(down.position.x / w, down.position.y / h),
                            pressure = down.pressure.coerceIn(0.4f, 1.5f)
                        )
                    )

                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (change.pressed) {
                            change.consume()
                            val norm = Offset(change.position.x / w, change.position.y / h)
                            val last = activePoints.lastOrNull()?.offset
                            if (last == null || (norm - last).getDistance() >= 0.002f) {
                                activePoints.add(
                                    StrokePoint(
                                        offset = norm,
                                        pressure = change.pressure.coerceIn(0.4f, 1.5f)
                                    )
                                )
                            }
                        } else {
                            change.consume()
                            break
                        }
                    }

                    if (activePoints.isNotEmpty()) {
                        currentOnStrokeCompleted(StrokePath(activePoints.toList()))
                        activePoints.clear()
                    }
                }
            }
        } else {
            Modifier
        }

        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .then(inputModifier)
        ) {
            drawPracticeGrid(gridStyle, gridColor)
            val baseStrokePx = (size.width * 0.022f).coerceAtLeast(4f)
            strokes.forEach { stroke ->
                drawInkStroke(stroke.points, inkColor, baseStrokePx)
            }
            if (activePoints.isNotEmpty()) {
                drawInkStroke(activePoints, inkColor, baseStrokePx)
            }
        }
    }
}

private fun DrawScope.drawPracticeGrid(gridStyle: GridStyle, color: Color) {
    if (gridStyle == GridStyle.NONE) return

    val w = size.width
    val h = size.height
    val dash = PathEffect.dashPathEffect(floatArrayOf(12f, 10f), 0f)

    drawLine(color, Offset(w / 2f, 0f), Offset(w / 2f, h), strokeWidth = 2f, pathEffect = dash)
    drawLine(color, Offset(0f, h / 2f), Offset(w, h / 2f), strokeWidth = 2f, pathEffect = dash)

    if (gridStyle == GridStyle.MI) {
        drawLine(color, Offset(0f, 0f), Offset(w, h), strokeWidth = 1.6f, pathEffect = dash)
        drawLine(color, Offset(w, 0f), Offset(0f, h), strokeWidth = 1.6f, pathEffect = dash)
    }
}

private fun DrawScope.drawInkStroke(
    points: List<StrokePoint>,
    color: Color,
    baseWidth: Float
) {
    if (points.isEmpty()) return

    val w = size.width
    val h = size.height

    if (points.size == 1) {
        drawCircle(
            color = color,
            radius = (baseWidth * points[0].pressure) / 2f,
            center = Offset(points[0].offset.x * w, points[0].offset.y * h)
        )
        return
    }

    val avgPressure = points.map { it.pressure }.average().toFloat().coerceIn(0.65f, 1.45f)
    val path = Path().apply {
        val first = points.first().offset
        moveTo(first.x * w, first.y * h)
        for (i in 1 until points.size) {
            val prev = Offset(points[i - 1].offset.x * w, points[i - 1].offset.y * h)
            val curr = Offset(points[i].offset.x * w, points[i].offset.y * h)
            val midX = (prev.x + curr.x) / 2f
            val midY = (prev.y + curr.y) / 2f
            quadraticTo(prev.x, prev.y, midX, midY)
        }
        val last = points.last().offset
        lineTo(last.x * w, last.y * h)
    }

    drawPath(
        path = path,
        color = color,
        style = Stroke(
            width = baseWidth * avgPressure,
            cap = StrokeCap.Round,
            join = StrokeJoin.Round
        )
    )
}
