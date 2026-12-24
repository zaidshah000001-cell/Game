package com.example.data

import kotlinx.coroutines.flow.Flow

class HighScoreRepository(private val highScoreDao: HighScoreDao) {
    val topScores: Flow<List<HighScoreEntity>> = highScoreDao.getTopScores()
    val bestScore: Flow<Int?> = highScoreDao.getBestScore()
    val highestStage: Flow<Int?> = highScoreDao.getHighestStage()

    suspend fun saveScore(
        playerName: String,
        score: Int,
        stageReached: Int,
        maxCombo: Int,
        bossesDefeated: Int
    ): Long {
        val sanitized = playerName.trim().ifEmpty { "PLAYER" }.take(14).uppercase()
        return highScoreDao.insertScore(
            HighScoreEntity(
                playerName = sanitized,
                score = score,
                stageReached = stageReached,
                maxCombo = maxCombo,
                bossesDefeated = bossesDefeated
            )
        )
    }

    suspend fun clearAll() {
        highScoreDao.clearAllScores()
    }
}
