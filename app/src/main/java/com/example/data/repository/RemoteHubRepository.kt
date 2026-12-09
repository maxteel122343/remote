package com.example.data.repository

import android.content.Context
import com.example.data.local.AppDatabase
import com.example.data.local.FavoriteItemEntity
import com.example.data.local.JobAlertEntity
import com.example.data.local.SavedJobEntity
import com.example.data.local.UserProfileEntity
import com.example.data.model.ApplicationStatus
import com.example.data.model.CuratedCatalog
import com.example.data.model.CuratedResource
import com.example.data.model.FavoriteType
import com.example.data.model.RemoteCompany
import com.example.data.model.RemoteJob
import com.example.data.network.JobsFeedResult
import com.example.data.network.RemoteJobsApiClient
import com.example.data.parser.MarkdownCuratedParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

data class UserProfile(
    val displayName: String,
    val headline: String,
    val experienceLevel: String,
    val preferredLocation: String,
    val skills: List<String>,
    val nomadBudgetUsd: Int
)

class RemoteHubRepository(
    private val context: Context,
    private val database: AppDatabase,
    private val apiClient: RemoteJobsApiClient
) {
    private val savedJobDao = database.savedJobDao()
    private val favoriteItemDao = database.favoriteItemDao()
    private val jobAlertDao = database.jobAlertDao()
    private val userProfileDao = database.userProfileDao()

    val savedJobsFlow: Flow<List<SavedJobEntity>> = savedJobDao.observeAll()
    val favoritesFlow: Flow<List<FavoriteItemEntity>> = favoriteItemDao.observeAll()
    val alertsFlow: Flow<List<JobAlertEntity>> = jobAlertDao.observeAll()
    val userProfileFlow: Flow<UserProfile> = userProfileDao.observeProfile().map { entity ->
        if (entity == null) {
            defaultProfile()
        } else {
            UserProfile(
                displayName = entity.displayName,
                headline = entity.headline,
                experienceLevel = entity.experienceLevel,
                preferredLocation = entity.preferredLocation,
                skills = entity.skillsPipe.split("|").map { it.trim() }.filter { it.isNotBlank() },
                nomadBudgetUsd = entity.nomadBudgetUsd
            )
        }
    }

    suspend fun ensureDefaultsSeeded() {
        val currentProfile = userProfileDao.observeProfile().first()
        if (currentProfile == null) {
            val defaults = defaultProfile()
            userProfileDao.upsert(
                UserProfileEntity(
                    id = 1,
                    displayName = defaults.displayName,
                    headline = defaults.headline,
                    experienceLevel = defaults.experienceLevel,
                    preferredLocation = defaults.preferredLocation,
                    skillsPipe = defaults.skills.joinToString("|"),
                    nomadBudgetUsd = defaults.nomadBudgetUsd
                )
            )
        }
        val currentAlerts = jobAlertDao.observeAll().first()
        if (currentAlerts.isEmpty()) {
            jobAlertDao.insert(JobAlertEntity(keyword = "Kotlin", categoryFilter = "Software Development", isActive = true))
            jobAlertDao.insert(JobAlertEntity(keyword = "Remote", categoryFilter = "Design", isActive = true))
        }
    }

    suspend fun loadCuratedCatalog(): CuratedCatalog = withContext(Dispatchers.IO) {
        MarkdownCuratedParser.loadFromAssets(context)
    }

    suspend fun fetchLiveJobs(): JobsFeedResult = apiClient.fetchLiveJobs()

    suspend fun toggleSaveJob(job: RemoteJob, currentlySaved: Boolean) {
        if (currentlySaved) {
            savedJobDao.deleteById(job.id)
        } else {
            savedJobDao.upsert(job.toEntity(ApplicationStatus.SAVED))
        }
    }

    suspend fun markJobStatus(job: RemoteJob, status: ApplicationStatus) {
        savedJobDao.upsert(job.toEntity(status))
    }

    suspend fun updateSavedJobStatus(jobId: String, status: ApplicationStatus) {
        savedJobDao.updateStatus(jobId, status.name)
    }

    suspend fun removeSavedJob(jobId: String) {
        savedJobDao.deleteById(jobId)
    }

    suspend fun toggleFavoriteCompany(company: RemoteCompany, isFavorite: Boolean) {
        if (isFavorite) {
            favoriteItemDao.deleteById(company.id)
        } else {
            favoriteItemDao.upsert(
                FavoriteItemEntity(
                    itemId = company.id,
                    itemType = FavoriteType.COMPANY.name,
                    title = company.name,
                    subtitle = company.description,
                    url = company.careersUrl,
                    categoryLabel = company.remotePolicy
                )
            )
        }
    }

    suspend fun toggleFavoriteResource(resource: CuratedResource, isFavorite: Boolean) {
        if (isFavorite) {
            favoriteItemDao.deleteById(resource.id)
        } else {
            favoriteItemDao.upsert(
                FavoriteItemEntity(
                    itemId = resource.id,
                    itemType = FavoriteType.RESOURCE.name,
                    title = resource.title,
                    subtitle = resource.description,
                    url = resource.url,
                    categoryLabel = resource.category.shortLabel
                )
            )
        }
    }

    suspend fun removeFavorite(itemId: String) {
        favoriteItemDao.deleteById(itemId)
    }

    suspend fun addAlert(keyword: String, categoryFilter: String) {
        if (keyword.isBlank()) return
        jobAlertDao.insert(
            JobAlertEntity(
                keyword = keyword.trim(),
                categoryFilter = categoryFilter.ifBlank { "All" },
                isActive = true
            )
        )
    }

    suspend fun toggleAlert(id: Int, isActive: Boolean) {
        jobAlertDao.setActive(id, isActive)
    }

    suspend fun deleteAlert(id: Int) {
        jobAlertDao.deleteById(id)
    }

    suspend fun saveProfile(profile: UserProfile) {
        userProfileDao.upsert(
            UserProfileEntity(
                id = 1,
                displayName = profile.displayName.ifBlank { "Remote Explorer" },
                headline = profile.headline.ifBlank { "Remote Software Engineer" },
                experienceLevel = profile.experienceLevel.ifBlank { "Senior" },
                preferredLocation = profile.preferredLocation.ifBlank { "Worldwide" },
                skillsPipe = profile.skills.joinToString("|"),
                nomadBudgetUsd = profile.nomadBudgetUsd
            )
        )
    }

    suspend fun clearSavedData() {
        savedJobDao.clearAll()
        favoriteItemDao.clearAll()
    }

    private fun RemoteJob.toEntity(status: ApplicationStatus) = SavedJobEntity(
        jobId = id,
        title = title,
        companyName = companyName,
        companyLogoUrl = companyLogoUrl,
        category = category,
        jobType = jobType,
        candidateLocation = candidateLocation,
        salary = salary,
        tagsPipe = tags.joinToString("|"),
        descriptionPlain = descriptionPlain,
        url = url,
        source = source,
        publishedDate = publishedDate,
        status = status.name
    )

    private fun defaultProfile() = UserProfile(
        displayName = "Alex Rivera",
        headline = "Mobile & Full-Stack Engineer",
        experienceLevel = "Senior",
        preferredLocation = "Worldwide",
        skills = listOf("Kotlin", "Android", "TypeScript", "React", "Python"),
        nomadBudgetUsd = 2500
    )
}
