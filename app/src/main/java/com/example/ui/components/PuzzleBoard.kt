package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.game.ArrowPiece
import com.example.game.BoardShape
import com.example.game.BoardShapeGeometry
import com.example.game.Direction
import com.example.game.GridPoint
import com.example.game.LevelData
import com.example.ui.viewmodel.AnimatingArrow
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.math.sqrt

@Composable
fun PuzzleBoard(
    level: LevelData,
    activeArrows: List<ArrowPiece>,
    animatingArrow: AnimatingArrow?,
    shakingArrowId: Int?,
    hintArrowId: Int?,
    onArrowTapped: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    // Pulse animation for hints and tutorial finger
    val infiniteTransition = rememberInfiniteTransition(label = "pulse")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 0.85f,
        targetValue = 1.25f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseScale"
    )
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.4f,
        targetValue = 0.95f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseAlpha"
    )

    // Shaking oscillation
    val shakeOffset by infiniteTransition.animateFloat(
        initialValue = -7f,
        targetValue = 7f,
        animationSpec = infiniteRepeatable(
            animation = tween(50, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "shakeOffset"
    )

    Box(
        modifier = modifier
            .aspectRatio(1f)
            .padding(12.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .testTag("puzzle_canvas")
                .pointerInput(level, activeArrows, animatingArrow) {
                    detectTapGestures { offset ->
                        if (animatingArrow != null) return@detectTapGestures

                        val cols = level.cols
                        val rows = level.rows
                        val cellW = size.width / (cols + 1f)
                        val cellH = size.height / (rows + 1f)

                        // Find closest arrow to touch point
                        var closestArrow: ArrowPiece? = null
                        var minDistance = Float.MAX_VALUE
                        val maxHitDistance = (cellW + cellH) / 2f * 0.75f

                        for (arrow in activeArrows) {
                            val dist = calculateDistanceToArrow(
                                touch = offset,
                                arrow = arrow,
                                cellW = cellW,
                                cellH = cellH
                            )
                            if (dist < minDistance && dist <= maxHitDistance) {
                                minDistance = dist
                                closestArrow = arrow
                            }
                        }

                        closestArrow?.let { onArrowTapped(it.id) }
                    }
                }
        ) {
            val cols = level.cols
            val rows = level.rows
            val cellW = size.width / (cols + 1f)
            val cellH = size.height / (rows + 1f)

            // 1. Draw Grid Dots if enabled
            if (level.showDots) {
                drawGridDots(cols, rows, cellW, cellH, level.boardShape, level.id)
            }

            // 2. Draw Board Shape subtle boundary outline
            drawBoardShapeBoundary(level.boardShape, cols, rows, cellW, cellH, size.width, size.height, level.id)

            // 3. Draw Inactive/Active Arrows
            for (arrow in activeArrows) {
                if (animatingArrow?.arrow?.id == arrow.id) continue

                val isHinted = arrow.id == hintArrowId
                val isShaking = arrow.id == shakingArrowId
                val shake = if (isShaking) Offset(shakeOffset, 0f) else Offset.Zero

                drawArrowPiece(
                    arrow = arrow,
                    cellW = cellW,
                    cellH = cellH,
                    offset = shake,
                    isHinted = isHinted,
                    isShaking = isShaking,
                    pulseAlpha = pulseAlpha,
                    rows = rows,
                    cols = cols
                )
            }

            // 4. Draw Animating/Flying Arrow
            animatingArrow?.let { anim ->
                drawAnimatingArrow(
                    anim = anim,
                    cellW = cellW,
                    cellH = cellH
                )
            }

            // 5. Draw Tutorial Finger for Level 1 when not yet tapped
            if (level.id == 1 && activeArrows.isNotEmpty() && animatingArrow == null) {
                val targetArrow = activeArrows.first()
                val centerPt = targetArrow.cells[targetArrow.cells.size / 2]
                val fx = (centerPt.x + 1) * cellW
                val fy = (centerPt.y + 1) * cellH

                drawTutorialHand(
                    center = Offset(fx, fy),
                    pulseScale = pulseScale,
                    pulseAlpha = pulseAlpha
                )
            }
        }
    }
}

private fun DrawScope.drawGridDots(
    cols: Int,
    rows: Int,
    cellW: Float,
    cellH: Float,
    shape: BoardShape,
    variant: Int
) {
    val baseDim = minOf(cellW, cellH)
    val dotRadius = (baseDim * 0.08f).coerceIn(1.8.dp.toPx(), 3.5.dp.toPx())
    val dotColor = Color(0xFF94A3B8).copy(alpha = 0.65f)

    for (c in 0 until cols) {
        for (r in 0 until rows) {
            val inShape = BoardShapeGeometry.isCellInShape(shape, c, r, cols, rows, variant)
            if (inShape) {
                val x = (c + 1) * cellW
                val y = (r + 1) * cellH
                drawCircle(color = dotColor, radius = dotRadius, center = Offset(x, y))
            }
        }
    }
}

private fun DrawScope.drawBoardShapeBoundary(
    shape: BoardShape,
    cols: Int,
    rows: Int,
    cellW: Float,
    cellH: Float,
    width: Float,
    height: Float,
    variant: Int
) {
    val outlineColor = Color(0xFF6366F1).copy(alpha = 0.18f)
    val dashStroke = Stroke(
        width = 2.dp.toPx(),
        pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f)
    )

    when (shape) {
        BoardShape.SQUARE -> {
            val minDim = minOf(cols, rows)
            val minX = ((cols - minDim) / 2)
            val maxX = minX + minDim - 1
            val minY = ((rows - minDim) / 2)
            val maxY = minY + minDim - 1

            val left = (minX + 0.5f) * cellW
            val right = (maxX + 1.5f) * cellW
            val top = (minY + 0.5f) * cellH
            val bottom = (maxY + 1.5f) * cellH

            drawRoundRect(
                color = outlineColor,
                topLeft = Offset(left, top),
                size = androidx.compose.ui.geometry.Size(right - left, bottom - top),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(16.dp.toPx()),
                style = dashStroke
            )
        }

        BoardShape.RECTANGLE -> {
            val left = 0.5f * cellW
            val right = (cols + 0.5f) * cellW
            val top = 0.5f * cellH
            val bottom = (rows + 0.5f) * cellH

            drawRoundRect(
                color = outlineColor,
                topLeft = Offset(left, top),
                size = androidx.compose.ui.geometry.Size(right - left, bottom - top),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(16.dp.toPx()),
                style = dashStroke
            )
        }

        BoardShape.DIAMOND -> {
            val cx = (cols + 1) * cellW / 2f
            val cy = (rows + 1) * cellH / 2f
            val rx = (cols * 0.52f) * cellW
            val ry = (rows * 0.52f) * cellH

            val path = Path().apply {
                moveTo(cx, cy - ry)
                lineTo(cx + rx, cy)
                lineTo(cx, cy + ry)
                lineTo(cx - rx, cy)
                close()
            }
            drawPath(path = path, color = outlineColor, style = dashStroke)
        }

        BoardShape.TRIANGLE -> {
            val cx = (cols + 1) * cellW / 2f
            val isUpright = (variant % 2 == 0)
            val path = Path()
            if (isUpright) {
                val topY = 0.5f * cellH
                val botY = (rows + 0.5f) * cellH
                val halfW = (cols * 0.52f) * cellW
                path.moveTo(cx, topY)
                path.lineTo(cx + halfW, botY)
                path.lineTo(cx - halfW, botY)
                path.close()
            } else {
                val topY = 0.5f * cellH
                val botY = (rows + 0.5f) * cellH
                val halfW = (cols * 0.52f) * cellW
                path.moveTo(cx - halfW, topY)
                path.lineTo(cx + halfW, topY)
                path.lineTo(cx, botY)
                path.close()
            }
            drawPath(path = path, color = outlineColor, style = dashStroke)
        }

        BoardShape.HEART -> {
            val cx = width / 2f
            val cy = height / 2f + 8f
            val scale = width * 0.38f

            val path = Path().apply {
                var first = true
                for (t in 0..360 step 4) {
                    val rad = t * PI / 180.0
                    val hx = cx + (16 * sin(rad).let { it * it * it } * (scale / 16f)).toFloat()
                    val hy = cy - ((13 * cos(rad) - 5 * cos(2 * rad) - 2 * cos(3 * rad) - cos(4 * rad)) * (scale / 16f)).toFloat()
                    if (first) {
                        moveTo(hx, hy)
                        first = false
                    } else {
                        lineTo(hx, hy)
                    }
                }
                close()
            }
            drawPath(path = path, color = Color(0xFFF43F5E).copy(alpha = 0.25f), style = dashStroke)
        }

        BoardShape.PIE -> {
            val cx = width / 2f
            val cy = height / 2f
            val radius = minOf(width, height) * 0.46f

            val path = Path().apply {
                moveTo(cx, cy)
                arcTo(
                    rect = androidx.compose.ui.geometry.Rect(cx - radius, cy - radius, cx + radius, cy + radius),
                    startAngleDegrees = 210f,
                    sweepAngleDegrees = 180f,
                    forceMoveTo = false
                )
                close()
            }
            drawPath(path = path, color = outlineColor, style = dashStroke)
        }

        BoardShape.CROSS -> {
            val cx = (cols + 1) * cellW / 2f
            val cy = (rows + 1) * cellH / 2f
            val halfThickX = cellW * 1.5f
            val halfThickY = cellH * 1.5f
            val reachX = cellW * (cols * 0.52f)
            val reachY = cellH * (rows * 0.52f)

            val path = Path().apply {
                moveTo(cx - halfThickX, cy - reachY)
                lineTo(cx + halfThickX, cy - reachY)
                lineTo(cx + halfThickX, cy - halfThickY)
                lineTo(cx + reachX, cy - halfThickY)
                lineTo(cx + reachX, cy + halfThickY)
                lineTo(cx + halfThickX, cy + halfThickY)
                lineTo(cx + halfThickX, cy + reachY)
                lineTo(cx - halfThickX, cy + reachY)
                lineTo(cx - halfThickX, cy + halfThickY)
                lineTo(cx - reachX, cy + halfThickY)
                lineTo(cx - reachX, cy - halfThickY)
                lineTo(cx - halfThickX, cy - halfThickY)
                close()
            }
            drawPath(path = path, color = outlineColor, style = dashStroke)
        }

        BoardShape.IRREGULAR, BoardShape.HYBRID -> {
            // Convex-hull style contour for irregular / hybrid geometries
            val cx = width / 2f
            val cy = height / 2f
            val rx = width * 0.45f
            val ry = height * 0.45f
            drawRoundRect(
                color = outlineColor,
                topLeft = Offset(cx - rx, cy - ry),
                size = androidx.compose.ui.geometry.Size(rx * 2, ry * 2),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(24.dp.toPx()),
                style = dashStroke
            )
        }
    }
}

