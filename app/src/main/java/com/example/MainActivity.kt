package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.components.RoundedFloatingTabBar
import com.example.ui.screens.GameArenaScreen
import com.example.ui.screens.HomePlayTab
import com.example.ui.screens.LeaderboardTab
import com.example.ui.screens.SettingsSheet
import com.example.ui.screens.StagesTab
import com.example.ui.theme.PrismBreakTheme
import com.example.ui.theme.PrismTheme
import com.example.viewmodel.AppTab
import com.example.viewmodel.GameViewModel

class MainActivity : ComponentActivity() {
    private val viewModel: GameViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT
            ),
            navigationBarStyle = SystemBarStyle.light(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT
            )
        )
        setContent {
            val preferences by viewModel.preferences.collectAsStateWithLifecycle()
            PrismBreakTheme(accentPreset = preferences.accentPreset) {
                PrismBreakApp(viewModel = viewModel)
            }
        }
    }
}

@Composable
private fun PrismBreakApp(viewModel: GameViewModel) {
    val selectedTab by viewModel.selectedTab.collectAsStateWithLifecycle()
    val isInArena by viewModel.isInArena.collectAsStateWithLifecycle()
    val showSettings by viewModel.showSettings.collectAsStateWithLifecycle()
    val preferences by viewModel.preferences.collectAsStateWithLifecycle()
    val gameState by viewModel.gameState.collectAsStateWithLifecycle()
    val leaderboard by viewModel.leaderboard.collectAsStateWithLifecycle()
    val bestScoreDb by viewModel.bestScoreDb.collectAsStateWithLifecycle()
    val highestStageDb by viewModel.highestStageDb.collectAsStateWithLifecycle()

    val colors = PrismTheme.colors

    Crossfade(
        targetState = isInArena,
        label = "screenMode"
    ) { playing ->
        if (playing) {
            GameArenaScreen(
                state = gameState,
                defaultPlayerName = preferences.lastPlayerName,
                onTick = viewModel::tick,
                onMovePaddle = viewModel::movePaddleTo,
                onLaunchBall = viewModel::launchBall,
                onPause = viewModel::pauseGame,
                onResume = viewModel::resumeGame,
                onRestart = viewModel::restartCurrentGame,
                onNextStage = viewModel::nextStage,
                onSaveScore = viewModel::saveRunScore,
                onExitToMenu = viewModel::exitArenaToHome
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(colors.canvas),
                contentAlignment = Alignment.TopCenter
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 620.dp)
                        .statusBarsPadding()
                ) {
                    Crossfade(
                        targetState = selectedTab,
                        label = "tabTransition"
                    ) { tab ->
                        when (tab) {
                            AppTab.PLAY -> HomePlayTab(
                                gameState = gameState,
                                bestScore = maxOf(bestScoreDb ?: 0, gameState.bestScore),
                                highestStage = maxOf(highestStageDb ?: 1, gameState.stage),
                                onPlayNew = { viewModel.startGame(1) },
                                onContinueRun = viewModel::resumeToArena,
                                onStartBossRush = { viewModel.startGame(5) },
                                onOpenSettings = { viewModel.openSettings(true) }
                            )
                            AppTab.STAGES -> StagesTab(
                                highestStage = maxOf(highestStageDb ?: 1, gameState.stage),
                                onSelectStage = { stageNum -> viewModel.startGame(stageNum) }
                            )
                            AppTab.RANKS -> LeaderboardTab(
                                entries = leaderboard,
                                onClearAll = viewModel::clearLeaderboard,
                                onPlayNow = { viewModel.startGame(1) }
                            )
                        }
                    }

                    RoundedFloatingTabBar(
                        selectedTab = selectedTab,
                        onTabSelected = viewModel::selectTab,
                        modifier = Modifier.align(Alignment.BottomCenter)
                    )
                }
            }

            if (showSettings) {
                SettingsSheet(
                    preferences = preferences,
                    onDismiss = { viewModel.openSettings(false) },
                    onToggleSound = viewModel::toggleSound,
                    onToggleHaptics = viewModel::toggleHaptics,
                    onToggleShake = viewModel::toggleShake,
                    onSelectAccent = viewModel::setAccentPreset
                )
            }
        }
    }
}
