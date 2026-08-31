package com.example.game

import java.util.Random

object LevelRepository {

    private val cachedLevels = HashMap<Int, LevelData>()

    fun getLevel(id: Int): LevelData {
        val boundedId = id.coerceIn(1, 250)
        return cachedLevels.getOrPut(boundedId) {
            generateLevel(boundedId)
        }
    }

    fun getTotalLevelsCount(): Int = 250

    // Challenge Cadence Sets across the 250-level campaign
    val DEAD_HARD_LEVELS = setOf(
        18, 35, 55, 78, 98, 118, 138, 158, 178, 198, 218, 235, 244, 248, 250
    )

    val EXTREME_HARD_LEVELS = setOf(
        10, 28, 44, 64, 74, 88, 108, 128, 148, 168, 188, 208, 226, 238, 246
    )

    val HARD_LEVELS = setOf(
        6, 14, 24, 38, 48, 60, 70, 82, 92, 102, 114, 124, 134, 144, 154, 164, 174, 184, 194, 204, 214, 222, 232, 240
    )

    fun isRecoveryLevel(id: Int): Boolean {
        if (id <= 5) return false
        val prev = id - 1
        return prev in DEAD_HARD_LEVELS || prev in EXTREME_HARD_LEVELS || prev in HARD_LEVELS
    }

    data class LevelProfile(
        val difficulty: Difficulty,
        val shape: BoardShape,
        val rows: Int,
        val cols: Int,
        val targetArrows: Int,
        val minDepDepth: Int,
        val maxInitialOpenings: Int,
        val title: String,
        val mode: PuzzleMode
    )