private fun DrawScope.drawArrowPiece(
    arrow: ArrowPiece,
    cellW: Float,
    cellH: Float,
    offset: Offset,
    isHinted: Boolean,
    isShaking: Boolean,
    pulseAlpha: Float,
    rows: Int,
    cols: Int
) {
    val baseDim = minOf(cellW, cellH)
    val strokeW = (baseDim * 0.17f).coerceIn(2.8.dp.toPx(), 7.dp.toPx())
    val headSize = (baseDim * 0.38f).coerceIn(8.dp.toPx(), 16.dp.toPx())
    val baseColor = when {
        isShaking -> Color(0xFFEF4444)
        isHinted -> Color(0xFF0284C7)
        else -> Color(0xFF0F172A)
    }

    // Convert cells to screen coordinates
    val points = arrow.cells.map { pt ->
        Offset(
            x = (pt.x + 1) * cellW + offset.x,
            y = (pt.y + 1) * cellH + offset.y
        )
    }

    if (points.size < 2) return

    val path = Path().apply {
        moveTo(points.first().x, points.first().y)
        for (i in 1 until points.size) {
            lineTo(points[i].x, points[i].y)
        }
    }

    // Hint glow aura & exit preview ray
    if (isHinted) {
        // Glowing halo around arrow
        drawPath(
            path = path,
            color = Color(0xFF38BDF8).copy(alpha = pulseAlpha * 0.6f),
            style = Stroke(
                width = strokeW * 2.2f,
                cap = StrokeCap.Round,
                join = StrokeJoin.Round
            )
        )

        // Exit trajectory ray preview
        val headScreenPt = points.last()
        val dir = arrow.headDirection
        val exitTargetX = headScreenPt.x + dir.dx * cellW * (cols + 1)
        val exitTargetY = headScreenPt.y + dir.dy * cellH * (rows + 1)

        drawLine(
            color = Color(0xFF0284C7).copy(alpha = pulseAlpha * 0.7f),
            start = headScreenPt,
            end = Offset(exitTargetX, exitTargetY),
            strokeWidth = (strokeW * 0.5f).coerceAtLeast(2.dp.toPx()),
            cap = StrokeCap.Round,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f), 0f)
        )
    }

    // Main arrow body stroke
    drawPath(
        path = path,
        color = baseColor,
        style = Stroke(
            width = strokeW,
            cap = StrokeCap.Round,
            join = StrokeJoin.Round
        )
    )

    // Arrowhead at headPoint
    val headPt = points.last()
    val prevPt = points[points.size - 2]
    val angle = atan2((headPt.y - prevPt.y).toDouble(), (headPt.x - prevPt.x).toDouble()).toFloat()

    drawArrowHead(
        tip = headPt,
        angleRad = angle,
        color = baseColor,
        headSize = headSize
    )
}

