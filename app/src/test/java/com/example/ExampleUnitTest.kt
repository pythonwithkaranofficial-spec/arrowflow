package com.example

import com.example.game.BoardShapeGeometry
import com.example.game.Difficulty
import com.example.game.LevelRepository
import com.example.game.PuzzleEngine
import org.junit.Assert.*
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun testAll250LevelsAreSolvableAndValid() {
        val totalLevels = LevelRepository.getTotalLevelsCount()
        assertEquals(250, totalLevels)

        for (id in 1..totalLevels) {
            val level = LevelRepository.getLevel(id)
            assertNotNull("Level $id should not be null", level)
            assertTrue("Level $id should have arrows", level.arrows.isNotEmpty())
            assertTrue("Level $id should have positive rows/cols", level.rows > 0 && level.cols > 0)

            // Check that no arrows overlap within the level
            val occupied = HashSet<Pair<Int, Int>>()
            for (arrow in level.arrows) {
                assertTrue("Arrow ${arrow.id} in level $id must have at least 2 cells", arrow.cells.size >= 2)
                for (cell in arrow.cells) {
                    val coord = Pair(cell.x, cell.y)
                    if (occupied.contains(coord)) {
                        fail("Overlap detected in Level $id on arrow ${arrow.id} at $coord. Level shape: ${level.boardShape}, total arrows: ${level.arrows.size}")
                    }
                    occupied.add(coord)

                    // Ensure cell is within board bounds
                    assertTrue("Cell $cell out of bounds in level $id", cell.x in 0 until level.cols && cell.y in 0 until level.rows)
                }
            }

            // Check solvability
            val isSolvable = PuzzleEngine.isLevelSolvable(level.arrows, level.rows, level.cols)
            assertTrue("Level $id (${level.difficulty}, ${level.boardShape}, ${level.arrows.size} arrows) MUST be solvable", isSolvable)
        }
    }

    @Test
    fun testChallengeCadenceDistribution() {
        for (deadHardId in LevelRepository.DEAD_HARD_LEVELS) {
            val level = LevelRepository.getLevel(deadHardId)
            assertEquals("Level $deadHardId must be DEAD_HARD", Difficulty.DEAD_HARD, level.difficulty)
            assertTrue("Level $deadHardId must have substantial arrows for peak challenge", level.arrows.size >= 15)
        }

        for (extremeId in LevelRepository.EXTREME_HARD_LEVELS) {
            val level = LevelRepository.getLevel(extremeId)
            assertEquals("Level $extremeId must be EXTREME_HARD", Difficulty.EXTREME_HARD, level.difficulty)
        }

        for (hardId in LevelRepository.HARD_LEVELS) {
            val level = LevelRepository.getLevel(hardId)
            assertEquals("Level $hardId must be HARD", Difficulty.HARD, level.difficulty)
        }
    }

    @Test
    fun testMotivationalEngineGeneratesUniqueThreeWordMottos() {
        for (id in 1..250) {
            val level = LevelRepository.getLevel(id)
            val motivation = com.example.util.MotivationalEngine.getMotivation(
                levelId = id,
                starsEarned = 3,
                movesTaken = level.parMoves,
                parMoves = level.parMoves
            )

            // Check 3-word structure
            val words = motivation.threeWordMotto.trim().split("\\s+".toRegex())
            assertEquals("Motto for level $id must contain exactly 3 words: '${motivation.threeWordMotto}'", 3, words.size)
            assertTrue("Inspirational subtext for level $id must be present", motivation.inspirationalSubtext.isNotBlank())
            assertFalse("Must not contain legacy 'Train Your Brain' text", motivation.threeWordMotto.contains("Train Your Brain", ignoreCase = true))
            assertFalse("Subtext must not contain 'Train Your Brain'", motivation.inspirationalSubtext.contains("Train Your Brain", ignoreCase = true))
        }
    }
}
