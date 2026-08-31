package com.example.game

object PuzzleEngine {

    /**
     * Checks if the given arrow can exit the grid without colliding with any other active arrow.
     */
    fun canArrowExit(
        arrow: ArrowPiece,
        activeArrows: List<ArrowPiece>,
        rows: Int,
        cols: Int
    ): Boolean {
        val otherArrows = activeArrows.filter { it.id != arrow.id }
        if (otherArrows.isEmpty()) return true

        // Build occupancy map of other arrows
        val occupiedCells = HashSet<GridPoint>()
        for (other in otherArrows) {
            occupiedCells.addAll(other.cells)
        }

        // Raycast from the arrow head in the headDirection until boundary
        val dir = arrow.headDirection
        var currX = arrow.headPoint.x + dir.dx
        var currY = arrow.headPoint.y + dir.dy

        while (currX in 0 until cols && currY in 0 until rows) {
            val pt = GridPoint(currX, currY)
            if (occupiedCells.contains(pt)) {
                return false // Blocked by another arrow in front
            }
            currX += dir.dx
            currY += dir.dy
        }

        return true
    }

    /**
     * Returns the trajectory points along which the arrow flies out of the board.
     */
    fun getExitTrajectory(
        arrow: ArrowPiece,
        rows: Int,
        cols: Int
    ): List<GridPoint> {
        val trajectory = mutableListOf<GridPoint>()
        val dir = arrow.headDirection
        var currX = arrow.headPoint.x + dir.dx
        var currY = arrow.headPoint.y + dir.dy

        while (currX in -2..(cols + 2) && currY in -2..(rows + 2)) {
            trajectory.add(GridPoint(currX, currY))
            currX += dir.dx * 2
            currY += dir.dy * 2
        }
        return trajectory
    }

    /**
     * Finds all active arrows that can currently exit freely.
     */
    fun getValidMoves(
        activeArrows: List<ArrowPiece>,
        rows: Int,
        cols: Int
    ): List<ArrowPiece> {
        return activeArrows.filter { canArrowExit(it, activeArrows, rows, cols) }
    }

    /**
     * Returns an optimal hint arrow.
     * Prioritizes arrows whose removal unlocks the most subsequent moves.
     */
    fun getOptimalHint(
        activeArrows: List<ArrowPiece>,
        rows: Int,
        cols: Int
    ): ArrowPiece? {
        val validMoves = getValidMoves(activeArrows, rows, cols)
        if (validMoves.isEmpty()) return null
        if (validMoves.size == 1) return validMoves.first()

        // Lookahead 1 step: choose the arrow that unlocks the most future moves
        var bestArrow = validMoves.first()
        var maxSubsequentMoves = -1

        for (candidate in validMoves) {
            val remaining = activeArrows.filter { it.id != candidate.id }
            val nextValidMoves = getValidMoves(remaining, rows, cols).size
            if (nextValidMoves > maxSubsequentMoves) {
                maxSubsequentMoves = nextValidMoves
                bestArrow = candidate
            }
        }
        return bestArrow
    }

    /**
     * Solves the level recursively to confirm it has at least 1 valid solution.
     */
    fun isLevelSolvable(
        arrows: List<ArrowPiece>,
        rows: Int,
        cols: Int
    ): Boolean {
        if (arrows.isEmpty()) return true
        val memo = HashSet<Set<Int>>()

        fun solve(remaining: List<ArrowPiece>): Boolean {
            if (remaining.isEmpty()) return true
            val stateKey = remaining.map { it.id }.toSet()
            if (memo.contains(stateKey)) return false

            val valid = getValidMoves(remaining, rows, cols)
            for (move in valid) {
                val nextState = remaining.filter { it.id != move.id }
                if (solve(nextState)) return true
            }

            memo.add(stateKey)
            return false
        }

        return solve(arrows)
    }

    /**
     * Calculates the dependency graph and returns the longest dependency chain depth.
     * An edge (A -> B) means Arrow A blocks Arrow B from exiting.
     */
    fun findDependencyDepth(
        arrows: List<ArrowPiece>,
        rows: Int,
        cols: Int
    ): Int {
        if (arrows.isEmpty()) return 0

        // Build mapping from GridPoint to ArrowPiece
        val cellToArrow = HashMap<GridPoint, ArrowPiece>()
        for (arrow in arrows) {
            for (cell in arrow.cells) {
                cellToArrow[cell] = arrow
            }
        }

        // adjacency: blocker -> list of blocked arrows
        val blockedBy = HashMap<Int, MutableSet<Int>>() // key: blocked arrow id, value: set of blocker arrow ids
        for (arrow in arrows) {
            blockedBy[arrow.id] = mutableSetOf()
        }

        for (arrow in arrows) {
            val dir = arrow.headDirection
            var currX = arrow.headPoint.x + dir.dx
            var currY = arrow.headPoint.y + dir.dy

            while (currX in 0 until cols && currY in 0 until rows) {
                val pt = GridPoint(currX, currY)
                val blocker = cellToArrow[pt]
                if (blocker != null && blocker.id != arrow.id) {
                    blockedBy[arrow.id]?.add(blocker.id)
                }
                currX += dir.dx
                currY += dir.dy
            }
        }

        // Compute longest dependency path via memoized depth calculation
        val depthMemo = HashMap<Int, Int>()
        val visiting = HashSet<Int>()

        fun getDepth(arrowId: Int): Int {
            if (depthMemo.containsKey(arrowId)) return depthMemo[arrowId]!!
            if (visiting.contains(arrowId)) return 0 // Cycle detected
            visiting.add(arrowId)

            val blockers = blockedBy[arrowId] ?: emptySet()
            var maxBlockerDepth = 0
            for (blockerId in blockers) {
                maxBlockerDepth = maxOf(maxBlockerDepth, 1 + getDepth(blockerId))
            }

            visiting.remove(arrowId)
            depthMemo[arrowId] = maxBlockerDepth
            return maxBlockerDepth
        }

        var maxDepth = 0
        for (arrow in arrows) {
            maxDepth = maxOf(maxDepth, getDepth(arrow.id))
        }
        return maxDepth
    }

