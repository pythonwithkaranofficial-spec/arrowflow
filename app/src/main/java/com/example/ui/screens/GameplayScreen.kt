package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Grid4x4
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.NearMe
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ads.AdMobBanner
import com.example.ui.components.CelebrationOverlay
import com.example.ui.components.HintDialog
import com.example.ui.components.NoHeartsDialog
import com.example.ui.components.PuzzleBoard
import com.example.ui.components.SettingsDialog
import com.example.ui.viewmodel.AppScreen
import com.example.ui.viewmodel.GameUiState
import com.example.ui.viewmodel.GameViewModel

@Composable
fun GameplayScreen(
    state: GameUiState,
    viewModel: GameViewModel,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.White),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 560.dp)
                .padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // 1. TOP BAR
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Game Title Banner (Matching screenshots!)
                Text(
                    text = state.currentLevel.title,
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Black,
                    color = Color(0xFF1E293B),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 8.dp, bottom = 12.dp)
                )

                // Navigation & Level row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = { viewModel.navigateTo(AppScreen.LEVEL_SELECT) },
                        modifier = Modifier
                            .size(44.dp)
                            .testTag("back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = Color(0xFF0284C7),
                            modifier = Modifier.size(28.dp)
                        )
                    }

                    Text(
                        text = "Level ${state.currentLevel.id}",
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF0F172A)
                    )

                    IconButton(
                        onClick = { viewModel.toggleSettingsDialog(true) },
                        modifier = Modifier
                            .size(44.dp)
                            .testTag("settings_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = "Settings",
                            tint = Color(0xFF0284C7),
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Stats & Lives Row (Matching screenshots: [Moves / Score] [Hearts] [Difficulty])
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Moves Pill
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFFF1F5F9),
                        modifier = Modifier.height(34.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.NearMe,
                                contentDescription = null,
                                tint = Color(0xFF475569),
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "${state.movesCount}/${state.currentLevel.parMoves}",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF334155)
                            )
                        }
                    }

                    // 3 Hearts Row
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        for (i in 1..3) {
                            Icon(
                                imageVector = Icons.Default.Favorite,
                                contentDescription = "Heart $i",
                                tint = if (i <= state.userSettings.hearts) Color(0xFFEF4444) else Color(0xFFCBD5E1),
                                modifier = Modifier.size(26.dp)
                            )
                        }
                    }

                    // Board Shape & Difficulty Badge Row
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color(0xFFF1F5F9),
                            modifier = Modifier.height(34.dp)
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = state.currentLevel.boardShape.displayName,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color(0xFF475569)
                                )
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color(0xFFF1F5F9),
                            modifier = Modifier.height(34.dp)
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = state.currentLevel.difficulty.label,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(state.currentLevel.difficulty.badgeColor)
                                )
                            }
                        }
                    }
                }
            }

            // 2. CENTRAL PUZZLE BOARD
            PuzzleBoard(
                level = state.currentLevel,
                activeArrows = state.activeArrows,
                animatingArrow = state.animatingArrow,
                shakingArrowId = state.shakingArrowId,
                hintArrowId = state.hintArrowId,
                onArrowTapped = { arrowId -> viewModel.onArrowTapped(arrowId) },
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            )

            // 3. BOTTOM ACTION BAR (Matching screenshots: Circular Hint button with count badge & Restart button)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 20.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Hint Button with Pill Badge
                Box(
                    modifier = Modifier.padding(horizontal = 14.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = Color.White,
                        shadowElevation = 8.dp,
                        modifier = Modifier
                            .size(68.dp)
                            .clickable { viewModel.requestHint() }
                            .testTag("hint_button")
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.fillMaxSize()
                        ) {
                            Icon(
                                imageVector = Icons.Default.Lightbulb,
                                contentDescription = "Hint",
                                tint = Color(0xFF0284C7),
                                modifier = Modifier.size(32.dp)
                            )
                        }
                    }

                    // Hint count badge (top right of button)
                    Surface(
                        shape = CircleShape,
                        color = Color(0xFF0284C7),
                        modifier = Modifier
                            .size(24.dp)
                            .align(Alignment.TopEnd)
                            .offset(x = 2.dp, y = (-2).dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = "${state.userSettings.hintsCount}",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                    }
                }

                // Grid / Restart Button
                Surface(
                    shape = CircleShape,
                    color = Color.White,
                    shadowElevation = 8.dp,
                    modifier = Modifier
                        .padding(horizontal = 14.dp)
                        .size(68.dp)
                        .clickable { viewModel.restartCurrentLevel() }
                        .testTag("restart_board_button")
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        Icon(
                            imageVector = Icons.Default.Grid4x4,
                            contentDescription = "Restart",
                            tint = Color(0xFF0284C7),
                            modifier = Modifier.size(32.dp)
                        )
                    }
                }
            }

            // Google AdMob Standard Banner at bottom
            AdMobBanner(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 6.dp)
            )
        }

        // LEVEL COMPLETED FULLSCREEN OVERLAY
        AnimatedVisibility(
            visible = state.isCompleted,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            CelebrationOverlay(
                levelId = state.currentLevel.id,
                starsEarned = state.starsEarned,
                movesTaken = state.movesCount,
                parMoves = state.currentLevel.parMoves,
                onNextLevel = { viewModel.nextLevel() },
                onReplay = { viewModel.restartCurrentLevel() },
                onHome = { viewModel.navigateTo(AppScreen.HOME) },
                onBonusHints = { viewModel.claimBonusHintsReward(2) }
            )
        }

        // HINT DIALOG
        if (state.isHintDialogVisible) {
            HintDialog(
                hintsRemaining = state.userSettings.hintsCount,
                onUseHint = { viewModel.requestHint() },
                onClaimFreeHint = { viewModel.claimFreeHintReward() },
                onDismiss = { viewModel.dismissDialogs() }
            )
        }

        // NO HEARTS DIALOG
        if (state.isNoHeartsDialogVisible) {
            NoHeartsDialog(
                timeRemaining = state.timeToNextHeartFormatted,
                onRecoverHeart = { viewModel.claimFreeHeartReward() },
                onDismiss = { viewModel.dismissDialogs() }
            )
        }

        // SETTINGS DIALOG
        if (state.isSettingsDialogVisible) {
            SettingsDialog(
                settings = state.userSettings,
                onSoundToggle = { viewModel.setSoundEnabled(it) },
                onMusicToggle = { viewModel.setMusicEnabled(it) },
                onHapticsToggle = { viewModel.setHapticsEnabled(it) },
                onResetProgress = { viewModel.resetAllProgress() },
                onDismiss = { viewModel.dismissDialogs() }
            )
        }
    }
}
