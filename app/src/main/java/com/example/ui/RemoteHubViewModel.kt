package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.FavoriteItemEntity
import com.example.data.local.JobAlertEntity
import com.example.data.local.SavedJobEntity
import com.example.data.matching.SkillMatchEngine
import com.example.data.model.ApplicationStatus
import com.example.data.model.CuratedCatalog
import com.example.data.model.CuratedResource
import com.example.data.model.MatchRecommendation
import com.example.data.model.NomadCity
import com.example.data.model.RemoteCompany
import com.example.data.model.RemoteJob
import com.example.data.model.ResourceCategory
import com.example.data.repository.RemoteHubRepository
import com.example.data.repository.UserProfile
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class RemoteHubUiState(
    val isLoadingCatalog: Boolean = true,
    val isLoadingJobs: Boolean = true,
    val jobsSourceSummary: String = "Connecting to remote feeds…",
    val isLiveFeed: Boolean = false,
    val jobsError: String? = null,
    val jobs: List<RemoteJob> = emptyList(),
    val companies: List<RemoteCompany> = emptyList(),
    val resources: List<CuratedResource> = emptyList(),
    val nomadCities: List<NomadCity> = emptyList(),
    val savedJobs: List<SavedJobEntity> = emptyList(),
    val favorites: List<FavoriteItemEntity> = emptyList(),
    val alerts: List<JobAlertEntity> = emptyList(),
    val userProfile: UserProfile = UserProfile(
        displayName = "Alex Rivera",
        headline = "Mobile & Full-Stack Engineer",
        experienceLevel = "Senior",
        preferredLocation = "Worldwide",
        skills = listOf("Kotlin", "Android", "TypeScript", "React", "Python"),
        nomadBudgetUsd = 2500
    )
) {
    val savedJobIds: Set<String> get() = savedJobs.map { it.jobId }.toSet()
    val appliedJobIds: Set<String> get() = savedJobs.filter { it.status != ApplicationStatus.SAVED.name }.map { it.jobId }.toSet()
    val favoriteIds: Set<String> get() = favorites.map { it.itemId }.toSet()
    val activeAlertsCount: Int get() = alerts.count { it.isActive }

    val matchedJobs: List<MatchRecommendation<RemoteJob>>
        get() = SkillMatchEngine.matchJobs(
            jobs = jobs,
            skills = userProfile.skills,
            experienceLevel = userProfile.experienceLevel,
            preferredLocation = userProfile.preferredLocation
        )

    val matchedCompanies: List<MatchRecommendation<RemoteCompany>>
        get() = SkillMatchEngine.matchCompanies(
            companies = companies,
            skills = userProfile.skills
        )

    val matchedResources: List<MatchRecommendation<CuratedResource>>
        get() = SkillMatchEngine.matchResources(
            resources = resources,
            skills = userProfile.skills,
            experienceLevel = userProfile.experienceLevel
        )

    fun matchingJobsCountForAlert(alert: JobAlertEntity): Int {
        val kw = alert.keyword.trim().lowercase()
        return jobs.count { job ->
            val text = "${job.title} ${job.companyName} ${job.category} ${job.tags.joinToString(" ")}".lowercase()
            val kwMatch = kw.isBlank() || text.contains(kw)
            val catMatch = alert.categoryFilter == "All" ||
                job.category.contains(alert.categoryFilter, ignoreCase = true)
            kwMatch && catMatch
        }
    }

    fun findJobById(jobId: String): RemoteJob? {
        jobs.firstOrNull { it.id == jobId }?.let { return it }
        val saved = savedJobs.firstOrNull { it.jobId == jobId } ?: return null
        return RemoteJob(
            id = saved.jobId,
            title = saved.title,
            companyName = saved.companyName,
            companyLogoUrl = saved.companyLogoUrl,
            category = saved.category,
            jobType = saved.jobType,
            candidateLocation = saved.candidateLocation,
            salary = saved.salary,
            tags = saved.tagsPipe.split("|").filter { it.isNotBlank() },
            descriptionPlain = saved.descriptionPlain,
            url = saved.url,
            source = saved.source,
            publishedDate = saved.publishedDate,
            isLiveApi = false
        )
    }

    fun findCompanyById(companyId: String): RemoteCompany? =
        companies.firstOrNull { it.id == companyId }

    fun resourcesForCategory(category: ResourceCategory): List<CuratedResource> =
        resources.filter { it.category == category }
}

