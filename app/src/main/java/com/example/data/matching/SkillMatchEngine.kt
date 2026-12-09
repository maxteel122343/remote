package com.example.data.matching

import com.example.data.model.CuratedResource
import com.example.data.model.MatchRecommendation
import com.example.data.model.RemoteCompany
import com.example.data.model.RemoteJob
import com.example.data.model.ResourceCategory

object SkillMatchEngine {

    fun matchJobs(
        jobs: List<RemoteJob>,
        skills: List<String>,
        experienceLevel: String,
        preferredLocation: String
    ): List<MatchRecommendation<RemoteJob>> {
        val normalizedSkills = skills.map { it.lowercase().trim() }.filter { it.isNotBlank() }
        if (normalizedSkills.isEmpty()) {
            return jobs.take(6).map { job ->
                MatchRecommendation(
                    item = job,
                    matchPercent = 72,
                    reasons = listOf("Popular remote role", job.candidateLocation)
                )
            }
        }

        return jobs.map { job ->
            val haystack = "${job.title} ${job.category} ${job.tags.joinToString(" ")} ${job.descriptionPlain}".lowercase()
            val matchedSkills = normalizedSkills.filter { skill ->
                haystack.contains(skill)
            }

            var score = 52 + (matchedSkills.size * 16).coerceAtMost(36)
            val reasons = mutableListOf<String>()

            if (matchedSkills.isNotEmpty()) {
                reasons.add("Matches ${matchedSkills.take(3).joinToString(", ") { it.replaceFirstChar(Char::uppercase) }}")
            }

            if (experienceLevel.isNotBlank() && haystack.contains(experienceLevel.lowercase())) {
                score += 7
                reasons.add("$experienceLevel level fit")
            }

            if (job.candidateLocation.contains("Worldwide", ignoreCase = true) ||
                (preferredLocation.isNotBlank() && job.candidateLocation.contains(preferredLocation, ignoreCase = true))
            ) {
                score += 5
                reasons.add(job.candidateLocation)
            }

            if (job.salary != "Competitive" && job.salary.isNotBlank()) {
                score += 3
                reasons.add("Transparent salary")
            }

            if (reasons.isEmpty()) {
                reasons.add("${job.category} • ${job.jobType}")
            }

            MatchRecommendation(
                item = job,
                matchPercent = score.coerceIn(55, 99),
                reasons = reasons.distinct().take(3)
            )
        }.sortedByDescending { it.matchPercent }
    }

    fun matchCompanies(
        companies: List<RemoteCompany>,
        skills: List<String>
    ): List<MatchRecommendation<RemoteCompany>> {
        val normalizedSkills = skills.map { it.lowercase().trim() }.filter { it.isNotBlank() }
        return companies.map { company ->
            val haystack = "${company.name} ${company.description} ${company.techTags.joinToString(" ")} ${company.focusArea}".lowercase()
            val hits = normalizedSkills.filter { haystack.contains(it) }
            val score = (58 + hits.size * 15 + if (company.remotePolicy == "100% Remote") 8 else 3).coerceIn(58, 98)
            val reasons = buildList {
                if (hits.isNotEmpty()) {
                    add("Uses ${hits.take(2).joinToString(", ") { it.replaceFirstChar(Char::uppercase) }}")
                }
                add(company.remotePolicy)
                add(company.regionTag)
            }.take(3)

            MatchRecommendation(
                item = company,
                matchPercent = score,
                reasons = reasons
            )
        }.sortedByDescending { it.matchPercent }
    }

    fun matchResources(
        resources: List<CuratedResource>,
        skills: List<String>,
        experienceLevel: String
    ): List<MatchRecommendation<CuratedResource>> {
        val normalizedSkills = skills.map { it.lowercase().trim() }.filter { it.isNotBlank() }
        return resources.filter {
            it.category in listOf(
                ResourceCategory.JOB_BOARDS,
                ResourceCategory.INTERVIEWING,
                ResourceCategory.ARTICLES,
                ResourceCategory.TOOLS,
                ResourceCategory.RELOCATION
            )
        }.map { res ->
            val haystack = "${res.title} ${res.description} ${res.tags.joinToString(" ")}".lowercase()
            val hits = normalizedSkills.filter { haystack.contains(it) }
            val bonus = when {
                res.category == ResourceCategory.INTERVIEWING && experienceLevel.contains("Junior", true) -> 10
                res.category == ResourceCategory.JOB_BOARDS -> 6
                else -> 3
            }
            val score = (60 + hits.size * 14 + bonus).coerceIn(60, 96)
            val reasons = buildList {
                if (hits.isNotEmpty()) {
                    add("Relevant to ${hits.first().replaceFirstChar(Char::uppercase)}")
                }
                add(res.category.shortLabel)
            }
            MatchRecommendation(
                item = res,
                matchPercent = score,
                reasons = reasons
            )
        }.sortedByDescending { it.matchPercent }
    }
}
