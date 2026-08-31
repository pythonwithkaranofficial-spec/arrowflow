package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.game.LevelRepository
import com.example.game.PuzzleEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("ArrowFlow", appName)
  }

  @Test
  fun `test level 1 solvability`() {
    val level1 = LevelRepository.getLevel(1)
    assertNotNull(level1)
    assertEquals(1, level1.id)
    val validMoves = PuzzleEngine.getValidMoves(level1.arrows, level1.rows, level1.cols)
    assertTrue("Level 1 should have at least 1 valid move", validMoves.isNotEmpty())
    assertTrue("Level 1 should be solvable", PuzzleEngine.isLevelSolvable(level1.arrows, level1.rows, level1.cols))
  }

  @Test
  fun `test all 9 board shapes and solvability across level tiers`() {
    val testLevels = listOf(1, 10, 15, 25, 40, 60, 80, 105, 135, 175, 220)
    for (lvlId in testLevels) {
      val level = LevelRepository.getLevel(lvlId)
      assertNotNull("Level $lvlId should not be null", level)
      assertTrue("Level $lvlId should have arrows", level.arrows.isNotEmpty())
      assertTrue("Level $lvlId should be solvable", PuzzleEngine.isLevelSolvable(level.arrows, level.rows, level.cols))
    }
  }
}
