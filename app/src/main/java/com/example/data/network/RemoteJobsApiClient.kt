package com.example.data.network

import androidx.core.text.HtmlCompat
import com.example.data.model.RemoteJob
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.concurrent.TimeUnit

data class JobsFeedResult(
    val jobs: List<RemoteJob>,
    val isLive: Boolean,
    val sourceSummary: String,
    val errorMessage: String? = null
)

class RemoteJobsApiClient {
    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(12, TimeUnit.SECONDS)
        .build()

    suspend fun fetchLiveJobs(): JobsFeedResult = withContext(Dispatchers.IO) {
        val collected = mutableListOf<RemoteJob>()
        val activeSources = mutableListOf<String>()
        var lastError: String? = null

        // 1. Remotive Public API
        try {
            val request = Request.Builder()
                .url("https://remotive.com/api/remote-jobs?limit=45")
                .header("User-Agent", "RemoteHub-Android/1.0")
                .build()
            client.newCall(request).execute().use { response ->
                if (response.isSuccessful) {
                    val body = response.body?.string().orEmpty()
                    val parsed = parseRemotiveJson(body)
                    if (parsed.isNotEmpty()) {
                        collected.addAll(parsed)
                        activeSources.add("Remotive")
                    }
                } else {
                    lastError = "Remotive HTTP ${response.code}"
                }
            }
        } catch (e: Exception) {
            lastError = e.message ?: "Network error"
        }

        // 2. Arbeitnow Public Remote Job Board API
        try {
            val request = Request.Builder()
                .url("https://www.arbeitnow.com/api/job-board-api")
                .header("User-Agent", "RemoteHub-Android/1.0")
                .build()
            client.newCall(request).execute().use { response ->
                if (response.isSuccessful) {
                    val body = response.body?.string().orEmpty()
                    val parsed = parseArbeitnowJson(body)
                    if (parsed.isNotEmpty()) {
                        collected.addAll(parsed)
                        activeSources.add("Arbeitnow")
                    }
                }
            }
        } catch (_: Exception) {
            // Optional secondary source
        }

        if (collected.isNotEmpty()) {
            JobsFeedResult(
                jobs = collected.distinctBy { "${it.companyName.lowercase()}_${it.title.lowercase()}" },
                isLive = true,
                sourceSummary = "Live from ${activeSources.joinToString(" + ")}",
                errorMessage = null
            )
        } else {
            JobsFeedResult(
                jobs = fallbackCuratedJobs(),
                isLive = false,
                sourceSummary = "Offline Curated Snapshot",
                errorMessage = lastError ?: "Live feeds unreachable — showing curated remote roles"
            )
        }
    }

    private fun parseRemotiveJson(raw: String): List<RemoteJob> {
        val root = JSONObject(raw)
        val array = root.optJSONArray("jobs") ?: return emptyList()
        val results = mutableListOf<RemoteJob>()

        for (i in 0 until array.length()) {
            val obj = array.optJSONObject(i) ?: continue
            val id = "remotive_${obj.optLong("id", i.toLong())}"
            val title = obj.optString("title").trim()
            val company = obj.optString("company_name").trim()
            if (title.isBlank() || company.isBlank()) continue

            val tagsArray = obj.optJSONArray("tags")
            val tags = buildList {
                if (tagsArray != null) {
                    for (t in 0 until minOf(tagsArray.length(), 4)) {
                        val tag = tagsArray.optString(t).trim()
                        if (tag.isNotBlank()) add(tag)
                    }
                }
            }

            val rawSalary = obj.optString("salary").trim()
            val jobType = normalizeJobType(obj.optString("job_type"))
            val location = obj.optString("candidate_required_location").trim().ifBlank { "Worldwide" }
            val descriptionHtml = obj.optString("description")
            val descriptionPlain = stripHtml(descriptionHtml)

            results.add(
                RemoteJob(
                    id = id,
                    title = title,
                    companyName = company,
                    companyLogoUrl = obj.optString("company_logo_url").takeIf { it.startsWith("http") },
                    category = obj.optString("category").ifBlank { "Engineering" },
                    jobType = jobType,
                    candidateLocation = location,
                    salary = rawSalary.ifBlank { "Competitive" },
                    tags = tags.ifEmpty { listOf(obj.optString("category").ifBlank { "Remote" }) },
                    descriptionPlain = descriptionPlain.ifBlank { "Remote opportunity at $company ($location)." },
                    url = obj.optString("url").ifBlank { "https://remotive.com" },
                    source = "Remotive",
                    publishedDate = obj.optString("publication_date").take(10),
                    isLiveApi = true
                )
            )
        }
        return results
    }