    fun getProfileForLevel(id: Int): LevelProfile {
        val shapeForId = when {
            id in 1..5 -> BoardShape.SQUARE
            id in DEAD_HARD_LEVELS -> when (id % 4) {
                0 -> BoardShape.HYBRID
                1 -> BoardShape.IRREGULAR
                2 -> BoardShape.CROSS
                else -> BoardShape.HEART
            }
            id in EXTREME_HARD_LEVELS -> when (id % 5) {
                0 -> BoardShape.HEART
                1 -> BoardShape.PIE
                2 -> BoardShape.TRIANGLE
                3 -> BoardShape.DIAMOND
                else -> BoardShape.IRREGULAR
            }
            id in HARD_LEVELS -> when (id % 5) {
                0 -> BoardShape.DIAMOND
                1 -> BoardShape.TRIANGLE
                2 -> BoardShape.CROSS
                3 -> BoardShape.PIE
                else -> BoardShape.RECTANGLE
            }
            isRecoveryLevel(id) -> when (id % 3) {
                0 -> BoardShape.SQUARE
                1 -> BoardShape.RECTANGLE
                else -> BoardShape.DIAMOND
            }
            // Standard progressive campaign distribution
            id in 6..20 -> if (id % 2 == 0) BoardShape.SQUARE else BoardShape.RECTANGLE
            id in 21..45 -> if (id % 2 == 0) BoardShape.DIAMOND else BoardShape.TRIANGLE
            id in 46..70 -> if (id % 2 == 0) BoardShape.CROSS else BoardShape.TRIANGLE
            id in 71..100 -> if (id % 2 == 0) BoardShape.HEART else BoardShape.PIE
            id in 101..140 -> if (id % 2 == 0) BoardShape.PIE else BoardShape.IRREGULAR
            id in 141..190 -> if (id % 2 == 0) BoardShape.IRREGULAR else BoardShape.HYBRID
            else -> if (id % 2 == 0) BoardShape.HYBRID else BoardShape.IRREGULAR
        }

        val mode = when (id % 4) {
            0 -> PuzzleMode.ESCAPE_GRID
            1 -> PuzzleMode.TAP_AWAY
            2 -> PuzzleMode.FIND_FREE_PATH
            else -> PuzzleMode.CLEAR_BOARD
        }

        return when {
            id in DEAD_HARD_LEVELS -> {
                val grid = if (id >= 150) 13 else 12
                val targetCount = (16 + (id / 15).coerceAtMost(10))
                LevelProfile(
                    difficulty = Difficulty.DEAD_HARD,
                    shape = shapeForId,
                    rows = grid,
                    cols = grid,
                    targetArrows = targetCount,
                    minDepDepth = 6,
                    maxInitialOpenings = 1,
                    title = "Dead Hard: ${shapeForId.displayName}",
                    mode = mode
                )
            }
            id in EXTREME_HARD_LEVELS -> {
                val grid = if (id >= 120) 11 else 10
                val targetCount = (12 + (id / 20).coerceAtMost(8))
                LevelProfile(
                    difficulty = Difficulty.EXTREME_HARD,
                    shape = shapeForId,
                    rows = grid,
                    cols = grid,
                    targetArrows = targetCount,
                    minDepDepth = 5,
                    maxInitialOpenings = 2,
                    title = "Extreme: ${shapeForId.displayName}",
                    mode = mode
                )
            }
            id in HARD_LEVELS -> {
                val grid = if (id >= 100) 10 else 9
                val targetCount = (9 + (id / 30).coerceAtMost(5))
                LevelProfile(
                    difficulty = Difficulty.HARD,
                    shape = shapeForId,
                    rows = grid,
                    cols = grid,
                    targetArrows = targetCount,
                    minDepDepth = 4,
                    maxInitialOpenings = 2,
                    title = "Hard: ${shapeForId.displayName}",
                    mode = mode
                )
            }
            isRecoveryLevel(id) -> {
                val diff = if (id <= 80) Difficulty.EASY else Difficulty.NORMAL
                val targetCount = if (id <= 80) 5 else 6
                LevelProfile(
                    difficulty = diff,
                    shape = shapeForId,
                    rows = 7,
                    cols = 7,
                    targetArrows = targetCount,
                    minDepDepth = 2,
                    maxInitialOpenings = 3,
                    title = "${shapeForId.displayName} Relief",
                    mode = mode
                )
            }
            // Standard progressive campaign tiers
            id in 6..20 -> {
                LevelProfile(
                    difficulty = Difficulty.EASY,
                    shape = shapeForId,
                    rows = 7,
                    cols = 7,
                    targetArrows = 4 + (id - 5) / 4,
                    minDepDepth = 2,
                    maxInitialOpenings = 3,
                    title = "${shapeForId.displayName} Escape",
                    mode = mode
                )
            }
            id in 21..60 -> {
                LevelProfile(
                    difficulty = Difficulty.NORMAL,
                    shape = shapeForId,
                    rows = 8,
                    cols = 8,
                    targetArrows = 7 + (id - 20) / 8,
                    minDepDepth = 3,
                    maxInitialOpenings = 2,
                    title = "${shapeForId.displayName} Maze",
                    mode = mode
                )
            }
            id in 61..130 -> {
                LevelProfile(
                    difficulty = Difficulty.ADVANCED,
                    shape = shapeForId,
                    rows = 9,
                    cols = 9,
                    targetArrows = 10 + (id - 60) / 12,
                    minDepDepth = 4,
                    maxInitialOpenings = 2,
                    title = "${shapeForId.displayName} Puzzle",
                    mode = mode
                )
            }
            id in 131..200 -> {
                LevelProfile(
                    difficulty = Difficulty.ADVANCED,
                    shape = shapeForId,
                    rows = 9,
                    cols = 9,
                    targetArrows = 12 + (id - 130) / 12,
                    minDepDepth = 5,
                    maxInitialOpenings = 2,
                    title = "${shapeForId.displayName} Challenge",
                    mode = mode
                )
            }
            else -> {
                LevelProfile(
                    difficulty = Difficulty.MASTER,
                    shape = shapeForId,
                    rows = 10,
                    cols = 10,
                    targetArrows = 16 + (id - 200) / 10,
                    minDepDepth = 6,
                    maxInitialOpenings = 2,
                    title = "Master: ${shapeForId.displayName}",
                    mode = mode
                )
            }
        }
    }

    private fun generateLevel(id: Int): LevelData {
        return when {
            id == 1 -> createTutorialLevel1()
            id == 2 -> createTutorialLevel2()
            id == 3 -> createTutorialLevel3()
            id == 4 -> createTutorialLevel4()
            id == 5 -> createTutorialLevel5()
            else -> createEngineeredLevel(id)
        }
    }

    // --- LEVEL 1: Single arrow tutorial (Square) ---
    private fun createTutorialLevel1(): LevelData {
        val arrows = listOf(
            ArrowPiece(
                id = 1,
                cells = listOf(GridPoint(2, 4), GridPoint(2, 3), GridPoint(4, 3), GridPoint(4, 2), GridPoint(6, 2)),
                headDirection = Direction.RIGHT
            )
        )
        val metrics = PuzzleEngine.analyzeDifficulty(arrows, 7, 7, BoardShape.SQUARE, 1)
        return LevelData(
            id = 1,
            mode = PuzzleMode.TAP_AWAY,
            difficulty = Difficulty.TUTORIAL,
            title = "Tap Away Arrows",
            rows = 7,
            cols = 7,
            arrows = arrows,
            parMoves = 1,
            boardShape = BoardShape.SQUARE,
            showDots = true,
            metrics = metrics
        )
    }

