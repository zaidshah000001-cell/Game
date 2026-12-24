package com.example.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.HighScoreEntity
import com.example.data.HighScoreRepository
import com.example.data.PrismDatabase
import com.example.game.ArcadeFeedbackManager
import com.example.game.GamePhase
import com.example.game.GameSnapshot
import com.example.game.PrismBreakEngine
import com.example.ui.theme.AccentPreset
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class AppTab {
    PLAY,
    STAGES,
    RANKS
}

data class AppPreferences(
    val soundEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val shakeEnabled: Boolean = true,
    val accentPreset: AccentPreset = AccentPreset.INDIGO,
    val lastPlayerName: String = "ACE"
)

class GameViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = HighScoreRepository(
        PrismDatabase.getInstance(application).highScoreDao()
    )
    private val feedback = ArcadeFeedbackManager(application)
    private val engine = PrismBreakEngine(feedback)

    val leaderboard: StateFlow<List<HighScoreEntity>> = repository.topScores
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val bestScoreDb: StateFlow<Int?> = repository.bestScore
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val highestStageDb: StateFlow<Int?> = repository.highestStage
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 1)

    private val _selectedTab = MutableStateFlow(AppTab.PLAY)
    val selectedTab: StateFlow<AppTab> = _selectedTab.asStateFlow()

    private val _isInArena = MutableStateFlow(false)
    val isInArena: StateFlow<Boolean> = _isInArena.asStateFlow()

    private val _showSettings = MutableStateFlow(false)
    val showSettings: StateFlow<Boolean> = _showSettings.asStateFlow()

    private val _preferences = MutableStateFlow(AppPreferences())
    val preferences: StateFlow<AppPreferences> = _preferences.asStateFlow()

    private val _gameState = MutableStateFlow(engine.snapshot())
    val gameState: StateFlow<GameSnapshot> = _gameState.asStateFlow()

    init {
        viewModelScope.launch {
            bestScoreDb.collect { best ->
                engine.updateBestScore(best ?: 0)
                _gameState.value = engine.snapshot()
            }
        }
    }

    fun selectTab(tab: AppTab) {
        _selectedTab.value = tab
    }

    fun openSettings(show: Boolean) {
        _showSettings.value = show
    }

    fun startGame(stage: Int = 1) {
        _isInArena.value = true
        _gameState.value = engine.startNewGame(stage)
    }

    fun resumeToArena() {
        val current = _gameState.value.phase
        if (current == GamePhase.PAUSED || current == GamePhase.AIMING || current == GamePhase.PLAYING) {
            _isInArena.value = true
            _gameState.value = engine.resumeGame()
        } else {
            startGame(1)
        }
    }

    fun exitArenaToHome() {
        if (_gameState.value.phase == GamePhase.PLAYING || _gameState.value.phase == GamePhase.AIMING) {
            engine.pauseGame()
        }
        _isInArena.value = false
        _gameState.value = engine.snapshot()
    }

    fun nextStage() {
        _gameState.value = engine.nextStage()
    }

    fun pauseGame() {
        _gameState.value = engine.pauseGame()
    }

    fun resumeGame() {
        _gameState.value = engine.resumeGame()
    }

    fun restartCurrentGame() {
        _gameState.value = engine.startNewGame(1)
    }

    fun movePaddleTo(worldX: Float) {
        engine.setPaddleTarget(worldX)
    }

    fun launchBall() {
        _gameState.value = engine.launchBall()
    }

    fun tick(dtSeconds: Float) {
        _gameState.value = engine.step(dtSeconds)
    }

    fun saveRunScore(playerName: String) {
        val snap = _gameState.value
        if (snap.score <= 0 || snap.scoreSavedForRun) return
        val cleanName = playerName.trim().ifEmpty { _preferences.value.lastPlayerName }.take(14).uppercase()
        _preferences.update { it.copy(lastPlayerName = cleanName) }
        viewModelScope.launch {
            repository.saveScore(
                playerName = cleanName,
                score = snap.score,
                stageReached = snap.stage,
                maxCombo = snap.maxCombo,
                bossesDefeated = snap.bossesDefeated
            )
            _gameState.value = engine.markScoreSaved()
        }
    }

    fun clearLeaderboard() {
        viewModelScope.launch {
            repository.clearAll()
        }
    }

    fun toggleSound() {
        _preferences.update {
            val next = !it.soundEnabled
            feedback.soundEnabled = next
            it.copy(soundEnabled = next)
        }
    }

    fun toggleHaptics() {
        _preferences.update {
            val next = !it.hapticsEnabled
            feedback.hapticsEnabled = next
            it.copy(hapticsEnabled = next)
        }
    }

    fun toggleShake() {
        _preferences.update {
            val next = !it.shakeEnabled
            engine.screenShakeEnabled = next
            it.copy(shakeEnabled = next)
        }
    }

    fun setAccentPreset(preset: AccentPreset) {
        _preferences.update { it.copy(accentPreset = preset) }
    }
}