    private fun parseArbeitnowJson(raw: String): List<RemoteJob> {
        val root = JSONObject(raw)
        val array = root.optJSONArray("data") ?: return emptyList()
        val results = mutableListOf<RemoteJob>()

        for (i in 0 until array.length()) {
            val obj = array.optJSONObject(i) ?: continue
            if (!obj.optBoolean("remote", false)) continue
            val title = obj.optString("title").trim()
            val company = obj.optString("company_name").trim()
            if (title.isBlank() || company.isBlank()) continue

            val tagsArray = obj.optJSONArray("tags")
            val tags = buildList {
                if (tagsArray != null) {
                    for (t in 0 until minOf(tagsArray.length(), 4)) {
                        val tag = tagsArray.optString(t).trim()
                        if (tag.isNotBlank()) add(tag)
                    }
                }
            }
            val category = inferCategory(title, tags)
            val slug = obj.optString("slug").ifBlank { i.toString() }

            results.add(
                RemoteJob(
                    id = "arbeitnow_$slug",
                    title = title,
                    companyName = company,
                    companyLogoUrl = null,
                    category = category,
                    jobType = "Full-time",
                    candidateLocation = obj.optString("location").ifBlank { "Europe / Remote" },
                    salary = "Competitive",
                    tags = tags.ifEmpty { listOf(category) },
                    descriptionPlain = stripHtml(obj.optString("description")).ifBlank {
                        "Remote role at $company."
                    },
                    url = obj.optString("url").ifBlank { "https://www.arbeitnow.com" },
                    source = "Arbeitnow",
                    publishedDate = "Recent",
                    isLiveApi = true
                )
            )
            if (results.size >= 25) break
        }
        return results
    }

    private fun normalizeJobType(raw: String): String {
        return when (raw.lowercase()) {
            "full_time", "full-time" -> "Full-time"
            "part_time", "part-time" -> "Part-time"
            "contract", "freelance" -> "Contract"
            else -> "Full-time"
        }
    }

    private fun inferCategory(title: String, tags: List<String>): String {
        val combined = "$title ${tags.joinToString(" ")}".lowercase()
        return when {
            combined.contains("design") || combined.contains("ux") || combined.contains("ui") -> "Design"
            combined.contains("product") -> "Product"
            combined.contains("data") || combined.contains("ml") || combined.contains("ai") -> "Data & AI"
            combined.contains("devops") || combined.contains("sre") || combined.contains("cloud") -> "DevOps"
            combined.contains("marketing") || combined.contains("growth") -> "Marketing"
            else -> "Software Development"
        }
    }

    private fun stripHtml(html: String): String {
        if (html.isBlank()) return ""
        return HtmlCompat.fromHtml(html, HtmlCompat.FROM_HTML_MODE_COMPACT)
            .toString()
            .replace(Regex("""\n{3,}"""), "\n\n")
            .trim()
    }