    // --- LEVEL 2: Two arrows with simple blocking (Square) ---
    private fun createTutorialLevel2(): LevelData {
        val arrows = listOf(
            ArrowPiece(
                id = 1,
                cells = listOf(GridPoint(1, 2), GridPoint(2, 2), GridPoint(4, 2)),
                headDirection = Direction.RIGHT
            ),
            ArrowPiece(
                id = 2,
                cells = listOf(GridPoint(3, 5), GridPoint(3, 4), GridPoint(3, 3)),
                headDirection = Direction.UP
            )
        )
        val metrics = PuzzleEngine.analyzeDifficulty(arrows, 7, 7, BoardShape.SQUARE, 2)
        return LevelData(
            id = 2,
            mode = PuzzleMode.TAP_AWAY,
            difficulty = Difficulty.TUTORIAL,
            title = "Tap Away Arrows",
            rows = 7,
            cols = 7,
            arrows = arrows,
            parMoves = 2,
            boardShape = BoardShape.SQUARE,
            showDots = true,
            metrics = metrics
        )
    }

    // --- LEVEL 3: Three arrows in dependency chain (Square) ---
    private fun createTutorialLevel3(): LevelData {
        val arrows = listOf(
            ArrowPiece(
                id = 1,
                cells = listOf(GridPoint(2, 1), GridPoint(4, 1), GridPoint(5, 1)),
                headDirection = Direction.RIGHT
            ),
            ArrowPiece(
                id = 2,
                cells = listOf(GridPoint(3, 4), GridPoint(3, 3), GridPoint(3, 2)),
                headDirection = Direction.UP
            ),
            ArrowPiece(
                id = 3,
                cells = listOf(GridPoint(5, 5), GridPoint(4, 5), GridPoint(2, 5)),
                headDirection = Direction.LEFT
            )
        )
        val metrics = PuzzleEngine.analyzeDifficulty(arrows, 7, 7, BoardShape.SQUARE, 3)
        return LevelData(
            id = 3,
            mode = PuzzleMode.FIND_FREE_PATH,
            difficulty = Difficulty.TUTORIAL,
            title = "Find the Free Path",
            rows = 7,
            cols = 7,
            arrows = arrows,
            parMoves = 3,
            boardShape = BoardShape.SQUARE,
            showDots = true,
            metrics = metrics
        )
    }

    // --- LEVEL 4: Corner turn arrows (Square) ---
    private fun createTutorialLevel4(): LevelData {
        val arrows = listOf(
            ArrowPiece(
                id = 1,
                cells = listOf(GridPoint(1, 5), GridPoint(1, 2), GridPoint(1, 1)),
                headDirection = Direction.UP
            ),
            ArrowPiece(
                id = 2,
                cells = listOf(GridPoint(4, 1), GridPoint(2, 1)),
                headDirection = Direction.LEFT
            ),
            ArrowPiece(
                id = 3,
                cells = listOf(GridPoint(2, 4), GridPoint(4, 4), GridPoint(4, 2)),
                headDirection = Direction.UP
            ),
            ArrowPiece(
                id = 4,
                cells = listOf(GridPoint(5, 3), GridPoint(5, 5)),
                headDirection = Direction.DOWN
            )
        )
        val metrics = PuzzleEngine.analyzeDifficulty(arrows, 7, 7, BoardShape.SQUARE, 4)
        return LevelData(
            id = 4,
            mode = PuzzleMode.CLEAR_BOARD,
            difficulty = Difficulty.TUTORIAL,
            title = "Clear the Board",
            rows = 7,
            cols = 7,
            arrows = arrows,
            parMoves = 4,
            boardShape = BoardShape.SQUARE,
            showDots = true,
            metrics = metrics
        )
    }

