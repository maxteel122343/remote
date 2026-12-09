package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface SavedJobDao {
    @Query("SELECT * FROM saved_jobs ORDER BY updatedAt DESC")
    fun observeAll(): Flow<List<SavedJobEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: SavedJobEntity)

    @Query("UPDATE saved_jobs SET status = :status, updatedAt = :updatedAt WHERE jobId = :jobId")
    suspend fun updateStatus(jobId: String, status: String, updatedAt: Long = System.currentTimeMillis())

    @Query("DELETE FROM saved_jobs WHERE jobId = :jobId")
    suspend fun deleteById(jobId: String)

    @Query("DELETE FROM saved_jobs")
    suspend fun clearAll()
}

@Dao
interface FavoriteItemDao {
    @Query("SELECT * FROM favorite_items ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<FavoriteItemEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: FavoriteItemEntity)

    @Query("DELETE FROM favorite_items WHERE itemId = :itemId")
    suspend fun deleteById(itemId: String)

    @Query("DELETE FROM favorite_items")
    suspend fun clearAll()
}

@Dao
interface JobAlertDao {
    @Query("SELECT * FROM job_alerts ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<JobAlertEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: JobAlertEntity)

    @Query("UPDATE job_alerts SET isActive = :isActive WHERE id = :id")
    suspend fun setActive(id: Int, isActive: Boolean)

    @Query("DELETE FROM job_alerts WHERE id = :id")
    suspend fun deleteById(id: Int)
}

@Dao
interface UserProfileDao {
    @Query("SELECT * FROM user_profile WHERE id = 1")
    fun observeProfile(): Flow<UserProfileEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(profile: UserProfileEntity)
}
