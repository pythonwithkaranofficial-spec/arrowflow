package com.example.game

enum class Direction(val dx: Int, val dy: Int, val angleDegrees: Float) {
    UP(0, -1, 270f),
    RIGHT(1, 0, 0f),
    DOWN(0, 1, 90f),
    LEFT(-1, 0, 180f);

    val opposite: Direction
        get() = when (this) {
            UP -> DOWN
            DOWN -> UP
            LEFT -> RIGHT
            RIGHT -> LEFT
        }
}

data class GridPoint(val x: Int, val y: Int)

data class ArrowPiece(
    val id: Int,
    val cells: List<GridPoint>,
    val headDirection: Direction,
    val colorVariant: Int = 0
) {
    val headPoint: GridPoint
        get() = cells.last()

    val tailPoint: GridPoint
        get() = cells.first()

    val length: Int
        get() = cells.size
}

enum class PuzzleMode(val displayTitle: String) {
    TAP_AWAY("Tap Away Arrows"),
    FIND_FREE_PATH("Find the Free Path"),
    CLEAR_BOARD("Clear the Board"),
    ESCAPE_GRID("Escape the Grid"),
    SHAPE_PUZZLE("Shape Escape")
}

enum class Difficulty(val label: String, val badgeColor: Long) {
    TUTORIAL("Tutorial", 0xFF10B981),
    EASY("Easy", 0xFF3B82F6),
    NORMAL("Normal", 0xFF6366F1),
    ADVANCED("Advanced", 0xFF8B5CF6),
    HARD("Hard", 0xFFF59E0B),
    EXTREME_HARD("Extreme", 0xFFEF4444),
    DEAD_HARD("Dead Hard", 0xFFDC2626),
    MASTER("Master", 0xFF4338CA)
}

enum class BoardShape(val displayName: String) {
    SQUARE("Square"),
    RECTANGLE("Rectangle"),
    DIAMOND("Diamond"),
    TRIANGLE("Triangle"),
    HEART("Heart"),
    PIE("Pie Wedge"),
    CROSS("Cross Plus"),
    IRREGULAR("Free-form"),
    HYBRID("Mixed Hybrid")
}

data class PuzzleMetrics(
    val arrowCount: Int,
    val initialValidMoves: Int,
    val dependencyDepth: Int,
    val totalBlockingPairs: Int,
    val occupancyRatio: Float,
    val pathComplexity: Int,
    val difficultyScore: Int,
    val isSolvable: Boolean
)

data class LevelData(
    val id: Int,
    val mode: PuzzleMode,
    val difficulty: Difficulty,
    val title: String,
    val rows: Int,
    val cols: Int,
    val arrows: List<ArrowPiece>,
    val parMoves: Int,
    val boardShape: BoardShape = BoardShape.RECTANGLE,
    val showDots: Boolean = true,
    val metrics: PuzzleMetrics? = null
)