private fun DrawScope.drawAnimatingArrow(
    anim: AnimatingArrow,
    cellW: Float,
    cellH: Float
) {
    val arrow = anim.arrow
    val progress = anim.progress
    val dir = arrow.headDirection

    // Original points of the arrow in screen coordinates
    val rawPoints = arrow.cells.map { pt ->
        Offset(
            x = (pt.x + 1) * cellW,
            y = (pt.y + 1) * cellH
        )
    }
    if (rawPoints.size < 2) return

    // Extend the arrow's path with a straight exit ray in headDirection
    val lastPt = rawPoints.last()
    val exitDistance = maxOf(cellW, cellH) * 20f
    val exitPoint = Offset(
        x = lastPt.x + dir.dx * exitDistance,
        y = lastPt.y + dir.dy * exitDistance
    )

    // Complete continuous track: from original tail, through all corners/head, and straight out
    val fullTrack = rawPoints + exitPoint
    val numTrackPts = fullTrack.size
    val cumDist = FloatArray(numTrackPts)
    cumDist[0] = 0f
    for (i in 1 until numTrackPts) {
        val dx = fullTrack[i].x - fullTrack[i - 1].x
        val dy = fullTrack[i].y - fullTrack[i - 1].y
        cumDist[i] = cumDist[i - 1] + hypot(dx, dy)
    }

    val arrowLength = cumDist[rawPoints.size - 1]
    val totalTrackLength = cumDist.last()

    // Smooth accelerating departure along the track
    val easeProgress = progress * progress * 0.75f + progress * 0.25f
    val maxTravel = arrowLength + maxOf(cellW, cellH) * 10f
    val travelDist = easeProgress * maxTravel

    val dTail = travelDist
    val dHead = travelDist + arrowLength

    if (dTail >= totalTrackLength) return

    val baseDim = minOf(cellW, cellH)
    val strokeW = (baseDim * 0.17f).coerceIn(2.8.dp.toPx(), 7.dp.toPx())
    val headSize = (baseDim * 0.38f).coerceIn(8.dp.toPx(), 16.dp.toPx())
    val fadeAlpha = (1f - progress * 0.65f).coerceIn(0f, 1f)
    val flyColor = Color(0xFF0284C7).copy(alpha = fadeAlpha)

    // Sample the continuous sub-polyline currently visible between dTail and dHead
    val subPoints = mutableListOf<Offset>()
    val pStart = getPointAtTrackDistance(fullTrack, cumDist, dTail)
    subPoints.add(pStart)

    for (i in 0 until numTrackPts) {
        if (cumDist[i] > dTail + 1f && cumDist[i] < dHead - 1f) {
            subPoints.add(fullTrack[i])
        }
    }

    val pEnd = getPointAtTrackDistance(fullTrack, cumDist, dHead)
    val lastAdded = subPoints.last()
    if (hypot(pEnd.x - lastAdded.x, pEnd.y - lastAdded.y) > 0.5f) {
        subPoints.add(pEnd)
    }

    if (subPoints.size >= 2) {
        val path = Path().apply {
            moveTo(subPoints.first().x, subPoints.first().y)
            for (i in 1 until subPoints.size) {
                lineTo(subPoints[i].x, subPoints[i].y)
            }
        }

        // Cyan glow behind flying arrow along its exact track
        drawPath(
            path = path,
            color = Color(0xFF38BDF8).copy(alpha = fadeAlpha * 0.5f),
            style = Stroke(
                width = strokeW * 2f,
                cap = StrokeCap.Round,
                join = StrokeJoin.Round
            )
        )

        // Main slithering arrow body
        drawPath(
            path = path,
            color = flyColor,
            style = Stroke(
                width = strokeW,
                cap = StrokeCap.Round,
                join = StrokeJoin.Round
            )
        )

        // Dynamic arrowhead oriented along instantaneous tangent
        val headPt = subPoints.last()
        val prevPt = subPoints[subPoints.size - 2]
        val angle = atan2((headPt.y - prevPt.y).toDouble(), (headPt.x - prevPt.x).toDouble()).toFloat()

        drawArrowHead(
            tip = headPt,
            angleRad = angle,
            color = flyColor,
            headSize = headSize
        )

        // Trailing particles along the track
        for (k in 1..4) {
            val pDist = (dHead - k * cellW * 0.35f).coerceAtLeast(0f)
            if (pDist >= dTail) {
                val particlePt = getPointAtTrackDistance(fullTrack, cumDist, pDist)
                val pAlpha = ((1f - progress) * (1f - k * 0.2f)).coerceIn(0f, 1f)
                drawCircle(
                    color = Color(0xFF67E8F9).copy(alpha = pAlpha * 0.85f),
                    radius = (5f - k).coerceAtLeast(1.5f).dp.toPx(),
                    center = particlePt
                )
            }
        }
    }
}