private data class FeedState(
    val isLoadingCatalog: Boolean = true,
    val isLoadingJobs: Boolean = true,
    val jobsSourceSummary: String = "Loading remote jobs…",
    val isLiveFeed: Boolean = false,
    val jobsError: String? = null,
    val jobs: List<RemoteJob> = emptyList(),
    val catalog: CuratedCatalog = CuratedCatalog(emptyList(), emptyList(), emptyList())
)

class RemoteHubViewModel(
    private val repository: RemoteHubRepository
) : ViewModel() {

    private val feedState = MutableStateFlow(FeedState())

    val uiState: StateFlow<RemoteHubUiState> = combine(
        feedState,
        repository.savedJobsFlow,
        repository.favoritesFlow,
        repository.alertsFlow,
        repository.userProfileFlow
    ) { feed, saved, favs, alerts, profile ->
        RemoteHubUiState(
            isLoadingCatalog = feed.isLoadingCatalog,
            isLoadingJobs = feed.isLoadingJobs,
            jobsSourceSummary = feed.jobsSourceSummary,
            isLiveFeed = feed.isLiveFeed,
            jobsError = feed.jobsError,
            jobs = feed.jobs,
            companies = feed.catalog.companies,
            resources = feed.catalog.resources,
            nomadCities = feed.catalog.nomadCities,
            savedJobs = saved,
            favorites = favs,
            alerts = alerts,
            userProfile = profile
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = RemoteHubUiState()
    )

    init {
        initialize()
    }

    private fun initialize() {
        viewModelScope.launch {
            repository.ensureDefaultsSeeded()
        }
        viewModelScope.launch {
            val catalog = repository.loadCuratedCatalog()
            feedState.value = feedState.value.copy(
                isLoadingCatalog = false,
                catalog = catalog
            )
        }
        refreshJobs()
    }

    fun refreshJobs() {
        viewModelScope.launch {
            feedState.value = feedState.value.copy(isLoadingJobs = true, jobsError = null)
            val result = repository.fetchLiveJobs()
            feedState.value = feedState.value.copy(
                isLoadingJobs = false,
                jobs = result.jobs,
                isLiveFeed = result.isLive,
                jobsSourceSummary = result.sourceSummary,
                jobsError = result.errorMessage
            )
        }
    }

    fun toggleSaveJob(job: RemoteJob) {
        viewModelScope.launch {
            val isSaved = uiState.value.savedJobIds.contains(job.id)
            repository.toggleSaveJob(job, isSaved)
        }
    }

    fun markJobApplied(job: RemoteJob) {
        viewModelScope.launch {
            repository.markJobStatus(job, ApplicationStatus.APPLIED)
        }
    }

    fun updateSavedJobStatus(jobId: String, status: ApplicationStatus) {
        viewModelScope.launch {
            repository.updateSavedJobStatus(jobId, status)
        }
    }

    fun removeSavedJob(jobId: String) {
        viewModelScope.launch {
            repository.removeSavedJob(jobId)
        }
    }

    fun toggleFavoriteCompany(company: RemoteCompany) {
        viewModelScope.launch {
            val isFav = uiState.value.favoriteIds.contains(company.id)
            repository.toggleFavoriteCompany(company, isFav)
        }
    }

    fun toggleFavoriteResource(resource: CuratedResource) {
        viewModelScope.launch {
            val isFav = uiState.value.favoriteIds.contains(resource.id)
            repository.toggleFavoriteResource(resource, isFav)
        }
    }

    fun removeFavorite(itemId: String) {
        viewModelScope.launch {
            repository.removeFavorite(itemId)
        }
    }

    fun addAlert(keyword: String, categoryFilter: String) {
        viewModelScope.launch {
            repository.addAlert(keyword, categoryFilter)
        }
    }

    fun toggleAlert(id: Int, isActive: Boolean) {
        viewModelScope.launch {
            repository.toggleAlert(id, isActive)
        }
    }

    fun deleteAlert(id: Int) {
        viewModelScope.launch {
            repository.deleteAlert(id)
        }
    }

    fun updateProfile(
        displayName: String,
        headline: String,
        experienceLevel: String,
        preferredLocation: String,
        skills: List<String>,
        nomadBudgetUsd: Int
    ) {
        viewModelScope.launch {
            repository.saveProfile(
                UserProfile(
                    displayName = displayName,
                    headline = headline,
                    experienceLevel = experienceLevel,
                    preferredLocation = preferredLocation,
                    skills = skills,
                    nomadBudgetUsd = nomadBudgetUsd
                )
            )
        }
    }

    fun clearSavedData() {
        viewModelScope.launch {
            repository.clearSavedData()
        }
    }

    class Factory(private val repository: RemoteHubRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return RemoteHubViewModel(repository) as T
        }
    }
}