    private fun fallbackCuratedJobs(): List<RemoteJob> = listOf(
        RemoteJob(
            id = "curated_gitlab_1",
            title = "Senior Backend Engineer (Go / Ruby)",
            companyName = "GitLab",
            companyLogoUrl = null,
            category = "Software Development",
            jobType = "Full-time",
            candidateLocation = "Worldwide",
            salary = "$145,000 - $185,000",
            tags = listOf("Go", "Ruby", "PostgreSQL", "Async"),
            descriptionPlain = "Join GitLab's 100% remote engineering organization building developer workflows, CI/CD pipelines, and scalable distributed systems.",
            url = "https://about.gitlab.com/jobs/",
            source = "Remote DNA Curated",
            publishedDate = "Featured",
            isLiveApi = false
        ),
        RemoteJob(
            id = "curated_automattic_2",
            title = "Senior Android & Kotlin Engineer",
            companyName = "Automattic",
            companyLogoUrl = null,
            category = "Software Development",
            jobType = "Full-time",
            candidateLocation = "Worldwide",
            salary = "$135,000 - $175,000",
            tags = listOf("Kotlin", "Jetpack Compose", "Android", "Open Source"),
            descriptionPlain = "Build mobile publishing experiences used by millions across WordPress and Jetpack apps in a fully distributed team.",
            url = "https://automattic.com/work-with-us/",
            source = "Remote DNA Curated",
            publishedDate = "Featured",
            isLiveApi = false
        ),
        RemoteJob(
            id = "curated_doist_3",
            title = "Product Designer (Design Systems)",
            companyName = "Doist",
            companyLogoUrl = null,
            category = "Design",
            jobType = "Full-time",
            candidateLocation = "Worldwide (Async)",
            salary = "$120,000 - $155,000",
            tags = listOf("Figma", "Design Systems", "UX", "Async"),
            descriptionPlain = "Craft calm, focused productivity interfaces for Todoist and Twist with a remote-first team across 35+ countries.",
            url = "https://doist.com/careers",
            source = "Remote DNA Curated",
            publishedDate = "Featured",
            isLiveApi = false
        ),
        RemoteJob(
            id = "curated_zapier_4",
            title = "Staff Platform & DevOps Engineer",
            companyName = "Zapier",
            companyLogoUrl = null,
            category = "DevOps",
            jobType = "Full-time",
            candidateLocation = "Americas / EMEA",
            salary = "$165,000 - $210,000",
            tags = listOf("Kubernetes", "AWS", "Python", "Terraform"),
            descriptionPlain = "Scale cloud automation infrastructure powering millions of daily workflows with a 100% distributed engineering org.",
            url = "https://zapier.com/about",
            source = "Remote DNA Curated",
            publishedDate = "Featured",
            isLiveApi = false
        ),
        RemoteJob(
            id = "curated_huggingface_5",
            title = "Applied AI / ML Engineer",
            companyName = "AssemblyAI",
            companyLogoUrl = null,
            category = "Data & AI",
            jobType = "Full-time",
            candidateLocation = "US / Europe Remote",
            salary = "$160,000 - $205,000",
            tags = listOf("Python", "PyTorch", "Speech AI", "Distributed"),
            descriptionPlain = "Research and deploy production speech recognition and audio intelligence models in a remote-first engineering environment.",
            url = "https://www.assemblyai.com/careers",
            source = "Remote DNA Curated",
            publishedDate = "Featured",
            isLiveApi = false
        ),
        RemoteJob(
            id = "curated_buffer_6",
            title = "Full-Stack TypeScript Engineer",
            companyName = "Buffer",
            companyLogoUrl = null,
            category = "Software Development",
            jobType = "Full-time",
            candidateLocation = "Worldwide",
            salary = "$125,000 - $150,000",
            tags = listOf("TypeScript", "React", "Node.js", "4-Day Week"),
            descriptionPlain = "Build creator tools with transparent salaries, a 4-day workweek culture, and 100% remote autonomy.",
            url = "https://buffer.com/journey",
            source = "Remote DNA Curated",
            publishedDate = "Featured",
            isLiveApi = false
        ),
        RemoteJob(
            id = "curated_gradle_7",
            title = "Senior Build Tooling Engineer",
            companyName = "Gradle",
            companyLogoUrl = null,
            category = "Software Development",
            jobType = "Full-time",
            candidateLocation = "Worldwide",
            salary = "$140,000 - $180,000",
            tags = listOf("Kotlin", "Java", "Groovy", "Open Source"),
            descriptionPlain = "Improve build caching, performance analytics, and developer productivity for teams worldwide in a fully remote engineering org.",
            url = "https://gradle.com/careers/",
            source = "Remote DNA Curated",
            publishedDate = "Featured",
            isLiveApi = false
        ),
        RemoteJob(
            id = "curated_helpscout_8",
            title = "Technical Product Manager",
            companyName = "Help Scout",
            companyLogoUrl = null,
            category = "Product",
            jobType = "Full-time",
            candidateLocation = "Global Remote",
            salary = "$135,000 - $165,000",
            tags = listOf("Product", "SaaS", "Customer Experience", "Async"),
            descriptionPlain = "Lead product discovery and roadmap execution for customer support workflows on a distributed team.",
            url = "https://www.helpscout.com/company/careers/",
            source = "Remote DNA Curated",
            publishedDate = "Featured",
            isLiveApi = false
        )
    )
}
