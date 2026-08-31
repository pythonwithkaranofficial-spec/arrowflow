package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.SoundEngine
import com.example.data.GameRepository
import com.example.data.LevelProgressEntity
import com.example.data.UserSettings
import com.example.game.ArrowPiece
import com.example.game.GridPoint
import com.example.game.LevelData
import com.example.game.LevelRepository
import com.example.game.PuzzleEngine
import com.example.util.HapticHelper
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class AppScreen {
    SPLASH,
    HOME,
    LEVEL_SELECT,
    GAMEPLAY
}

data class AnimatingArrow(
    val arrow: ArrowPiece,
    val progress: Float, // 0f to 1f
    val trajectory: List<GridPoint>
)

data class GameUiState(
    val currentScreen: AppScreen = AppScreen.SPLASH,
    val currentLevel: LevelData = LevelRepository.getLevel(1),
    val activeArrows: List<ArrowPiece> = emptyList(),
    val animatingArrow: AnimatingArrow? = null,
    val shakingArrowId: Int? = null,
    val hintArrowId: Int? = null,
    val movesCount: Int = 0,
    val isCompleted: Boolean = false,
    val isPaused: Boolean = false,
    val isNoHeartsDialogVisible: Boolean = false,
    val isHintDialogVisible: Boolean = false,
    val isSettingsDialogVisible: Boolean = false,
    val isChallengeWarningDialogVisible: Boolean = false,
    val pendingChallengeLevelId: Int? = null,
    val starsEarned: Int = 0,
    val progressMap: Map<Int, LevelProgressEntity> = emptyMap(),
    val totalCompletedLevels: Int = 0,
    val totalStars: Int = 0,
    val userSettings: UserSettings = UserSettings(),
    val timeToNextHeartFormatted: String = ""
)