private fun getPointAtTrackDistance(
    track: List<Offset>,
    cumDist: FloatArray,
    dist: Float
): Offset {
    val clampedDist = dist.coerceIn(0f, cumDist.last())
    for (i in 0 until cumDist.size - 1) {
        if (clampedDist <= cumDist[i + 1]) {
            val segLen = cumDist[i + 1] - cumDist[i]
            if (segLen <= 0.001f) return track[i]
            val frac = (clampedDist - cumDist[i]) / segLen
            return Offset(
                x = track[i].x + (track[i + 1].x - track[i].x) * frac,
                y = track[i].y + (track[i + 1].y - track[i].y) * frac
            )
        }
    }
    return track.last()
}

private fun DrawScope.drawArrowHead(
    tip: Offset,
    angleRad: Float,
    color: Color,
    headSize: Float
) {
    val angle1 = angleRad + (145.0 * PI / 180.0).toFloat()
    val angle2 = angleRad - (145.0 * PI / 180.0).toFloat()

    val p1 = Offset(
        x = tip.x + headSize * cos(angle1),
        y = tip.y + headSize * sin(angle1)
    )
    val p2 = Offset(
        x = tip.x + headSize * cos(angle2),
        y = tip.y + headSize * sin(angle2)
    )

    val headPath = Path().apply {
        moveTo(tip.x, tip.y)
        lineTo(p1.x, p1.y)
        lineTo(p2.x, p2.y)
        close()
    }

    drawPath(path = headPath, color = color)
}

