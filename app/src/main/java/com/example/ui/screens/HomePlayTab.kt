package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.SlowMotionVideo
import androidx.compose.material.icons.rounded.Tune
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.game.GamePhase
import com.example.game.GameSnapshot
import com.example.game.PowerUpType
import com.example.ui.components.AccentPillButton
import com.example.ui.components.MetricPillCard
import com.example.ui.components.RoundedWhiteCard
import com.example.ui.components.SoftPillButton
import com.example.ui.theme.PrismTheme

@Composable
fun HomePlayTab(
    gameState: GameSnapshot,
    bestScore: Int,
    highestStage: Int,
    onPlayNew: () -> Unit,
    onContinueRun: () -> Unit,
    onStartBossRush: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = PrismTheme.colors
    val hasActiveRun = gameState.phase == GamePhase.PAUSED && gameState.lives > 0

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 108.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // Top Header Bar
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(colors.accent)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "ARCADE EDITION",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.accent
                        )
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.displayMedium,
                        color = colors.inkPrimary
                    )
                }

                Surface(
                    shape = CircleShape,
                    color = colors.surfaceCard,
                    border = BorderStroke(1.dp, colors.border),
                    shadowElevation = 4.dp
                ) {
                    IconButton(
                        onClick = onOpenSettings,
                        modifier = Modifier.testTag("settings_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Tune,
                            contentDescription = stringResource(R.string.desc_settings),
                            tint = colors.inkPrimary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }
        }

        // Hero Banner Card with generated 3D glass prism art
        item {
            val shape = RoundedCornerShape(30.dp)
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(
                        elevation = 16.dp,
                        shape = shape,
                        ambientColor = colors.accent.copy(alpha = 0.14f),
                        spotColor = colors.inkPrimary.copy(alpha = 0.12f)
                    ),
                shape = shape,
                color = colors.surfaceCard,
                border = BorderStroke(1.dp, colors.border)
            ) {
                Column {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(16f / 9f)
                            .background(colors.surfaceElevated)
                    ) {
                        val previewPainter = if (LocalInspectionMode.current) {
                            painterResource(R.drawable.img_prism_hero_1798106175626)
                        } else {
                            null
                        }
                        AsyncImage(
                            model = R.drawable.img_prism_hero_1798106175626,
                            contentDescription = stringResource(R.string.desc_hero_banner),
                            placeholder = previewPainter,
                            error = previewPainter,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        // Subtle bottom fade into pure white card body
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(56.dp)
                                .align(Alignment.BottomCenter)
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(Color.Transparent, colors.surfaceCard)
                                    )
                                )
                        )
                        Surface(
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(14.dp),
                            shape = CircleShape,
                            color = colors.surfaceCard.copy(alpha = 0.92f),
                            border = BorderStroke(1.dp, colors.border)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(7.dp)
                                        .clip(CircleShape)
                                        .background(colors.magenta)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "60 FPS PHYSICS",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.inkPrimary
                                )
                            }
                        }
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 20.dp, end = 20.dp, bottom = 20.dp, top = 4.dp)
                    ) {
                        Text(
                            text = "Shatter the Spectrum",
                            style = MaterialTheme.typography.headlineMedium,
                            color = colors.inkPrimary
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Curve shots with spin, stack multi-ball lasers, and conquer prism bosses every fifth stage.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.inkSecondary
                        )
                        Spacer(modifier = Modifier.height(18.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            AccentPillButton(
                                text = stringResource(R.string.btn_play_now),
                                onClick = onPlayNew,
                                icon = Icons.Rounded.PlayArrow,
                                modifier = Modifier.weight(1f),
                                testTag = "play_now_button"
                            )
                            if (hasActiveRun) {
                                SoftPillButton(
                                    text = "Stage ${gameState.stage}",
                                    onClick = onContinueRun,
                                    borderColor = colors.accent.copy(alpha = 0.35f),
                                    contentColor = colors.accent,
                                    containerColor = colors.accentSoft,
                                    testTag = "continue_run_button"
                                )
                            }
                        }
                    }
                }
            }
        }

        // Key Stats Row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                MetricPillCard(
                    label = stringResource(R.string.label_best),
                    value = formatCompactScore(bestScore),
                    accentColor = colors.accent,
                    tintColor = colors.accentSoft,
                    modifier = Modifier.weight(1f)
                )
                MetricPillCard(
                    label = "TOP STAGE",
                    value = highestStage.coerceAtLeast(1).toString().padStart(2, '0'),
                    accentColor = colors.cyan,
                    tintColor = colors.cyanSoft,
                    modifier = Modifier.weight(1f)
                )
                MetricPillCard(
                    label = "BOSSES",
                    value = "Every 5",
                    accentColor = colors.magenta,
                    tintColor = colors.magentaSoft,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Boss Spotlight Card
        item {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onStartBossRush)
                    .testTag("boss_challenge_card"),
                shape = RoundedCornerShape(26.dp),
                color = colors.magentaSoft,
                border = BorderStroke(1.dp, colors.magenta.copy(alpha = 0.25f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Surface(
                            shape = CircleShape,
                            color = colors.magenta
                        ) {
                            Text(
                                text = "STAGE 05 BOSS",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Aegis Core Challenge",
                            style = MaterialTheme.typography.titleLarge,
                            color = colors.inkPrimary
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = "Jump straight into the Stage 5 sentinel fight.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.inkSecondary
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Surface(
                        modifier = Modifier.size(48.dp),
                        shape = CircleShape,
                        color = colors.surfaceCard,
                        shadowElevation = 4.dp
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Bolt,
                                contentDescription = "Start boss fight",
                                tint = colors.magenta,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                }
            }
        }

        // Power-Up Showcase Carousel
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = stringResource(R.string.label_powerups),
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.inkPrimary,
                    modifier = Modifier.padding(horizontal = 2.dp)
                )
                val items = listOf(
                    PowerUpCardData(PowerUpType.MULTI_BALL, "Splits into 3 balls", Icons.Rounded.AutoAwesome),
                    PowerUpCardData(PowerUpType.LASER, "Dual twin blasters", Icons.Rounded.Bolt),
                    PowerUpCardData(PowerUpType.WIDE_PADDLE, "Expands paddle +42%", Icons.Rounded.OpenInFull),
                    PowerUpCardData(PowerUpType.SHIELD, "Floor rescue barrier", Icons.Rounded.Security),
                    PowerUpCardData(PowerUpType.SLOW_MO, "Calms orb velocity", Icons.Rounded.SlowMotionVideo),
                    PowerUpCardData(PowerUpType.EXTRA_LIFE, "Grants +1 shield orb", Icons.Rounded.Favorite)
                )
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(items) { data ->
                        RoundedWhiteCard(
                            modifier = Modifier.width(148.dp),
                            cornerRadius = 22.dp,
                            shadowElevation = 4.dp,
                            contentPadding = 14.dp
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(data.type.color.copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = data.icon,
                                    contentDescription = data.type.label,
                                    tint = data.type.color,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = data.type.label,
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.inkPrimary
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = data.desc,
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.inkSecondary
                            )
                        }
                    }
                }
            }
        }
    }
}

private data class PowerUpCardData(
    val type: PowerUpType,
    val desc: String,
    val icon: ImageVector
)

private fun formatCompactScore(score: Int): String {
    return when {
        score >= 100000 -> "${score / 1000}K"
        score >= 10000 -> String.format("%.1fK", score / 1000f)
        else -> score.toString()
    }
}