    // --- LEVEL 5: Introducing U-turns (Square) ---
    private fun createTutorialLevel5(): LevelData {
        val arrows = listOf(
            ArrowPiece(
                id = 1,
                cells = listOf(GridPoint(5, 2), GridPoint(5, 1), GridPoint(3, 1), GridPoint(1, 1)),
                headDirection = Direction.LEFT
            ),
            ArrowPiece(
                id = 2,
                cells = listOf(GridPoint(2, 2), GridPoint(2, 4), GridPoint(4, 4)),
                headDirection = Direction.RIGHT
            ),
            ArrowPiece(
                id = 3,
                cells = listOf(GridPoint(3, 5), GridPoint(3, 3)),
                headDirection = Direction.UP
            ),
            ArrowPiece(
                id = 4,
                cells = listOf(GridPoint(1, 3), GridPoint(1, 5)),
                headDirection = Direction.DOWN
            ),
            ArrowPiece(
                id = 5,
                cells = listOf(GridPoint(4, 3), GridPoint(4, 2), GridPoint(4, 1), GridPoint(4, 0)),
                headDirection = Direction.UP
            )
        )
        val metrics = PuzzleEngine.analyzeDifficulty(arrows, 7, 7, BoardShape.SQUARE, 5)
        return LevelData(
            id = 5,
            mode = PuzzleMode.ESCAPE_GRID,
            difficulty = Difficulty.TUTORIAL,
            title = "Escape the Grid",
            rows = 7,
            cols = 7,
            arrows = arrows,
            parMoves = 5,
            boardShape = BoardShape.SQUARE,
            showDots = true,
            metrics = metrics
        )
    }

    // --- PROCEDURAL ENGINE FOR LEVELS 6 TO 250 ---
    private fun createEngineeredLevel(id: Int): LevelData {
        val profile = getProfileForLevel(id)
        val arrows = buildGuaranteedSolvablePuzzle(id, profile)
        val metrics = PuzzleEngine.analyzeDifficulty(arrows, profile.rows, profile.cols, profile.shape, id)

        return LevelData(
            id = id,
            mode = profile.mode,
            difficulty = profile.difficulty,
            title = profile.title,
            rows = profile.rows,
            cols = profile.cols,
            arrows = arrows,
            parMoves = arrows.size,
            boardShape = profile.shape,
            showDots = true,
            metrics = metrics
        )
    }

    /**
     * Builds a guaranteed-solvable, non-overlapping puzzle that meets target complexity.
     */
    private fun buildGuaranteedSolvablePuzzle(
        id: Int,
        profile: LevelProfile
    ): List<ArrowPiece> {
        val validCells = BoardShapeGeometry.getValidCells(profile.shape, profile.cols, profile.rows, id)
        val maxCapacity = (validCells.size / 2.3f).toInt().coerceAtLeast(3)
        val targetCount = profile.targetArrows.coerceAtMost(maxCapacity)

        val seed = id * 10007L + profile.targetArrows * 31L

        // Try up to 25 seeded attempts to find a high-complexity solvable configuration
        for (attempt in 0 until 25) {
            val random = Random(seed + attempt * 7919L)
            val candidate = generateCandidateBoard(
                targetCount = targetCount,
                rows = profile.rows,
                cols = profile.cols,
                validMask = validCells,
                random = random
            )

            if (candidate.size >= 3 && PuzzleEngine.isLevelSolvable(candidate, profile.rows, profile.cols)) {
                return candidate
            }
        }

        // Guaranteed fallback: Solvable cascading labyrinth with non-overlapping cells
        return generateCascadingLabyrinth(
            targetCount = targetCount,
            rows = profile.rows,
            cols = profile.cols,
            validMask = validCells,
            random = Random(seed)
        )
    }

    private fun generateCandidateBoard(
        targetCount: Int,
        rows: Int,
        cols: Int,
        validMask: Set<GridPoint>,
        random: Random
    ): List<ArrowPiece> {
        val arrows = mutableListOf<ArrowPiece>()
        val occupied = HashSet<GridPoint>()
        var id = 1

        val pathTypes = listOf("STRAIGHT", "L_SHAPE", "Z_SHAPE", "U_TURN")

        var attempts = 0
        while (arrows.size < targetCount && attempts < 150) {
            attempts++
            val available = validMask.filter { !occupied.contains(it) }
            if (available.size < 2) break

            val start = available[random.nextInt(available.size)]
            val pType = pathTypes[random.nextInt(pathTypes.size)]

            val piece = buildStrictCandidatePath(
                startPt = start,
                pathType = pType,
                validMask = validMask,
                occupied = occupied,
                random = random,
                arrowId = id
            ) ?: continue

            arrows.add(piece)
            occupied.addAll(piece.cells)
            id++
            attempts = 0
        }

        return arrows
    }