    /**
     * Counts the total number of blocking pairs (A blocks B) on the initial board.
     */
    fun countBlockingPairs(
        arrows: List<ArrowPiece>,
        rows: Int,
        cols: Int
    ): Int {
        if (arrows.isEmpty()) return 0
        val cellToArrow = HashMap<GridPoint, ArrowPiece>()
        for (arrow in arrows) {
            for (cell in arrow.cells) {
                cellToArrow[cell] = arrow
            }
        }

        var count = 0
        for (arrow in arrows) {
            val dir = arrow.headDirection
            var currX = arrow.headPoint.x + dir.dx
            var currY = arrow.headPoint.y + dir.dy
            val seenBlockers = HashSet<Int>()

            while (currX in 0 until cols && currY in 0 until rows) {
                val pt = GridPoint(currX, currY)
                val blocker = cellToArrow[pt]
                if (blocker != null && blocker.id != arrow.id) {
                    if (seenBlockers.add(blocker.id)) {
                        count++
                    }
                }
                currX += dir.dx
                currY += dir.dy
            }
        }
        return count
    }

    /**
     * Measures total corner turns / path complexity in the arrows.
     */
    fun calculatePathComplexity(arrows: List<ArrowPiece>): Int {
        var bends = 0
        for (arrow in arrows) {
            val pts = arrow.cells
            if (pts.size < 3) continue
            for (i in 1 until pts.size - 1) {
                val d1x = pts[i].x - pts[i - 1].x
                val d1y = pts[i].y - pts[i - 1].y
                val d2x = pts[i + 1].x - pts[i].x
                val d2y = pts[i + 1].y - pts[i].y
                if (d1x != d2x || d1y != d2y) {
                    bends++
                }
            }
        }
        return bends
    }

    /**
     * Solves and returns step-by-step solution sequence if solvable.
     */
    fun solveWithMoveSequence(
        arrows: List<ArrowPiece>,
        rows: Int,
        cols: Int
    ): List<Int>? {
        val memo = HashSet<Set<Int>>()

        fun solve(remaining: List<ArrowPiece>, seq: MutableList<Int>): Boolean {
            if (remaining.isEmpty()) return true
            val stateKey = remaining.map { it.id }.toSet()
            if (memo.contains(stateKey)) return false

            val valid = getValidMoves(remaining, rows, cols)
            for (move in valid) {
                seq.add(move.id)
                val nextState = remaining.filter { it.id != move.id }
                if (solve(nextState, seq)) return true
                seq.removeAt(seq.size - 1)
            }

            memo.add(stateKey)
            return false
        }

        val sequence = mutableListOf<Int>()
        val success = solve(arrows, sequence)
        return if (success) sequence else null
    }

    /**
     * Comprehensive difficulty analysis and scoring.
     */
    fun analyzeDifficulty(
        arrows: List<ArrowPiece>,
        rows: Int,
        cols: Int,
        shape: BoardShape,
        variant: Int = 0
    ): PuzzleMetrics {
        val isSolvable = isLevelSolvable(arrows, rows, cols)
        val validMoves = getValidMoves(arrows, rows, cols)
        val initialValidCount = validMoves.size
        val depDepth = findDependencyDepth(arrows, rows, cols)
        val blockingPairs = countBlockingPairs(arrows, rows, cols)
        val pathComplexity = calculatePathComplexity(arrows)

        val totalArrowCells = arrows.sumOf { it.cells.size }
        val validPlayableCells = BoardShapeGeometry.getValidCells(shape, cols, rows, variant).size
        val occupancy = if (validPlayableCells > 0) {
            (totalArrowCells.toFloat() / validPlayableCells).coerceIn(0f, 1f)
        } else {
            0.5f
        }

        // Composite Difficulty Score (0..100)
        val densityScore = occupancy * 25f
        val depthScore = (depDepth * 4.2f).coerceIn(0f, 30f)
        val openingConstraintScore = if (arrows.isNotEmpty()) {
            val ratio = initialValidCount.toFloat() / arrows.size
            ((1f - ratio) * 20f).coerceIn(0f, 20f)
        } else 0f
        val pathScore = if (arrows.isNotEmpty()) {
            ((pathComplexity.toFloat() / arrows.size) * 12f).coerceIn(0f, 12f)
        } else 0f
        val shapeBonus = when (shape) {
            BoardShape.SQUARE, BoardShape.RECTANGLE -> 3f
            BoardShape.DIAMOND, BoardShape.TRIANGLE, BoardShape.CROSS -> 7f
            BoardShape.HEART, BoardShape.PIE -> 10f
            BoardShape.IRREGULAR, BoardShape.HYBRID -> 13f
        }

        val totalScore = (densityScore + depthScore + openingConstraintScore + pathScore + shapeBonus)
            .toInt()
            .coerceIn(5, 100)

        return PuzzleMetrics(
            arrowCount = arrows.size,
            initialValidMoves = initialValidCount,
            dependencyDepth = depDepth,
            totalBlockingPairs = blockingPairs,
            occupancyRatio = occupancy,
            pathComplexity = pathComplexity,
            difficultyScore = totalScore,
            isSolvable = isSolvable
        )
    }
}
