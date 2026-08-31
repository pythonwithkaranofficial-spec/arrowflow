package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.BorderStroke
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.ui.platform.LocalContext
import android.app.Activity
import com.example.ads.AdMobManager
import com.example.util.MotivationalEngine
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

data class ConfettiParticle(
    val x: Float,
    val initialY: Float,
    val speed: Float,
    val size: Float,
    val color: Color,
    val rotationSpeed: Float
)

@Composable
fun CelebrationOverlay(
    levelId: Int,
    starsEarned: Int,
    movesTaken: Int,
    parMoves: Int,
    onNextLevel: () -> Unit,
    onReplay: () -> Unit,
    onHome: () -> Unit,
    onBonusHints: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val activity = context as? Activity
    var bonusClaimed by remember { mutableStateOf(false) }
    // Rotating sunburst rays
    val infiniteTransition = rememberInfiniteTransition(label = "sunburst")
    val sunburstAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(24000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "sunburstAngle"
    )

    // Falling confetti progress
    val confettiProgress by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(3500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "confetti"
    )

    // Star pop animations
    var star1Visible by remember { mutableStateOf(false) }
    var star2Visible by remember { mutableStateOf(false) }
    var star3Visible by remember { mutableStateOf(false) }

    val star1Scale by animateFloatAsState(
        targetValue = if (star1Visible) 1f else 0f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow),
        label = "s1"
    )
    val star2Scale by animateFloatAsState(
        targetValue = if (star2Visible) 1f else 0f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow),
        label = "s2"
    )
    val star3Scale by animateFloatAsState(
        targetValue = if (star3Visible) 1f else 0f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow),
        label = "s3"
    )

    LaunchedEffect(Unit) {
        delay(200)
        if (starsEarned >= 1) star1Visible = true
        delay(250)
        if (starsEarned >= 2) star2Visible = true
        delay(250)
        if (starsEarned >= 3) star3Visible = true
    }

    val confettiList = remember {
        val colors = listOf(
            Color(0xFF38BDF8), Color(0xFFFBBF24), Color(0xFFEC4899),
            Color(0xFF34D399), Color(0xFF818CF8), Color(0xFFF87171)
        )
        val rand = java.util.Random(42)
        List(45) {
            ConfettiParticle(
                x = rand.nextFloat(),
                initialY = rand.nextFloat() * -0.5f,
                speed = 0.5f + rand.nextFloat() * 0.7f,
                size = 6f + rand.nextFloat() * 8f,
                color = colors[rand.nextInt(colors.size)],
                rotationSpeed = 180f + rand.nextFloat() * 360f
            )
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF0284C7),
                        Color(0xFF0369A1),
                        Color(0xFF0F172A)
                    )
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        // Sunburst rays canvas
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = size.width / 2f
            val cy = size.height * 0.4f
            val rayRadius = size.width * 1.5f

            rotate(sunburstAngle, pivot = Offset(cx, cy)) {
                val numRays = 18
                val angleStep = 360f / numRays
                for (i in 0 until numRays step 2) {
                    val startAngleRad = (i * angleStep) * PI / 180.0
                    val endAngleRad = ((i + 1) * angleStep) * PI / 180.0

                    val path = Path().apply {
                        moveTo(cx, cy)
                        lineTo(
                            (cx + rayRadius * cos(startAngleRad)).toFloat(),
                            (cy + rayRadius * sin(startAngleRad)).toFloat()
                        )
                        lineTo(
                            (cx + rayRadius * cos(endAngleRad)).toFloat(),
                            (cy + rayRadius * sin(endAngleRad)).toFloat()
                        )
                        close()
                    }
                    drawPath(path = path, color = Color(0x1AFFFFFF))
                }
            }

            // Draw falling confetti
            for (p in confettiList) {
                val currentY = ((p.initialY + confettiProgress * p.speed) % 1.2f) * size.height
                val currentX = p.x * size.width
                rotate(confettiProgress * p.rotationSpeed, pivot = Offset(currentX, currentY)) {
                    drawRect(
                        color = p.color,
                        topLeft = Offset(currentX - p.size / 2, currentY - p.size / 2),
                        size = androidx.compose.ui.geometry.Size(p.size, p.size * 1.5f)
                    )
                }
            }
        }

        val motivation = remember(levelId, starsEarned, movesTaken, parMoves) {
            MotivationalEngine.getMotivation(
                levelId = levelId,
                starsEarned = starsEarned,
                movesTaken = movesTaken,
                parMoves = parMoves
            )
        }

        // Foreground celebration card
        Column(
            modifier = Modifier
                .padding(24.dp)
                .fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Radiant 3-Word Motivating Power Motto
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = Color(0x33FFFFFF),
                border = BorderStroke(1.dp, Color(0x66FDE047)),
                modifier = Modifier.padding(bottom = 8.dp)
            ) {
                Text(
                    text = motivation.threeWordMotto,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 1.5.sp,
                    color = Color(0xFFFDE047),
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                    textAlign = TextAlign.Center
                )
            }

            Text(
                text = "Level $levelId Completed!",
                fontSize = 28.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Color.White,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = motivation.inspirationalSubtext,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                color = Color(0xFFBAE6FD),
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 12.dp)
            )

            Spacer(modifier = Modifier.height(18.dp))

            // Stars Row
            Row(
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.Star,
                    contentDescription = "Star 1",
                    tint = if (starsEarned >= 1) Color(0xFFFBBF24) else Color(0x66FFFFFF),
                    modifier = Modifier
                        .size(56.dp)
                        .scale(if (starsEarned >= 1) star1Scale else 0.8f)
                )
                Icon(
                    imageVector = Icons.Default.Star,
                    contentDescription = "Star 2",
                    tint = if (starsEarned >= 2) Color(0xFFFBBF24) else Color(0x66FFFFFF),
                    modifier = Modifier
                        .size(72.dp)
                        .scale(if (starsEarned >= 2) star2Scale else 0.8f)
                )
                Icon(
                    imageVector = Icons.Default.Star,
                    contentDescription = "Star 3",
                    tint = if (starsEarned >= 3) Color(0xFFFBBF24) else Color(0x66FFFFFF),
                    modifier = Modifier
                        .size(56.dp)
                        .scale(if (starsEarned >= 3) star3Scale else 0.8f)
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Stats Card
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0x33FFFFFF)),
                modifier = Modifier.fillMaxWidth(0.85f)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 16.dp, horizontal = 24.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("LEVEL", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0xFF93C5FD))
                        Text("$levelId", fontSize = 24.sp, fontWeight = FontWeight.Black, color = Color.White)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("MOVES", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0xFF93C5FD))
                        Text("$movesTaken", fontSize = 24.sp, fontWeight = FontWeight.Black, color = Color.White)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("PAR", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0xFF93C5FD))
                        Text("$parMoves", fontSize = 24.sp, fontWeight = FontWeight.Black, color = Color.White)
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Bonus Rewarded Ad option
            if (onBonusHints != null && !bonusClaimed) {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = Color(0x33FFFFFF),
                    border = BorderStroke(1.dp, Color(0x66FFFFFF)),
                    modifier = Modifier
                        .fillMaxWidth(0.85f)
                        .clickable {
                            if (activity != null) {
                                AdMobManager.showRewardedAd(
                                    activity = activity,
                                    onUserEarnedReward = {
                                        bonusClaimed = true
                                        onBonusHints()
                                    }
                                )
                            } else {
                                bonusClaimed = true
                                onBonusHints()
                            }
                        }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 10.dp, horizontal = 16.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Videocam,
                            contentDescription = null,
                            tint = Color(0xFFFBBF24),
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Bonus: Watch Ad for +2 Free Hints",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
            } else {
                Spacer(modifier = Modifier.height(8.dp))
            }

            // Next Level Button (Primary)
            Button(
                onClick = {
                    if (activity != null) {
                        AdMobManager.onLevelCompleted(activity) { onNextLevel() }
                    } else {
                        onNextLevel()
                    }
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color.White,
                    contentColor = Color(0xFF0284C7)
                ),
                shape = RoundedCornerShape(32.dp),
                modifier = Modifier
                    .fillMaxWidth(0.85f)
                    .height(60.dp)
                    .testTag("next_level_button"),
                elevation = ButtonDefaults.buttonElevation(defaultElevation = 8.dp)
            ) {
                Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(28.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (levelId < 250) "NEXT LEVEL" else "PLAY AGAIN",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 1.sp
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Replay & Home Row
            Row(
                modifier = Modifier.fillMaxWidth(0.85f),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        if (activity != null) {
                            AdMobManager.onLevelCompleted(activity) { onReplay() }
                        } else {
                            onReplay()
                        }
                    },
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                    border = BorderStroke(
                        width = 1.dp,
                        brush = Brush.linearGradient(listOf(Color(0x88FFFFFF), Color(0x44FFFFFF)))
                    ),
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("replay_button")
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = "Replay")
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Replay", fontWeight = FontWeight.Bold)
                }

                OutlinedButton(
                    onClick = {
                        if (activity != null) {
                            AdMobManager.onLevelCompleted(activity) { onHome() }
                        } else {
                            onHome()
                        }
                    },
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                    border = BorderStroke(
                        width = 1.dp,
                        brush = Brush.linearGradient(listOf(Color(0x88FFFFFF), Color(0x44FFFFFF)))
                    ),
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("main_menu_button")
                ) {
                    Icon(Icons.Default.Home, contentDescription = "Home")
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Main", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