    private fun buildStrictCandidatePath(
        startPt: GridPoint,
        pathType: String,
        validMask: Set<GridPoint>,
        occupied: Set<GridPoint>,
        random: Random,
        arrowId: Int
    ): ArrowPiece? {
        val dirEntries = Direction.entries
        val d1 = dirEntries[random.nextInt(dirEntries.size)]

        when (pathType) {
            "STRAIGHT" -> {
                val len = random.nextInt(2, 5)
                val cells = mutableListOf<GridPoint>()
                var curr = startPt
                for (s in 0 until len) {
                    if (!validMask.contains(curr) || occupied.contains(curr) || cells.contains(curr)) return null
                    cells.add(curr)
                    if (s < len - 1) {
                        curr = GridPoint(curr.x + d1.dx, curr.y + d1.dy)
                    }
                }
                if (cells.size < 2) return null
                return ArrowPiece(id = arrowId, cells = cells, headDirection = d1, colorVariant = arrowId % 3)
            }

            "L_SHAPE" -> {
                val len1 = random.nextInt(2, 4)
                val len2 = random.nextInt(1, 3)
                val d2 = if (d1 == Direction.UP || d1 == Direction.DOWN) {
                    if (random.nextBoolean()) Direction.LEFT else Direction.RIGHT
                } else {
                    if (random.nextBoolean()) Direction.UP else Direction.DOWN
                }

                val cells = mutableListOf<GridPoint>()
                var curr = startPt
                for (s in 0 until len1) {
                    if (!validMask.contains(curr) || occupied.contains(curr) || cells.contains(curr)) return null
                    cells.add(curr)
                    if (s < len1 - 1) {
                        curr = GridPoint(curr.x + d1.dx, curr.y + d1.dy)
                    }
                }

                curr = GridPoint(cells.last().x + d2.dx, cells.last().y + d2.dy)
                for (s in 0 until len2) {
                    if (!validMask.contains(curr) || occupied.contains(curr) || cells.contains(curr)) return null
                    cells.add(curr)
                    if (s < len2 - 1) {
                        curr = GridPoint(curr.x + d2.dx, curr.y + d2.dy)
                    }
                }
                if (cells.size < 2) return null
                return ArrowPiece(id = arrowId, cells = cells, headDirection = d2, colorVariant = arrowId % 3)
            }

            "Z_SHAPE" -> {
                val d2 = if (d1 == Direction.UP || d1 == Direction.DOWN) {
                    if (random.nextBoolean()) Direction.LEFT else Direction.RIGHT
                } else {
                    if (random.nextBoolean()) Direction.UP else Direction.DOWN
                }
                val d3 = d1

                val cells = mutableListOf<GridPoint>()
                var curr = startPt
                for (s in 0 until 2) {
                    if (!validMask.contains(curr) || occupied.contains(curr) || cells.contains(curr)) return null
                    cells.add(curr)
                    if (s < 1) curr = GridPoint(curr.x + d1.dx, curr.y + d1.dy)
                }

                curr = GridPoint(cells.last().x + d2.dx, cells.last().y + d2.dy)
                for (s in 0 until 2) {
                    if (!validMask.contains(curr) || occupied.contains(curr) || cells.contains(curr)) return null
                    cells.add(curr)
                    if (s < 1) curr = GridPoint(curr.x + d2.dx, curr.y + d2.dy)
                }

                curr = GridPoint(cells.last().x + d3.dx, cells.last().y + d3.dy)
                if (!validMask.contains(curr) || occupied.contains(curr) || cells.contains(curr)) return null
                cells.add(curr)

                if (cells.size < 3) return null
                return ArrowPiece(id = arrowId, cells = cells, headDirection = d3, colorVariant = arrowId % 3)
            }

            "U_TURN" -> {
                val d2 = if (d1 == Direction.UP || d1 == Direction.DOWN) {
                    if (random.nextBoolean()) Direction.LEFT else Direction.RIGHT
                } else {
                    if (random.nextBoolean()) Direction.UP else Direction.DOWN
                }
                val d3 = d1.opposite

                val cells = mutableListOf<GridPoint>()
                var curr = startPt
                for (s in 0 until 2) {
                    if (!validMask.contains(curr) || occupied.contains(curr) || cells.contains(curr)) return null
                    cells.add(curr)
                    if (s < 1) curr = GridPoint(curr.x + d1.dx, curr.y + d1.dy)
                }

                curr = GridPoint(cells.last().x + d2.dx, cells.last().y + d2.dy)
                for (s in 0 until 2) {
                    if (!validMask.contains(curr) || occupied.contains(curr) || cells.contains(curr)) return null
                    cells.add(curr)
                    if (s < 1) curr = GridPoint(curr.x + d2.dx, curr.y + d2.dy)
                }

                curr = GridPoint(cells.last().x + d3.dx, cells.last().y + d3.dy)
                if (!validMask.contains(curr) || occupied.contains(curr) || cells.contains(curr)) return null
                cells.add(curr)

                if (cells.size < 3) return null
                return ArrowPiece(id = arrowId, cells = cells, headDirection = d3, colorVariant = arrowId % 3)
            }

            else -> return null
        }
    }