private fun DrawScope.drawTutorialHand(
    center: Offset,
    pulseScale: Float,
    pulseAlpha: Float
) {
    // Concentric pulsating rings
    drawCircle(
        color = Color(0xFF0284C7).copy(alpha = pulseAlpha * 0.4f),
        radius = 24.dp.toPx() * pulseScale,
        center = center,
        style = Stroke(width = 3.dp.toPx())
    )
    drawCircle(
        color = Color(0xFF38BDF8).copy(alpha = pulseAlpha * 0.7f),
        radius = 12.dp.toPx() * pulseScale,
        center = center,
        style = Stroke(width = 2.5.dp.toPx())
    )

    // Hand vector silhouette
    val handX = center.x + 8.dp.toPx()
    val handY = center.y + 8.dp.toPx()

    val handPath = Path().apply {
        moveTo(handX, handY)
        lineTo(handX + 16.dp.toPx(), handY + 28.dp.toPx())
        lineTo(handX + 6.dp.toPx(), handY + 28.dp.toPx())
        lineTo(handX + 2.dp.toPx(), handY + 38.dp.toPx())
        lineTo(handX - 6.dp.toPx(), handY + 35.dp.toPx())
        lineTo(handX - 2.dp.toPx(), handY + 25.dp.toPx())
        lineTo(handX - 10.dp.toPx(), handY + 25.dp.toPx())
        close()
    }

    // Shadow
    drawPath(
        path = handPath,
        color = Color(0x33000000)
    )
    // Glove/Hand Body
    drawPath(
        path = handPath,
        color = Color.White
    )
    drawPath(
        path = handPath,
        color = Color(0xFF0F172A),
        style = Stroke(width = 2.dp.toPx())
    )
}

private fun calculateDistanceToArrow(
    touch: Offset,
    arrow: ArrowPiece,
    cellW: Float,
    cellH: Float
): Float {
    val points = arrow.cells.map { pt ->
        Offset((pt.x + 1) * cellW, (pt.y + 1) * cellH)
    }

    var minDist = Float.MAX_VALUE
    for (i in 0 until points.size - 1) {
        val dist = distanceToSegment(touch, points[i], points[i + 1])
        if (dist < minDist) {
            minDist = dist
        }
    }
    return minDist
}

private fun distanceToSegment(p: Offset, a: Offset, b: Offset): Float {
    val dx = b.x - a.x
    val dy = b.y - a.y
    val l2 = dx * dx + dy * dy
    if (l2 == 0f) return hypot(p.x - a.x, p.y - a.y)

    val t = ((p.x - a.x) * dx + (p.y - a.y) * dy) / l2
    val clampedT = t.coerceIn(0f, 1f)
    val projX = a.x + clampedT * dx
    val projY = a.y + clampedT * dy
    return hypot(p.x - projX, p.y - projY)
}
