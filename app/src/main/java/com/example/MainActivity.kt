package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.ads.AdMobManager
import com.example.audio.SoundEngine
import com.example.data.AppDatabase
import com.example.data.GameRepository
import com.example.game.LevelRepository
import com.example.ui.components.ChallengeWarningDialog
import com.example.ui.screens.GameplayScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LevelSelectScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.theme.ArrowFlowTheme
import com.example.ui.viewmodel.AppScreen
import com.example.ui.viewmodel.GameViewModel
import com.example.util.HapticHelper

class MainActivity : ComponentActivity() {

    private val soundEngine by lazy { SoundEngine() }
    private val hapticHelper by lazy { HapticHelper(this) }
    private val repository by lazy {
        val db = AppDatabase.getInstance(this)
        GameRepository(this, db.progressDao())
    }

    private val viewModel: GameViewModel by viewModels {
        object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return GameViewModel(repository, soundEngine, hapticHelper) as T
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Initialize Google AdMob SDK
        AdMobManager.initialize(this)

        setContent {
            ArrowFlowTheme {
                val uiState by viewModel.uiState.collectAsState()

                Scaffold(
                    modifier = Modifier.fillMaxSize()
                ) { innerPadding ->
                    MainAppContent(
                        uiState = uiState,
                        viewModel = viewModel,
                        onSplashComplete = {
                            viewModel.navigateTo(AppScreen.HOME)
                            AdMobManager.showAppOpenAdIfAvailable(this@MainActivity)
                        },
                        modifier = Modifier.padding(innerPadding)
                    )
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        if (viewModel.uiState.value.userSettings.musicEnabled) {
            soundEngine.startAmbientMusic()
        }
    }

    override fun onPause() {
        super.onPause()
        soundEngine.stopAmbientMusic()
    }
}

@Composable
fun MainAppContent(
    uiState: com.example.ui.viewmodel.GameUiState,
    viewModel: GameViewModel,
    onSplashComplete: () -> Unit = { viewModel.navigateTo(AppScreen.HOME) },
    modifier: Modifier = Modifier
) {
    when (uiState.currentScreen) {
        AppScreen.SPLASH -> SplashScreen(
            onSplashFinished = onSplashComplete,
            modifier = modifier
        )
        AppScreen.HOME -> HomeScreen(state = uiState, viewModel = viewModel, modifier = modifier)
        AppScreen.LEVEL_SELECT -> LevelSelectScreen(state = uiState, viewModel = viewModel, modifier = modifier)
        AppScreen.GAMEPLAY -> GameplayScreen(state = uiState, viewModel = viewModel, modifier = modifier)
    }

    if (uiState.isChallengeWarningDialogVisible) {
        val targetId = uiState.pendingChallengeLevelId ?: uiState.currentLevel.id
        val targetLevel = LevelRepository.getLevel(targetId)

        ChallengeWarningDialog(
            levelId = targetId,
            difficulty = targetLevel.difficulty,
            boardShape = targetLevel.boardShape,
            parMoves = targetLevel.parMoves,
            onAccept = { viewModel.confirmStartPendingChallenge() },
            onDismiss = { viewModel.dismissDialogs() }
        )
    }
}
