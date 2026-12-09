package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        SavedJobEntity::class,
        FavoriteItemEntity::class,
        JobAlertEntity::class,
        UserProfileEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun savedJobDao(): SavedJobDao
    abstract fun favoriteItemDao(): FavoriteItemDao
    abstract fun jobAlertDao(): JobAlertDao
    abstract fun userProfileDao(): UserProfileDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "remotehub.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
