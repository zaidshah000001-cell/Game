package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.game.GamePhase
import com.example.game.GameSnapshot
import com.example.game.WORLD_H
import com.example.game.WORLD_W
import com.example.ui.components.AccentPillButton
import com.example.ui.components.RoundedWhiteCard
import com.example.ui.components.SoftPillButton
import com.example.ui.theme.PrismTheme
import kotlin.math.abs

@Composable
fun GameArenaScreen(
    state: GameSnapshot,
    defaultPlayerName: String,
    onTick: (Float) -> Unit,
    onMovePaddle: (Float) -> Unit,
    onLaunchBall: () -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onRestart: () -> Unit,
    onNextStage: () -> Unit,
    onSaveScore: (String) -> Unit,
    onExitToMenu: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = PrismTheme.colors
    var canvasSize by remember { mutableStateOf(IntSize.Zero) }
    var playerName by remember(state.phase, defaultPlayerName) { mutableStateOf(defaultPlayerName) }

    // Hardware back pauses active gameplay or exits cleanly from overlays
    BackHandler {
        when (state.phase) {
            GamePhase.PLAYING, GamePhase.AIMING -> onPause()
            else -> onExitToMenu()
        }
    }

    // Smooth frame loop driving physics engine
    LaunchedEffect(Unit) {
        var lastNanos = 0L
        while (true) {
            withFrameNanos { now ->
                if (lastNanos != 0L) {
                    val dt = ((now - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.033f)
                    onTick(dt)
                }
                lastNanos = now
            }
        }
    }

    val pulseTransition = rememberInfiniteTransition(label = "arenaPulse")
    val pulsePhase by pulseTransition.animateFloat(
        initialValue = 0f,
        targetValue = 6.28318f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "pulsePhase"
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.canvas)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 14.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Top HUD bar in crisp rounded white pills
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 600.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Score pill
            Surface(
                modifier = Modifier.weight(1.2f),
                shape = RoundedCornerShape(18.dp),
                color = colors.surfaceCard,
                border = BorderStroke(1.dp, colors.border),
                shadowElevation = 3.dp
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = stringResource(R.string.label_score),
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.inkTertiary
                        )
                        Text(
                            text = "%,d".format(state.score),
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                            color = colors.inkPrimary
                        )
                    }
                    if (state.combo >= 2) {
                        Surface(
                            shape = CircleShape,
                            color = colors.accentSoft
                        ) {
                            Text(
                                text = "x${state.combo}",
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.accent,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
            }

            // Stage / Lives pill
            Surface(
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(18.dp),
                color = if (state.isBossStage) colors.magentaSoft else colors.surfaceCard,
                border = BorderStroke(
                    1.dp,
                    if (state.isBossStage) colors.magenta.copy(alpha = 0.35f) else colors.border
                ),
                shadowElevation = 3.dp
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = if (state.isBossStage) "BOSS ${state.stage}" else "STAGE ${state.stage.toString().padStart(2, '0')}",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (state.isBossStage) colors.magenta else colors.accent
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        repeat(state.lives.coerceAtLeast(0)) {
                            Box(
                                modifier = Modifier
                                    .size(9.dp)
                                    .clip(CircleShape)
                                    .background(if (state.isBossStage) colors.magenta else colors.accent)
                            )
                        }
                        if (state.lives == 0) {
                            Box(
                                modifier = Modifier
                                    .size(9.dp)
                                    .clip(CircleShape)
                                    .background(colors.border)
                            )
                        }
                    }
                }
            }

            // Pause button (full 48dp touch target)
            Surface(
                shape = CircleShape,
                color = colors.surfaceCard,
                border = BorderStroke(1.dp, colors.border),
                shadowElevation = 3.dp
            ) {
                IconButton(
                    onClick = {
                        if (state.phase == GamePhase.PAUSED) onResume() else onPause()
                    },
                    modifier = Modifier.testTag("pause_game_button")
                ) {
                    Icon(
                        imageVector = if (state.phase == GamePhase.PAUSED) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                        contentDescription = stringResource(R.string.desc_pause),
                        tint = colors.inkPrimary,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }

        // Boss health bar when fighting a boss
        state.boss?.let { boss ->
            Spacer(modifier = Modifier.height(8.dp))
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp),
                shape = RoundedCornerShape(16.dp),
                color = colors.magentaSoft,
                border = BorderStroke(1.dp, colors.magenta.copy(alpha = 0.28f))
            ) {
                Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.Bolt,
                                contentDescription = null,
                                tint = colors.magenta,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = boss.pattern.title,
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.magenta
                            )
                        }
                        Text(
                            text = "${boss.hp}/${boss.maxHp}" + if (boss.shieldActive) "  •  SHIELD" else "",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (boss.shieldActive) colors.cyan else colors.magenta
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    LinearProgressIndicator(
                        progress = { (boss.hp.toFloat() / boss.maxHp.coerceAtLeast(1)).coerceIn(0f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(CircleShape),
                        color = if (boss.shieldActive) colors.cyan else colors.magenta,
                        trackColor = Color.White
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Main rounded luminous white arena board
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .widthIn(max = 600.dp)
                .shadow(
                    elevation = 12.dp,
                    shape = RoundedCornerShape(28.dp),
                    ambientColor = colors.accent.copy(alpha = 0.12f),
                    spotColor = colors.inkPrimary.copy(alpha = 0.08f)
                )
                .clip(RoundedCornerShape(28.dp))
                .background(colors.arenaBg)
        ) {
            // Arena Canvas with crisp border & direct touch-drag paddle control
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .onSizeChanged { canvasSize = it }
                    .pointerInput(state.phase) {
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            val w = size.width.toFloat().coerceAtLeast(1f)
                            val h = size.height.toFloat().coerceAtLeast(1f)
                            val scale = minOf(w / WORLD_W, h / WORLD_H)
                            val ox = (w - WORLD_W * scale) / 2f
                            fun toWorldX(px: Float): Float = (px - ox) / scale

                            if (state.phase == GamePhase.AIMING || state.phase == GamePhase.PLAYING) {
                                onMovePaddle(toWorldX(down.position.x))
                            }
                            var movedDist = 0f
                            var prevX = down.position.x
                            drag(down.id) { change ->
                                movedDist += abs(change.position.x - prevX)
                                prevX = change.position.x
                                if (state.phase == GamePhase.AIMING || state.phase == GamePhase.PLAYING) {
                                    onMovePaddle(toWorldX(change.position.x))
                                }
                                change.consume()
                            }
                            if (state.phase == GamePhase.AIMING && movedDist < 28f) {
                                onLaunchBall()
                            }
                        }
                    }
                    .testTag("game_arena_canvas")
            ) {
                renderPrismArena(
                    state = state,
                    accentColor = colors.accent,
                    accentDark = colors.accentDark,
                    gridColor = colors.arenaGrid,
                    mintColor = colors.mint,
                    magentaColor = colors.magenta,
                    pulsePhase = pulsePhase
                )
            }

            // Crisp hairline rounded border over canvas
            Surface(
                modifier = Modifier.fillMaxSize(),
                shape = RoundedCornerShape(28.dp),
                color = Color.Transparent,
                border = BorderStroke(
                    width = 1.5.dp,
                    color = if (state.isBossStage) colors.magenta.copy(alpha = 0.3f) else colors.border
                )
            ) {}

            // Floating Tap to Launch pill when aiming
            androidx.compose.animation.AnimatedVisibility(
                visible = state.phase == GamePhase.AIMING,
                enter = fadeIn() + scaleIn(),
                exit = fadeOut(),
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(top = 150.dp)
            ) {
                AccentPillButton(
                    text = stringResource(R.string.btn_launch),
                    onClick = onLaunchBall,
                    icon = Icons.Rounded.PlayArrow,
                    containerColor = if (state.isBossStage) colors.magenta else colors.accent,
                    testTag = "launch_ball_button"
                )
            }

            // Active Power-Up Timer Pills along top-left inside arena
            if (state.activePowerUps.isNotEmpty() &&
                (state.phase == GamePhase.PLAYING || state.phase == GamePhase.AIMING)
            ) {
                Row(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    state.activePowerUps.forEach { active ->
                        Surface(
                            shape = CircleShape,
                            color = active.type.color.copy(alpha = 0.92f),
                            shadowElevation = 4.dp
                        ) {
                            Text(
                                text = if (active.type.name == "SHIELD") {
                                    active.type.label
                                } else {
                                    "${active.type.badge} ${active.remainingSec.toInt() + 1}s"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }

            // Stage / Boss / Pause / Game Over overlays
            androidx.compose.animation.AnimatedVisibility(
                visible = state.phase == GamePhase.PAUSED ||
                    state.phase == GamePhase.STAGE_CLEAR ||
                    state.phase == GamePhase.BOSS_DEFEATED ||
                    state.phase == GamePhase.GAME_OVER,
                enter = fadeIn() + scaleIn(initialScale = 0.94f),
                exit = fadeOut(),
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.White.copy(alpha = 0.72f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    when (state.phase) {
                        GamePhase.PAUSED -> PauseOverlayCard(
                            stage = state.stage,
                            score = state.score,
                            onResume = onResume,
                            onRestart = onRestart,
                            onHome = onExitToMenu
                        )
                        GamePhase.STAGE_CLEAR, GamePhase.BOSS_DEFEATED -> StageClearOverlayCard(
                            isBoss = state.phase == GamePhase.BOSS_DEFEATED,
                            stage = state.stage,
                            score = state.score,
                            onNextStage = onNextStage,
                            onHome = onExitToMenu
                        )
                        GamePhase.GAME_OVER -> GameOverOverlayCard(
                            state = state,
                            playerName = playerName,
                            onNameChange = { playerName = it.take(14) },
                            onSaveScore = { onSaveScore(playerName) },
                            onRestart = onRestart,
                            onHome = onExitToMenu
                        )
                        else -> Unit
                    }
                }
            }
        }
    }
}

@Composable
private fun PauseOverlayCard(
    stage: Int,
    score: Int,
    onResume: () -> Unit,
    onRestart: () -> Unit,
    onHome: () -> Unit
) {
    val colors = PrismTheme.colors
    RoundedWhiteCard(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 28.dp,
        shadowElevation = 18.dp,
        contentPadding = 24.dp
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "STAGE ${stage.toString().padStart(2, '0')}",
                style = MaterialTheme.typography.labelSmall,
                color = colors.accent
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = stringResource(R.string.status_paused),
                style = MaterialTheme.typography.displayMedium,
                color = colors.inkPrimary
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Score %,d".format(score),
                style = MaterialTheme.typography.titleMedium,
                color = colors.inkSecondary
            )
            Spacer(modifier = Modifier.height(22.dp))
            AccentPillButton(
                text = stringResource(R.string.btn_resume),
                icon = Icons.Rounded.PlayArrow,
                onClick = onResume,
                modifier = Modifier.fillMaxWidth(),
                testTag = "resume_button"
            )
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SoftPillButton(
                    text = stringResource(R.string.btn_restart),
                    icon = Icons.Rounded.Refresh,
                    onClick = onRestart,
                    modifier = Modifier.weight(1f),
                    testTag = "restart_button"
                )
                SoftPillButton(
                    text = stringResource(R.string.btn_home),
                    icon = Icons.Rounded.Home,
                    onClick = onHome,
                    modifier = Modifier.weight(1f),
                    testTag = "menu_button"
                )
            }
        }
    }
}

@Composable
private fun StageClearOverlayCard(
    isBoss: Boolean,
    stage: Int,
    score: Int,
    onNextStage: () -> Unit,
    onHome: () -> Unit
) {
    val colors = PrismTheme.colors
    val accent = if (isBoss) colors.magenta else colors.mint
    RoundedWhiteCard(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 28.dp,
        shadowElevation = 18.dp,
        contentPadding = 24.dp
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(58.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isBoss) Icons.Rounded.EmojiEvents else Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(30.dp)
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = if (isBoss) stringResource(R.string.status_boss_defeated) else stringResource(R.string.status_stage_clear),
                style = MaterialTheme.typography.headlineLarge,
                color = colors.inkPrimary,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Stage $stage Complete • %,d pts".format(score),
                style = MaterialTheme.typography.bodyMedium,
                color = colors.inkSecondary
            )
            if (isBoss) {
                Spacer(modifier = Modifier.height(8.dp))
                Surface(shape = CircleShape, color = colors.mintSoft) {
                    Text(
                        text = "+1 BONUS LIFE & BOSS REWARD",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.mint,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(22.dp))
            AccentPillButton(
                text = stringResource(R.string.btn_next_stage),
                icon = Icons.Rounded.PlayArrow,
                onClick = onNextStage,
                containerColor = accent,
                modifier = Modifier.fillMaxWidth(),
                testTag = "next_stage_button"
            )
            Spacer(modifier = Modifier.height(10.dp))
            SoftPillButton(
                text = stringResource(R.string.btn_home),
                icon = Icons.Rounded.Home,
                onClick = onHome,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun GameOverOverlayCard(
    state: GameSnapshot,
    playerName: String,
    onNameChange: (String) -> Unit,
    onSaveScore: () -> Unit,
    onRestart: () -> Unit,
    onHome: () -> Unit
) {
    val colors = PrismTheme.colors
    RoundedWhiteCard(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 28.dp,
        shadowElevation = 18.dp,
        contentPadding = 24.dp
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = if (state.score > 0 && state.score >= state.bestScore) {
                    stringResource(R.string.status_new_record)
                } else {
                    "RUN SUMMARY"
                },
                style = MaterialTheme.typography.labelSmall,
                color = if (state.score > 0 && state.score >= state.bestScore) colors.magenta else colors.accent
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = stringResource(R.string.status_game_over),
                style = MaterialTheme.typography.displayMedium,
                color = colors.inkPrimary
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "%,d".format(state.score),
                style = MaterialTheme.typography.displayLarge,
                color = colors.accent
            )
            Text(
                text = "Stage ${state.stage} • Max x${state.maxCombo} • ${state.bossesDefeated} Bosses",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.inkSecondary
            )

            if (state.score > 0 && !state.scoreSavedForRun) {
                Spacer(modifier = Modifier.height(16.dp))
                OutlinedTextField(
                    value = playerName,
                    onValueChange = onNameChange,
                    singleLine = true,
                    label = { Text(stringResource(R.string.label_player_name)) },
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("player_name_input"),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = colors.accent,
                        unfocusedBorderColor = colors.border,
                        focusedLabelColor = colors.accent
                    )
                )
                Spacer(modifier = Modifier.height(10.dp))
                AccentPillButton(
                    text = stringResource(R.string.btn_save_score),
                    icon = Icons.Rounded.EmojiEvents,
                    onClick = onSaveScore,
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "save_score_button"
                )
            } else if (state.scoreSavedForRun) {
                Spacer(modifier = Modifier.height(12.dp))
                Surface(shape = CircleShape, color = colors.mintSoft) {
                    Text(
                        text = "SAVED TO LEADERBOARD",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.mint,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SoftPillButton(
                    text = stringResource(R.string.btn_restart),
                    icon = Icons.Rounded.Refresh,
                    onClick = onRestart,
                    modifier = Modifier.weight(1f),
                    testTag = "game_over_restart_button"
                )
                SoftPillButton(
                    text = stringResource(R.string.btn_home),
                    icon = Icons.Rounded.Home,
                    onClick = onHome,
                    modifier = Modifier.weight(1f),
                    testTag = "game_over_home_button"
                )
            }
        }
    }
}
