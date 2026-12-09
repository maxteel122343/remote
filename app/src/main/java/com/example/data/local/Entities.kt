package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "saved_jobs")
data class SavedJobEntity(
    @PrimaryKey val jobId: String,
    val title: String,
    val companyName: String,
    val companyLogoUrl: String?,
    val category: String,
    val jobType: String,
    val candidateLocation: String,
    val salary: String,
    val tagsPipe: String,
    val descriptionPlain: String,
    val url: String,
    val source: String,
    val publishedDate: String,
    val status: String, // SAVED, APPLIED, INTERVIEWING, OFFER
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "favorite_items")
data class FavoriteItemEntity(
    @PrimaryKey val itemId: String,
    val itemType: String, // COMPANY or RESOURCE
    val title: String,
    val subtitle: String,
    val url: String,
    val categoryLabel: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "job_alerts")
data class JobAlertEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val keyword: String,
    val categoryFilter: String,
    val isActive: Boolean = true,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "user_profile")
data class UserProfileEntity(
    @PrimaryKey val id: Int = 1,
    val displayName: String,
    val headline: String,
    val experienceLevel: String,
    val preferredLocation: String,
    val skillsPipe: String,
    val nomadBudgetUsd: Int
)
