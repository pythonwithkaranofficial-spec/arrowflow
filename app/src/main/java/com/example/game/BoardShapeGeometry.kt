package com.example.game

import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.math.PI

object BoardShapeGeometry {

    /**
     * Returns whether a particular grid point (col, row) is part of the playable board shape.
     */
    fun isCellInShape(
        shape: BoardShape,
        col: Int,
        row: Int,
        cols: Int,
        rows: Int,
        variant: Int = 0
    ): Boolean {
        if (col !in 0 until cols || row !in 0 until rows) return false

        val cx = (cols - 1) / 2.0
        val cy = (rows - 1) / 2.0
        val rx = (cols - 1) / 2.0
        val ry = (rows - 1) / 2.0

        val nx = if (rx > 0) (col - cx) / rx else 0.0
        val ny = if (ry > 0) (row - cy) / ry else 0.0

        return when (shape) {
            BoardShape.SQUARE -> {
                // Centered square region
                val minDim = minOf(cols, rows)
                val minX = ((cols - minDim) / 2)
                val maxX = minX + minDim - 1
                val minY = ((rows - minDim) / 2)
                val maxY = minY + minDim - 1
                col in minX..maxX && row in minY..maxY
            }

            BoardShape.RECTANGLE -> {
                // Full grid is playable
                true
            }

            BoardShape.DIAMOND -> {
                // Diamond / Rhombus Manhattan distance <= 1.05
                val manhattan = abs(nx) + abs(ny)
                manhattan <= 1.08
            }

            BoardShape.TRIANGLE -> {
                val isUpright = (variant % 2 == 0)
                if (isUpright) {
                    // Triangle pointing up (Apex at top center)
                    val progressY = (row.toDouble() / (rows - 1).coerceAtLeast(1))
                    val halfWidth = progressY * 0.95 + 0.12
                    abs(nx) <= halfWidth && row >= 0
                } else {
                    // Triangle pointing down (Apex at bottom center)
                    val progressY = ((rows - 1 - row).toDouble() / (rows - 1).coerceAtLeast(1))
                    val halfWidth = progressY * 0.95 + 0.12
                    abs(nx) <= halfWidth && row < rows
                }
            }

            BoardShape.HEART -> {
                // Smooth cardiod heart equation
                val adjY = ny - 0.2
                val a = nx * nx + adjY * adjY - 0.78
                val heartImplicit = a * a * a - nx * nx * (adjY * adjY * adjY)
                heartImplicit <= 0.08
            }

            BoardShape.PIE -> {
                // Sector / Wedge (Quarter or 120-degree wedge from top-left or bottom-center)
                val dist = hypot(nx, ny)
                val angle = (atan2(ny, nx) * 180.0 / PI + 360.0) % 360.0
                when (variant % 3) {
                    0 -> {
                        // 120-degree upper-right wedge
                        dist <= 1.05 && (angle in 210.0..360.0 || angle in 0.0..30.0)
                    }
                    1 -> {
                        // 90-degree quadrant wedge from corner
                        val cDist = hypot(col.toDouble() / (cols - 1), row.toDouble() / (rows - 1))
                        cDist <= 1.05
                    }
                    else -> {
                        // Semi-circular downward wedge
                        dist <= 1.02 && ny >= -0.25
                    }
                }
            }

            BoardShape.CROSS -> {
                // Cross / Plus symbol (Central horizontal + vertical bars)
                val thickX = (cols * 0.2).coerceAtLeast(1.0)
                val thickY = (rows * 0.2).coerceAtLeast(1.0)
                abs(col - cx) <= thickX || abs(row - cy) <= thickY
            }

            BoardShape.IRREGULAR -> {
                when (variant % 4) {
                    0 -> {
                        // Stepped terrace / Diagonal staircase
                        val sum = col + row
                        sum in 2..(cols + rows - 4) && abs(nx - ny) <= 0.85
                    }
                    1 -> {
                        // Chamfered Hexagonal / Octagonal corner cutouts
                        val cornerCut = (cols * 0.26).coerceAtLeast(1.0)
                        val inTopLeft = col + row < cornerCut
                        val inTopRight = (cols - 1 - col) + row < cornerCut
                        val inBottomLeft = col + (rows - 1 - row) < cornerCut
                        val inBottomRight = (cols - 1 - col) + (rows - 1 - row) < cornerCut
                        !(inTopLeft || inTopRight || inBottomLeft || inBottomRight)
                    }
                    2 -> {
                        // L-shaped asymmetric compound
                        val isLeftCol = col < cols * 0.65
                        val isBottomRow = row >= rows * 0.35
                        isLeftCol || isBottomRow
                    }
                    else -> {
                        // Asymmetrical notched polygon
                        val isNotch1 = col < cols * 0.3 && row < rows * 0.3
                        val isNotch2 = col >= cols * 0.7 && row >= rows * 0.7
                        !(isNotch1 || isNotch2)
                    }
                }
            }

            BoardShape.HYBRID -> {
                when (variant % 4) {
                    0 -> {
                        // Diamond + Central Cross Arms
                        val isDiamond = (abs(nx) + abs(ny)) <= 1.0
                        val isCrossArm = abs(nx) <= 0.25 || abs(ny) <= 0.25
                        isDiamond || isCrossArm
                    }
                    1 -> {
                        // Heart with Winged Satellite blocks
                        val adjY = ny - 0.2
                        val a = nx * nx + adjY * adjY - 0.75
                        val isHeart = (a * a * a - nx * nx * (adjY * adjY * adjY)) <= 0.06
                        val isWing = abs(ny) <= 0.25 && abs(nx) <= 0.95
                        isHeart || isWing
                    }
                    2 -> {
                        // Castle / Crown Battlements (Solid lower half + notched towers)
                        if (row >= rows * 0.4) {
                            true
                        } else {
                            val towerWidth = cols / 5
                            (col / towerWidth.coerceAtLeast(1)) % 2 == 0
                        }
                    }
                    else -> {
                        // Hourglass / Dual Triangular Nexus
                        val isHourglass = abs(nx) <= (abs(ny) * 0.9 + 0.15)
                        val isCenterBar = abs(ny) <= 0.2 && abs(nx) <= 0.8
                        isHourglass || isCenterBar
                    }
                }
            }
        }
    }

    /**
     * Returns the full set of valid GridPoints for the specified shape.
     */
    fun getValidCells(
        shape: BoardShape,
        cols: Int,
        rows: Int,
        variant: Int = 0
    ): Set<GridPoint> {
        val result = HashSet<GridPoint>()
        for (c in 0 until cols) {
            for (r in 0 until rows) {
                if (isCellInShape(shape, c, r, cols, rows, variant)) {
                    result.add(GridPoint(c, r))
                }
            }
        }
        // Fallback: if shape mask produced too few cells, default to rectangle
        if (result.size < 6) {
            for (c in 0 until cols) {
                for (r in 0 until rows) {
                    result.add(GridPoint(c, r))
                }
            }
        }
        return result
    }
}
