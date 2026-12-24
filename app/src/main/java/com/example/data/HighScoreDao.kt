package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface HighScoreDao {
    @Query("SELECT * FROM high_scores ORDER BY score DESC, stageReached DESC, timestamp ASC LIMIT 25")
    fun getTopScores(): Flow<List<HighScoreEntity>>

    @Query("SELECT MAX(score) FROM high_scores")
    fun getBestScore(): Flow<Int?>

    @Query("SELECT MAX(stageReached) FROM high_scores")
    fun getHighestStage(): Flow<Int?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertScore(entry: HighScoreEntity): Long

    @Query("DELETE FROM high_scores")
    suspend fun clearAllScores()
}
