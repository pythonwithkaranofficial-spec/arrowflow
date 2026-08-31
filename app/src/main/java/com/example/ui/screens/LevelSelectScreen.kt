package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ads.AdMobBanner
import com.example.ads.AdMobNativeAdCard
import com.example.game.LevelRepository
import com.example.ui.components.NoHeartsDialog
import com.example.ui.viewmodel.AppScreen
import com.example.ui.viewmodel.GameUiState
import com.example.ui.viewmodel.GameViewModel

@Composable
fun LevelSelectScreen(
    state: GameUiState,
    viewModel: GameViewModel,
    modifier: Modifier = Modifier
) {
    var selectedTierIndex by remember { mutableIntStateOf(0) }
    val tiers = listOf(
        "1 - 50" to (1..50),
        "51 - 100" to (51..100),
        "101 - 150" to (101..150),
        "151 - 200" to (151..200),
        "201 - 250" to (201..250)
    )

    val currentRange = tiers[selectedTierIndex].second.toList()

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFFF8FAFC)),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
                .padding(top = 12.dp)
        ) {
            // Header Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = { viewModel.navigateTo(AppScreen.HOME) },
                    modifier = Modifier.size(44.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = Color(0xFF0284C7),
                        modifier = Modifier.size(28.dp)
                    )
                }

                Text(
                    text = "Select Level",
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF0F172A)
                )

                // Total stars pill
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color.White,
                    shadowElevation = 2.dp
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Star,
                            contentDescription = null,
                            tint = Color(0xFFFBBF24),
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "${state.totalStars}/750",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF0F172A)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Tier Tabs (1-50, 51-100, etc.)
            ScrollableTabRow(
                selectedTabIndex = selectedTierIndex,
                containerColor = Color.Transparent,
                contentColor = Color(0xFF0284C7),
                edgePadding = 16.dp,
                indicator = { tabPositions ->
                    TabRowDefaults.SecondaryIndicator(
                        modifier = Modifier.tabIndicatorOffset(tabPositions[selectedTierIndex]),
                        color = Color(0xFF0284C7),
                        height = 3.dp
                    )
                },
                divider = {}
            ) {
                tiers.forEachIndexed { index, pair ->
                    Tab(
                        selected = selectedTierIndex == index,
                        onClick = { selectedTierIndex = index },
                        text = {
                            Text(
                                text = pair.first,
                                fontSize = 15.sp,
                                fontWeight = if (selectedTierIndex == index) FontWeight.Bold else FontWeight.Normal
                            )
                        }
                    )
                }
            }

            // Google AdMob Native Ad Card
            AdMobNativeAdCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
            )

            // 250 Levels Grid (Responsive Adaptive sizing)
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 64.dp),
                contentPadding = PaddingValues(16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                items(currentRange) { levelId ->
                    val progress = state.progressMap[levelId]
                    val isCompleted = progress?.completed == true
                    val isUnlocked = levelId <= state.userSettings.currentLevel || isCompleted
                    val isCurrent = levelId == state.userSettings.currentLevel
                    val stars = progress?.stars ?: 0

                    LevelGridCard(
                        levelId = levelId,
                        isUnlocked = isUnlocked,
                        isCompleted = isCompleted,
                        isCurrent = isCurrent,
                        stars = stars,
                        onClick = {
                            if (isUnlocked) {
                                viewModel.startLevel(levelId)
                            }
                        }
                    )
                }
            }

            // Google AdMob Standard Banner at bottom
            AdMobBanner(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 6.dp)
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
    }
}

@Composable
private fun LevelGridCard(
    levelId: Int,
    isUnlocked: Boolean,
    isCompleted: Boolean,
    isCurrent: Boolean,
    stars: Int,
    onClick: () -> Unit
) {
    val containerColor = when {
        isCurrent -> Color(0xFF0284C7)
        isCompleted -> Color.White
        isUnlocked -> Color.White
        else -> Color(0xFFF1F5F9)
    }

    val contentColor = when {
        isCurrent -> Color.White
        isUnlocked -> Color(0xFF0F172A)
        else -> Color(0xFF94A3B8)
    }

    val isDeadHard = levelId in LevelRepository.DEAD_HARD_LEVELS
    val isExtreme = levelId in LevelRepository.EXTREME_HARD_LEVELS
    val isHard = levelId in LevelRepository.HARD_LEVELS

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        elevation = CardDefaults.cardElevation(
            defaultElevation = if (isUnlocked) 4.dp else 0.dp
        ),
        border = when {
            isDeadHard && isUnlocked -> androidx.compose.foundation.BorderStroke(1.5.dp, Color(0xFFEF4444))
            isExtreme && isUnlocked -> androidx.compose.foundation.BorderStroke(1.5.dp, Color(0xFFF97316))
            isHard && isUnlocked -> androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFF59E0B))
            else -> null
        },
        modifier = Modifier
            .fillMaxWidth()
            .height(72.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(enabled = isUnlocked, onClick = onClick)
            .testTag("level_item_$levelId")
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            if (!isUnlocked) {
                Icon(
                    imageVector = Icons.Default.Lock,
                    contentDescription = "Locked",
                    tint = Color(0xFFCBD5E1),
                    modifier = Modifier.size(20.dp)
                )
            } else {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = "$levelId",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = contentColor
                    )
                    if (isDeadHard || isExtreme || isHard) {
                        Spacer(modifier = Modifier.width(3.dp))
                        val dotColor = when {
                            isDeadHard -> Color(0xFFEF4444)
                            isExtreme -> Color(0xFFF97316)
                            else -> Color(0xFFF59E0B)
                        }
                        Surface(
                            shape = CircleShape,
                            color = dotColor,
                            modifier = Modifier.size(5.dp)
                        ) {}
                    }
                }

                Spacer(modifier = Modifier.height(2.dp))

                // Mini Stars row
                Row(
                    horizontalArrangement = Arrangement.spacedBy(1.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    for (s in 1..3) {
                        Icon(
                            imageVector = Icons.Default.Star,
                            contentDescription = null,
                            tint = if (s <= stars) Color(0xFFFBBF24) else if (isCurrent) Color(0x66FFFFFF) else Color(0xFFE2E8F0),
                            modifier = Modifier.size(10.dp)
                        )
                    }
                }
            }
        }
    }
}
