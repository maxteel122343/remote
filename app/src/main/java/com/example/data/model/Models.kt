package com.example.data.model

enum class ApplicationStatus(val label: String) {
    SAVED("Saved"),
    APPLIED("Applied"),
    INTERVIEWING("Interviewing"),
    OFFER("Offer")
}

enum class ResourceCategory(
    val id: String,
    val title: String,
    val shortLabel: String
) {
    JOB_BOARDS("job_boards", "Job Boards & Aggregators", "Job Boards"),
    TOOLS("tools", "Remote Work Tools", "Tools"),
    ARTICLES("articles", "Articles & Guides", "Articles"),
    INTERVIEWING("interviewing", "Interviewing & Prep", "Interviewing"),
    HOUSING("housing", "Coliving & Housing", "Housing"),
    RELOCATION("relocation", "Relocation Incentives", "Relocation"),
    PODCASTS_BOOKS("podcasts_books", "Podcasts, Books & Videos", "Media"),
    COMMUNITIES("communities", "Communities, Q&A & Events", "Communities"),
    LAW_FINANCE("law_finance", "Law, Tax & Finance", "Law & Tax")
}

enum class FavoriteType {
    COMPANY,
    RESOURCE
}

data class RemoteJob(
    val id: String,
    val title: String,
    val companyName: String,
    val companyLogoUrl: String?,
    val category: String,
    val jobType: String,
    val candidateLocation: String,
    val salary: String,
    val tags: List<String>,
    val descriptionPlain: String,
    val url: String,
    val source: String,
    val publishedDate: String,
    val isLiveApi: Boolean = true
)

data class RemoteCompany(
    val id: String,
    val name: String,
    val careersUrl: String,
    val description: String,
    val techTags: List<String>,
    val regionTag: String,
    val remotePolicy: String,
    val focusArea: String
)

data class CuratedResource(
    val id: String,
    val title: String,
    val url: String,
    val description: String,
    val category: ResourceCategory,
    val subCategory: String,
    val tags: List<String>
)

data class NomadCity(
    val id: String,
    val city: String,
    val country: String,
    val region: String,
    val monthlyCostUsd: Int,
    val wifiMbps: Int,
    val safetyScore: Int,
    val communityScore: Int,
    val lifestyleTags: List<String>,
    val highlight: String,
    val mapXFraction: Float,
    val mapYFraction: Float,
    val linkedHousingTitles: List<String>
)

data class MatchRecommendation<T>(
    val item: T,
    val matchPercent: Int,
    val reasons: List<String>
)

data class CuratedCatalog(
    val companies: List<RemoteCompany>,
    val resources: List<CuratedResource>,
    val nomadCities: List<NomadCity>
)