    /**
     * Fallback: Guaranteed solvable pinwheel labyrinth where arrows peel off layer-by-layer.
     */
    private fun generateCascadingLabyrinth(
        targetCount: Int,
        rows: Int,
        cols: Int,
        validMask: Set<GridPoint>,
        random: Random
    ): List<ArrowPiece> {
        val result = mutableListOf<ArrowPiece>()
        val occupied = HashSet<GridPoint>()
        var id = 1

        val ringCount = minOf(rows, cols) / 2
        for (ring in 0 until ringCount) {
            if (result.size >= targetCount) break

            val top = ring
            val bottom = rows - 1 - ring
            val left = ring
            val right = cols - 1 - ring

            // Top row
            var c = left
            while (c <= right - 1 && result.size < targetCount) {
                val p1 = GridPoint(c, top)
                val p2 = GridPoint(c + 1, top)
                if (validMask.contains(p1) && validMask.contains(p2) && !occupied.contains(p1) && !occupied.contains(p2)) {
                    val cells = listOf(p1, p2)
                    result.add(ArrowPiece(id = id++, cells = cells, headDirection = Direction.RIGHT, colorVariant = id % 3))
                    occupied.addAll(cells)
                    c += 2
                } else {
                    c++
                }
            }

            // Right col
            var r = top
            while (r <= bottom - 1 && result.size < targetCount) {
                val p1 = GridPoint(right, r)
                val p2 = GridPoint(right, r + 1)
                if (validMask.contains(p1) && validMask.contains(p2) && !occupied.contains(p1) && !occupied.contains(p2)) {
                    val cells = listOf(p1, p2)
                    result.add(ArrowPiece(id = id++, cells = cells, headDirection = Direction.DOWN, colorVariant = id % 3))
                    occupied.addAll(cells)
                    r += 2
                } else {
                    r++
                }
            }

            // Bottom row
            c = right
            while (c >= left + 1 && result.size < targetCount) {
                val p1 = GridPoint(c, bottom)
                val p2 = GridPoint(c - 1, bottom)
                if (validMask.contains(p1) && validMask.contains(p2) && !occupied.contains(p1) && !occupied.contains(p2)) {
                    val cells = listOf(p1, p2)
                    result.add(ArrowPiece(id = id++, cells = cells, headDirection = Direction.LEFT, colorVariant = id % 3))
                    occupied.addAll(cells)
                    c -= 2
                } else {
                    c--
                }
            }

            // Left col
            r = bottom
            while (r >= top + 1 && result.size < targetCount) {
                val p1 = GridPoint(left, r)
                val p2 = GridPoint(left, r - 1)
                if (validMask.contains(p1) && validMask.contains(p2) && !occupied.contains(p1) && !occupied.contains(p2)) {
                    val cells = listOf(p1, p2)
                    result.add(ArrowPiece(id = id++, cells = cells, headDirection = Direction.UP, colorVariant = id % 3))
                    occupied.addAll(cells)
                    r -= 2
                } else {
                    r--
                }
            }
        }

        // Fill remaining islands
        val remaining = validMask.filter { !occupied.contains(it) }.shuffled(random)
        for (pt in remaining) {
            if (result.size >= targetCount) break
            if (occupied.contains(pt)) continue

            for (dir in Direction.entries) {
                val nextPt = GridPoint(pt.x + dir.dx, pt.y + dir.dy)
                if (validMask.contains(nextPt) && !occupied.contains(nextPt)) {
                    val cells = listOf(pt, nextPt)
                    result.add(
                        ArrowPiece(
                            id = id++,
                            cells = cells,
                            headDirection = dir,
                            colorVariant = id % 3
                        )
                    )
                    occupied.addAll(cells)
                    break
                }
            }
        }

        return result
    }
}