class GameViewModel(
    private val repository: GameRepository,
    val soundEngine: SoundEngine,
    val hapticHelper: HapticHelper
) : ViewModel() {

    private val _uiState = MutableStateFlow(GameUiState())
    val uiState: StateFlow<GameUiState> = _uiState.asStateFlow()

    private var animationJob: Job? = null
    private var shakeJob: Job? = null
    private var heartTimerJob: Job? = null

    init {
        // Collect user settings
        viewModelScope.launch {
            repository.settingsFlow.collect { settings ->
                soundEngine.soundEnabled = settings.soundEnabled
                soundEngine.musicEnabled = settings.musicEnabled
                hapticHelper.hapticsEnabled = settings.hapticsEnabled
                _uiState.value = _uiState.value.copy(userSettings = settings)
            }
        }

        // Collect level progress
        viewModelScope.launch {
            repository.allProgress.collect { list ->
                val map = list.associateBy { it.levelId }
                _uiState.value = _uiState.value.copy(progressMap = map)
            }
        }

        // Collect stats
        viewModelScope.launch {
            repository.completedCount.collect { count ->
                _uiState.value = _uiState.value.copy(totalCompletedLevels = count)
            }
        }
        viewModelScope.launch {
            repository.totalStars.collect { stars ->
                _uiState.value = _uiState.value.copy(totalStars = stars)
            }
        }

        // Heart regeneration timer tick
        startHeartTimerLoop()

        // Start ambient music if enabled
        soundEngine.startAmbientMusic()
    }

    private fun startHeartTimerLoop() {
        heartTimerJob?.cancel()
        heartTimerJob = viewModelScope.launch {
            while (true) {
                repository.checkHeartRegeneration()
                val settings = repository.settingsFlow.value
                val formattedTime = if (settings.hearts < 3 && settings.lastHeartTimestamp > 0L) {
                    val now = System.currentTimeMillis()
                    val regenIntervalMs = 20 * 60 * 1000L
                    val remainingMs = (settings.lastHeartTimestamp + regenIntervalMs) - now
                    if (remainingMs > 0) {
                        val mins = remainingMs / 60000
                        val secs = (remainingMs % 60000) / 1000
                        String.format(java.util.Locale.US, "%02d:%02d", mins, secs)
                    } else "00:00"
                } else ""

                _uiState.value = _uiState.value.copy(timeToNextHeartFormatted = formattedTime)
                delay(1000)
            }
        }
    }

    fun navigateTo(screen: AppScreen) {
        soundEngine.playUiTap()
        hapticHelper.click()
        _uiState.value = _uiState.value.copy(
            currentScreen = screen,
            isPaused = false,
            isNoHeartsDialogVisible = false,
            isHintDialogVisible = false,
            isSettingsDialogVisible = false,
            isChallengeWarningDialogVisible = false,
            pendingChallengeLevelId = null
        )
    }

    fun startLevel(levelId: Int, skipWarning: Boolean = false) {
        if (_uiState.value.userSettings.hearts <= 0) {
            _uiState.value = _uiState.value.copy(isNoHeartsDialogVisible = true)
            return
        }

        val isDeadHard = levelId in LevelRepository.DEAD_HARD_LEVELS
        val isExtreme = levelId in LevelRepository.EXTREME_HARD_LEVELS
        val isHard = levelId in LevelRepository.HARD_LEVELS

        if (!skipWarning && (isDeadHard || isExtreme || isHard)) {
            soundEngine.playChallengeAlert()
            hapticHelper.challengeAlert()
            _uiState.value = _uiState.value.copy(
                pendingChallengeLevelId = levelId,
                isChallengeWarningDialogVisible = true
            )
            return
        }

        val level = LevelRepository.getLevel(levelId)
        soundEngine.playUiTap()
        hapticHelper.click()

        _uiState.value = _uiState.value.copy(
            currentScreen = AppScreen.GAMEPLAY,
            currentLevel = level,
            activeArrows = level.arrows,
            animatingArrow = null,
            shakingArrowId = null,
            hintArrowId = null,
            movesCount = 0,
            isCompleted = false,
            isPaused = false,
            isNoHeartsDialogVisible = false,
            isHintDialogVisible = false,
            isChallengeWarningDialogVisible = false,
            pendingChallengeLevelId = null,
            starsEarned = 0
        )
    }

    fun confirmStartPendingChallenge() {
        val targetId = _uiState.value.pendingChallengeLevelId ?: _uiState.value.currentLevel.id
        _uiState.value = _uiState.value.copy(
            isChallengeWarningDialogVisible = false,
            pendingChallengeLevelId = null
        )
        startLevel(targetId, skipWarning = true)
    }

    fun restartCurrentLevel() {
        startLevel(_uiState.value.currentLevel.id, skipWarning = true)
    }

    fun nextLevel() {
        val nextId = (_uiState.value.currentLevel.id + 1).coerceAtMost(250)
        startLevel(nextId, skipWarning = false)
    }

    fun onArrowTapped(arrowId: Int) {
        val state = _uiState.value
        if (state.isCompleted || state.animatingArrow != null) return

        if (state.userSettings.hearts <= 0) {
            _uiState.value = _uiState.value.copy(isNoHeartsDialogVisible = true)
            return
        }

        val arrow = state.activeArrows.find { it.id == arrowId } ?: return

        // Clear existing hint highlights when player makes a move
        _uiState.value = _uiState.value.copy(hintArrowId = null)

        val canExit = PuzzleEngine.canArrowExit(
            arrow = arrow,
            activeArrows = state.activeArrows,
            rows = state.currentLevel.rows,
            cols = state.currentLevel.cols
        )

        if (canExit) {
            // Valid Move: Animate arrow flying out off-screen!
            soundEngine.playArrowExit()
            hapticHelper.lightTick()

            val trajectory = PuzzleEngine.getExitTrajectory(
                arrow = arrow,
                rows = state.currentLevel.rows,
                cols = state.currentLevel.cols
            )

            val newMoves = state.movesCount + 1

            // Launch 60fps smooth flight animation
            animationJob?.cancel()
            animationJob = viewModelScope.launch {
                val frames = 15
                val durationMs = 280L
                val frameDelay = durationMs / frames

                for (frame in 1..frames) {
                    val progress = frame.toFloat() / frames
                    _uiState.value = _uiState.value.copy(
                        animatingArrow = AnimatingArrow(arrow, progress, trajectory)
                    )
                    delay(frameDelay)
                }

                // Remove arrow from active board
                val remaining = _uiState.value.activeArrows.filter { it.id != arrow.id }
                val completed = remaining.isEmpty()

                _uiState.value = _uiState.value.copy(
                    activeArrows = remaining,
                    animatingArrow = null,
                    movesCount = newMoves,
                    isCompleted = completed
                )

                if (completed) {
                    handleLevelCompletion(newMoves)
                }
            }
        } else {
            // Wrong Arrow Tap (Blocked Move): Consume 1 heart, play sound & haptic feedback
            repository.consumeHeart()
            soundEngine.playArrowBlocked()
            soundEngine.playHeartLost()
            hapticHelper.warningShake()

            val remainingHearts = repository.settingsFlow.value.hearts
            val showNoHearts = remainingHearts <= 0

            shakeJob?.cancel()
            shakeJob = viewModelScope.launch {
                _uiState.value = _uiState.value.copy(
                    shakingArrowId = arrow.id,
                    isNoHeartsDialogVisible = showNoHearts
                )
                delay(300)
                if (_uiState.value.shakingArrowId == arrow.id) {
                    _uiState.value = _uiState.value.copy(shakingArrowId = null)
                }
            }
        }
    }

    private fun handleLevelCompletion(movesTaken: Int) {
        val level = _uiState.value.currentLevel
        val par = level.parMoves

        // Calculate stars: 3 stars if within par, 2 stars if within 1.5x par, 1 star otherwise
        val stars = when {
            movesTaken <= par -> 3
            movesTaken <= (par * 1.5).toInt() -> 2
            else -> 1
        }

        soundEngine.playLevelComplete()
        hapticHelper.successCelebration()

        _uiState.value = _uiState.value.copy(
            isCompleted = true,
            starsEarned = stars
        )

        viewModelScope.launch {
            repository.saveLevelCompletion(level.id, stars, movesTaken)
        }
    }

    fun requestHint() {
        val state = _uiState.value
        if (state.isCompleted || state.activeArrows.isEmpty()) return

        if (state.userSettings.hintsCount > 0) {
            if (repository.useHint()) {
                provideOptimalHint()
            }
        } else {
            // Show Hint modal (watch ad / free reward)
            soundEngine.playUiTap()
            _uiState.value = _uiState.value.copy(isHintDialogVisible = true)
        }
    }

    private fun provideOptimalHint() {
        val state = _uiState.value
        val hintArrow = PuzzleEngine.getOptimalHint(
            activeArrows = state.activeArrows,
            rows = state.currentLevel.rows,
            cols = state.currentLevel.cols
        )

        if (hintArrow != null) {
            soundEngine.playHint()
            hapticHelper.lightTick()
            _uiState.value = _uiState.value.copy(
                hintArrowId = hintArrow.id,
                isHintDialogVisible = false
            )
        }
    }

    fun claimFreeHintReward() {
        repository.addHints(1)
        soundEngine.playHeartRestored()
        hapticHelper.click()
        provideOptimalHint()
    }

    fun claimFreeHeartReward() {
        repository.addHeart()
        soundEngine.playHeartRestored()
        hapticHelper.click()
        _uiState.value = _uiState.value.copy(isNoHeartsDialogVisible = false)
    }

    fun refillFullHeartsReward() {
        repository.restoreFullHearts()
        soundEngine.playHeartRestored()
        hapticHelper.click()
        _uiState.value = _uiState.value.copy(isNoHeartsDialogVisible = false)
    }

    fun claimBonusHintsReward(count: Int = 2) {
        repository.addHints(count)
        soundEngine.playHeartRestored()
        hapticHelper.click()
    }


    fun togglePause() {
        soundEngine.playUiTap()
        _uiState.value = _uiState.value.copy(isPaused = !_uiState.value.isPaused)
    }

    fun toggleSettingsDialog(show: Boolean) {
        soundEngine.playUiTap()
        _uiState.value = _uiState.value.copy(isSettingsDialogVisible = show)
    }

    fun dismissDialogs() {
        _uiState.value = _uiState.value.copy(
            isPaused = false,
            isHintDialogVisible = false,
            isNoHeartsDialogVisible = false,
            isSettingsDialogVisible = false,
            isChallengeWarningDialogVisible = false,
            pendingChallengeLevelId = null
        )
    }

    fun setSoundEnabled(enabled: Boolean) = repository.setSoundEnabled(enabled)
    fun setMusicEnabled(enabled: Boolean) = repository.setMusicEnabled(enabled)
    fun setHapticsEnabled(enabled: Boolean) = repository.setHapticsEnabled(enabled)

    fun resetAllProgress() {
        viewModelScope.launch {
            repository.resetAllProgress()
            soundEngine.playUiTap()
            _uiState.value = _uiState.value.copy(
                currentScreen = AppScreen.HOME,
                isSettingsDialogVisible = false
            )
        }
    }

    override fun onCleared() {
        super.onCleared()
        soundEngine.stopAmbientMusic()
        animationJob?.cancel()
        shakeJob?.cancel()
        heartTimerJob?.cancel()
    }
}
