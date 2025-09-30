package com.example.mobileapp.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

@Dao
interface UserDao {
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(user: UserEntity): Long

    @Query("SELECT * FROM users WHERE name = :name LIMIT 1")
    suspend fun findByName(name: String): UserEntity?

    @Query("SELECT * FROM users ORDER BY name ASC")
    suspend fun getAll(): List<UserEntity>
}

@Dao
interface ScoreDao {
    @Insert
    suspend fun insert(score: ScoreEntity): Long

    @Query("SELECT users.name AS name, MAX(scores.score) AS best FROM scores JOIN users ON users.id = scores.userId GROUP BY userId ORDER BY best DESC LIMIT :limit")
    suspend fun getLeaderboard(limit: Int = 50): List<LeaderboardRow>

    @Query("SELECT * FROM scores WHERE userId = :userId ORDER BY timestamp DESC LIMIT :limit")
    suspend fun getUserScores(userId: Long, limit: Int = 50): List<ScoreEntity>
}

data class LeaderboardRow(val name: String, val best: Int)


