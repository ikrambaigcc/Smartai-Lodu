package com.example.data

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.RoomDatabase
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "player_profiles")
data class PlayerProfileEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val avatarPath: String? = null,
    val preferredColor: String = "RED",
    val wins: Int = 0,
    val losses: Int = 0,
    val captures: Int = 0,
    val highScore: Int = 0,
    val matchesPlayed: Int = 0,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "match_records")
data class MatchRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val winnerName: String,
    val winnerColor: String,
    val playerCount: Int,
    val topScore: Int,
    val durationSeconds: Long,
    val mode: String,
    val difficulty: String,
    val timestampMillis: Long = System.currentTimeMillis()
)

@Dao
interface LudoDao {
    @Query("SELECT * FROM player_profiles ORDER BY id ASC")
    fun observeProfiles(): Flow<List<PlayerProfileEntity>>

    @Query("SELECT * FROM player_profiles ORDER BY id ASC")
    suspend fun getProfilesOnce(): List<PlayerProfileEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProfile(profile: PlayerProfileEntity): Long

    @Update
    suspend fun updateProfile(profile: PlayerProfileEntity)

    @Query("DELETE FROM player_profiles WHERE id = :id")
    suspend fun deleteProfile(id: Long)

    @Query("SELECT * FROM match_records ORDER BY timestampMillis DESC LIMIT 40")
    fun observeMatchHistory(): Flow<List<MatchRecordEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMatchRecord(record: MatchRecordEntity): Long

    @Query("DELETE FROM player_profiles")
    suspend fun clearProfiles()

    @Query("DELETE FROM match_records")
    suspend fun clearMatchRecords()
}

@Database(
    entities = [PlayerProfileEntity::class, MatchRecordEntity::class],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun ludoDao(): LudoDao
}
