package com.example.data

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

data class UserSettings(
    val soundEnabled: Boolean = true,
    val musicEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val hintsCount: Int = 3,
    val hearts: Int = 3,
    val lastHeartTimestamp: Long = 0L,
    val currentLevel: Int = 1
)

class GameRepository(
    private val context: Context,
    private val progressDao: ProgressDao
) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences("arrowflow_prefs", Context.MODE_PRIVATE)

    private val _settingsFlow = MutableStateFlow(loadSettings())
    val settingsFlow = _settingsFlow.asStateFlow()

    val allProgress: Flow<List<LevelProgressEntity>> = progressDao.getAllProgress()
    val completedCount: Flow<Int> = progressDao.getCompletedLevelsCount()
    val totalStars: Flow<Int> = progressDao.getTotalStarsCount()

    init {
        checkHeartRegeneration()
    }

    private fun loadSettings(): UserSettings {
        return UserSettings(
            soundEnabled = prefs.getBoolean("sound_enabled", true),
            musicEnabled = prefs.getBoolean("music_enabled", true),
            hapticsEnabled = prefs.getBoolean("haptics_enabled", true),
            hintsCount = prefs.getInt("hints_count", 3),
            hearts = prefs.getInt("hearts", 3),
            lastHeartTimestamp = prefs.getLong("last_heart_ts", System.currentTimeMillis()),
            currentLevel = prefs.getInt("current_level", 1)
        )
    }

    fun checkHeartRegeneration() {
        val current = _settingsFlow.value
        if (current.hearts >= 3) {
            if (current.lastHeartTimestamp != 0L) {
                prefs.edit().putLong("last_heart_ts", 0L).apply()
                _settingsFlow.value = current.copy(lastHeartTimestamp = 0L)
            }
            return
        }

        val now = System.currentTimeMillis()
        val regenIntervalMs = 20 * 60 * 1000L // 20 minutes per heart
        val elapsed = now - current.lastHeartTimestamp
        val recovered = (elapsed / regenIntervalMs).toInt()

        if (recovered > 0) {
            val newHearts = (current.hearts + recovered).coerceAtMost(3)
            val newTimestamp = if (newHearts >= 3) 0L else current.lastHeartTimestamp + (recovered * regenIntervalMs)
            prefs.edit()
                .putInt("hearts", newHearts)
                .putLong("last_heart_ts", newTimestamp)
                .apply()
            _settingsFlow.value = current.copy(hearts = newHearts, lastHeartTimestamp = newTimestamp)
        }
    }

    fun consumeHeart(): Boolean {
        val current = _settingsFlow.value
        if (current.hearts <= 0) return false
        val newHearts = current.hearts - 1
        val newTimestamp = if (current.hearts == 3) System.currentTimeMillis() else current.lastHeartTimestamp
        prefs.edit()
            .putInt("hearts", newHearts)
            .putLong("last_heart_ts", newTimestamp)
            .apply()
        _settingsFlow.value = current.copy(hearts = newHearts, lastHeartTimestamp = newTimestamp)
        return true
    }

    fun restoreFullHearts() {
        prefs.edit()
            .putInt("hearts", 3)
            .putLong("last_heart_ts", 0L)
            .apply()
        _settingsFlow.value = _settingsFlow.value.copy(hearts = 3, lastHeartTimestamp = 0L)
    }

    fun addHeart(): Boolean {
        val current = _settingsFlow.value
        if (current.hearts >= 3) return false
        val newHearts = current.hearts + 1
        val newTimestamp = if (newHearts >= 3) 0L else current.lastHeartTimestamp
        prefs.edit()
            .putInt("hearts", newHearts)
            .putLong("last_heart_ts", newTimestamp)
            .apply()
        _settingsFlow.value = current.copy(hearts = newHearts, lastHeartTimestamp = newTimestamp)
        return true
    }

    fun useHint(): Boolean {
        val current = _settingsFlow.value
        if (current.hintsCount <= 0) return false
        val newCount = current.hintsCount - 1
        prefs.edit().putInt("hints_count", newCount).apply()
        _settingsFlow.value = current.copy(hintsCount = newCount)
        return true
    }

    fun addHints(amount: Int = 1) {
        val current = _settingsFlow.value
        val newCount = current.hintsCount + amount
        prefs.edit().putInt("hints_count", newCount).apply()
        _settingsFlow.value = current.copy(hintsCount = newCount)
    }

    fun setSoundEnabled(enabled: Boolean) {
        prefs.edit().putBoolean("sound_enabled", enabled).apply()
        _settingsFlow.value = _settingsFlow.value.copy(soundEnabled = enabled)
    }

    fun setMusicEnabled(enabled: Boolean) {
        prefs.edit().putBoolean("music_enabled", enabled).apply()
        _settingsFlow.value = _settingsFlow.value.copy(musicEnabled = enabled)
    }

    fun setHapticsEnabled(enabled: Boolean) {
        prefs.edit().putBoolean("haptics_enabled", enabled).apply()
        _settingsFlow.value = _settingsFlow.value.copy(hapticsEnabled = enabled)
    }

    fun setCurrentLevel(levelId: Int) {
        prefs.edit().putInt("current_level", levelId).apply()
        _settingsFlow.value = _settingsFlow.value.copy(currentLevel = levelId)
    }

    suspend fun saveLevelCompletion(levelId: Int, stars: Int, moves: Int) {
        val existing = progressDao.getProgressForLevel(levelId)
        val bestMoves = if (existing == null || existing.bestMoves == 0) moves else minOf(existing.bestMoves, moves)
        val bestStars = maxOf(existing?.stars ?: 0, stars)
        val entity = LevelProgressEntity(
            levelId = levelId,
            completed = true,
            stars = bestStars,
            bestMoves = bestMoves,
            timestamp = System.currentTimeMillis()
        )
        progressDao.saveProgress(entity)

        // Advance current level pointer if next level is unlocked
        if (levelId >= _settingsFlow.value.currentLevel) {
            setCurrentLevel(levelId + 1)
        }
    }

    suspend fun resetAllProgress() {
        progressDao.resetAllProgress()
        prefs.edit()
            .putInt("current_level", 1)
            .putInt("hints_count", 3)
            .putInt("hearts", 3)
            .putLong("last_heart_ts", 0L)
            .apply()
        _settingsFlow.value = loadSettings()
    }
}
