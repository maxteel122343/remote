package com.example.data.parser

import android.content.Context
import com.example.data.model.CuratedCatalog
import com.example.data.model.CuratedResource
import com.example.data.model.NomadCity
import com.example.data.model.RemoteCompany
import com.example.data.model.ResourceCategory

object MarkdownCuratedParser {

    private val markdownLinkRegex = Regex("""\[([^\]]+)]\((https?://[^)\s]+)\)""")

    fun loadFromAssets(context: Context): CuratedCatalog {
        val rawText = context.assets.open("readme.md").bufferedReader().use { it.readText() }
        return parse(rawText)
    }

    fun parse(markdown: String): CuratedCatalog {
        val lines = markdown.lines()
        val companies = mutableListOf<RemoteCompany>()
        val resources = mutableListOf<CuratedResource>()

        var currentH2 = ""
        var currentH4 = ""
        var indexCounter = 0

        var i = 0
        while (i < lines.size) {
            val rawLine = lines[i]
            val line = rawLine.trim()

            when {
                line.startsWith("## ") -> {
                    currentH2 = line.removePrefix("## ").trim()
                    currentH4 = ""
                }
                line.startsWith("#### ") -> {
                    currentH4 = line.removePrefix("#### ").trim()
                }
                currentH2.equals("Table of Contents", ignoreCase = true) ||
                    currentH2.equals("Languages", ignoreCase = true) ||
                    currentH2.equals("License", ignoreCase = true) ||
                    currentH2.isBlank() -> {
                    // Skip metadata sections
                }
                else -> {
                    val match = markdownLinkRegex.find(line)
                    if (match != null && (line.startsWith("1.") || line.startsWith("2.") || line.startsWith("*") || line.startsWith("-"))) {
                        val title = cleanText(match.groupValues[1])
                        val url = match.groupValues[2].trim()

                        // Extract trailing description after the first markdown link
                        val afterLink = line.substring(match.range.last + 1)
                            .trim()
                            .removePrefix("-")
                            .removePrefix("–")
                            .removePrefix("—")
                            .removePrefix(":")
                            .trim()

                        // Check next line for book author/metadata continuation
                        val extraLine = if (i + 1 < lines.size) {
                            val nextTrimmed = lines[i + 1].trim()
                            if (nextTrimmed.isNotEmpty() &&
                                !nextTrimmed.startsWith("#") &&
                                !nextTrimmed.startsWith("1.") &&
                                !nextTrimmed.startsWith("2.") &&
                                !nextTrimmed.startsWith("-") &&
                                !nextTrimmed.startsWith("*")
                            ) {
                                i++
                                nextTrimmed
                            } else {
                                ""
                            }
                        } else {
                            ""
                        }

                        val fullDescription = listOf(afterLink, extraLine)
                            .filter { it.isNotBlank() }
                            .joinToString(" ")
                            .let(::cleanText)

                        indexCounter++
                        if (currentH2.contains("Companies with", ignoreCase = true)) {
                            companies.add(
                                buildCompany(
                                    id = "comp_${indexCounter}_${slugify(title)}",
                                    name = title,
                                    url = url,
                                    description = fullDescription
                                )
                            )
                        } else {
                            val category = mapSectionToCategory(currentH2, currentH4)
                            if (category != null) {
                                val subCat = if (currentH4.isNotBlank()) "$currentH2 • $currentH4" else currentH2
                                resources.add(
                                    CuratedResource(
                                        id = "res_${indexCounter}_${slugify(title)}",
                                        title = title,
                                        url = url,
                                        description = fullDescription.ifBlank { "Curated ${category.shortLabel.lowercase()} resource from awesome-remote-job." },
                                        category = category,
                                        subCategory = subCat,
                                        tags = extractResourceTags(title, fullDescription, subCat)
                                    )
                                )
                            }
                        }
                    }
                }
            }
            i++
        }

        return CuratedCatalog(
            companies = companies.distinctBy { it.name.lowercase() },
            resources = resources.distinctBy { "${it.category.id}:${it.title.lowercase()}" },
            nomadCities = buildNomadCities()
        )
    }

    private fun mapSectionToCategory(h2: String, h4: String): ResourceCategory? {
        return when {
            h2.equals("Job boards", ignoreCase = true) -> ResourceCategory.JOB_BOARDS
            h2.equals("Job boards aggregators", ignoreCase = true) -> ResourceCategory.JOB_BOARDS
            h2.equals("Tools", ignoreCase = true) -> ResourceCategory.TOOLS
            h2.contains("Articles", ignoreCase = true) -> ResourceCategory.ARTICLES
            h2.equals("Interviewing", ignoreCase = true) -> ResourceCategory.INTERVIEWING
            h2.equals("Housing", ignoreCase = true) -> ResourceCategory.HOUSING
            h2.equals("Relocation Incentives", ignoreCase = true) -> ResourceCategory.RELOCATION
            h2.equals("Podcasts", ignoreCase = true) ||
                h2.equals("Books", ignoreCase = true) ||
                h2.equals("Videos", ignoreCase = true) ||
                h2.equals("Humor", ignoreCase = true) -> ResourceCategory.PODCASTS_BOOKS
            h2.equals("Communities", ignoreCase = true) ||
                h2.equals("Q&A", ignoreCase = true) ||
                h2.equals("Conferences", ignoreCase = true) ||
                h2.equals("Events", ignoreCase = true) ||
                h2.equals("Newsletters", ignoreCase = true) -> ResourceCategory.COMMUNITIES
            h2.contains("Law", ignoreCase = true) -> ResourceCategory.LAW_FINANCE
            h2.equals("Others", ignoreCase = true) -> {
                if (h4.isNotBlank()) ResourceCategory.TOOLS else ResourceCategory.COMMUNITIES
            }
            else -> null
        }
    }

    private fun buildCompany(
        id: String,
        name: String,
        url: String,
        description: String
    ): RemoteCompany {
        val text = "$name $description".lowercase()

        val techKeywords = listOf(
            "Python" to listOf("python", "django"),
            "React" to listOf("react", "react.js", "react native"),
            "Ruby / Rails" to listOf("ruby", "rails"),
            "JavaScript" to listOf("javascript", "node.js", "nodejs", "js", "ember", "angular", "vue"),
            "TypeScript" to listOf("typescript"),
            "Go" to listOf(" go,", " go ", "golang"),
            "Android" to listOf("android", "kotlin"),
            "iOS" to listOf("ios", "swift", "objective-c"),
            "Java" to listOf("java,", " java "),
            "PHP / WordPress" to listOf("php", "wordpress", "drupal", "laravel", "symfony"),
            "Cloud & DevOps" to listOf("aws", "kubernetes", "k8s", "terraform", "docker", "devops", "cloud"),
            "AI / ML" to listOf("ai ", "machine learning", "ml ", "deep learning", "nlp"),
            "Rust" to listOf("rust"),
            "Postgres / Data" to listOf("postgres", "mysql", "elasticsearch", "kafka", "spark")
        )

        val matchedTech = techKeywords.mapNotNull { (label, keys) ->
            if (keys.any { text.contains(it) }) label else null
        }.take(4)

        val region = when {
            text.contains("us only") || text.contains("u.s.") -> "US Only"
            text.contains("europe") || text.contains("uk") || text.contains("germany") ||
                text.contains("spain") || text.contains("polish") -> "Europe / EMEA"
            text.contains("latin america") || text.contains("latam") -> "Americas / LATAM"
            else -> "Global"
        }

        val policy = when {
            text.contains("100% remote") || text.contains("fully remote") || text.contains("all-remote") -> "100% Remote"
            text.contains("remote-first") -> "Remote-First"
            text.contains("distributed") -> "Distributed"
            else -> "Remote DNA"
        }

        val focusArea = when {
            text.contains("ai") || text.contains("machine learning") || text.contains("analytics") || text.contains("data") -> "AI & Data"
            text.contains("fintech") || text.contains("payment") || text.contains("billing") || text.contains("bank") || text.contains("tax") -> "Fintech"
            text.contains("education") || text.contains("edtech") || text.contains("learning") || text.contains("school") -> "EdTech"
            text.contains("health") || text.contains("medical") || text.contains("patient") -> "HealthTech"
            text.contains("open source") || text.contains("open-source") || text.contains("oss") -> "Open Source"
            text.contains("agency") || text.contains("consult") -> "Consulting"
            text.contains("security") || text.contains("privacy") || text.contains("auth") -> "Security"
            else -> "SaaS & Tech"
        }

        val displayDescription = description.ifBlank {
            "Recognized remote-DNA organization hiring distributed teams."
        }

        return RemoteCompany(
            id = id,
            name = name,
            careersUrl = url,
            description = displayDescription,
            techTags = matchedTech.ifEmpty { listOf(focusArea) },
            regionTag = region,
            remotePolicy = policy,
            focusArea = focusArea
        )
    }

    private fun extractResourceTags(title: String, desc: String, subCat: String): List<String> {
        val text = "$title $desc $subCat".lowercase()
        val tags = mutableListOf<String>()
        if (text.contains("free") || text.contains("open source")) tags.add("Free / OSS")
        if (text.contains("ai") || text.contains("ml")) tags.add("AI")
        if (text.contains("latam")) tags.add("LATAM")
        if (text.contains("europe")) tags.add("Europe")
        if (text.contains("crypto") || text.contains("web3")) tags.add("Web3")
        if (text.contains("design") || text.contains("ui/ux")) tags.add("Design")
        if (text.contains("coliving") || text.contains("coworking")) tags.add("Coliving")
        if (text.contains("grant") || text.contains("$")) tags.add("Grant")
        if (tags.isEmpty() && subCat.isNotBlank()) {
            tags.add(subCat.substringAfter("•").trim())
        }
        return tags.take(3)
    }

    private fun cleanText(input: String): String {
        return input
            .replace(Regex("""\[([^\]]+)]\([^)]+\)"""), "$1")
            .replace("**", "")
            .replace("__", "")
            .replace("`", "")
            .replace(Regex("""\s+"""), " ")
            .trim()
    }

    private fun slugify(text: String): String {
        return text.lowercase().replace(Regex("""[^a-z0-9]+"""), "_").trim('_').take(24)
    }

    private fun buildNomadCities(): List<NomadCity> = listOf(
        NomadCity(
            id = "city_mallorca",
            city = "Palma de Mallorca",
            country = "Spain",
            region = "Europe",
            monthlyCostUsd = 2450,
            wifiMbps = 180,
            safetyScore = 92,
            communityScore = 90,
            lifestyleTags = listOf("Beach", "Coliving", "Mediterranean"),
            highlight = "Home to bedndesk coliving & strong European tech timezone overlap.",
            mapXFraction = 0.49f,
            mapYFraction = 0.34f,
            linkedHousingTitles = listOf("bedndesk", "Anceu", "Sende")
        ),
        NomadCity(
            id = "city_tenerife",
            city = "Tenerife",
            country = "Spain (Canary Islands)",
            region = "Europe / Atlantic",
            monthlyCostUsd = 1950,
            wifiMbps = 160,
            safetyScore = 91,
            communityScore = 93,
            lifestyleTags = listOf("Sunny", "Surf", "Budget-Friendly"),
            highlight = "Year-round spring weather with Coworking in the Sun & Surf Office hubs.",
            mapXFraction = 0.43f,
            mapYFraction = 0.42f,
            linkedHousingTitles = listOf("Coworking in the Sun", "The Surf Office")
        ),
        NomadCity(
            id = "city_lisbon",
            city = "Lisbon",
            country = "Portugal",
            region = "Europe",
            monthlyCostUsd = 2600,
            wifiMbps = 210,
            safetyScore = 94,
            communityScore = 96,
            lifestyleTags = listOf("Tech Hub", "D8 Visa", "Coastal"),
            highlight = "Vibrant remote founder scene with Digital Nomad D8 visa & coastal coworking.",
            mapXFraction = 0.45f,
            mapYFraction = 0.36f,
            linkedHousingTitles = listOf("The Surf Office", "VerdeDesk")
        ),
        NomadCity(
            id = "city_copenhagen",
            city = "Copenhagen",
            country = "Denmark",
            region = "Europe",
            monthlyCostUsd = 3600,
            wifiMbps = 250,
            safetyScore = 97,
            communityScore = 88,
            lifestyleTags = listOf("Design", "Cycling", "High Speed"),
            highlight = "Home to Nest Copenhagen coliving and ultra-reliable Nordic fiber.",
            mapXFraction = 0.52f,
            mapYFraction = 0.23f,
            linkedHousingTitles = listOf("Nest Copenhagen")
        ),
        NomadCity(
            id = "city_taghazout",
            city = "Taghazout",
            country = "Morocco",
            region = "Africa",
            monthlyCostUsd = 1350,
            wifiMbps = 85,
            safetyScore = 85,
            communityScore = 89,
            lifestyleTags = listOf("Surf", "Low Cost", "Coliving"),
            highlight = "Relaxed oceanfront village hosting Sun Desk coworking & coliving.",
            mapXFraction = 0.46f,
            mapYFraction = 0.43f,
            linkedHousingTitles = listOf("Sun Desk")
        ),
        NomadCity(
            id = "city_bogota",
            city = "Bogotá",
            country = "Colombia",
            region = "LATAM",
            monthlyCostUsd = 1400,
            wifiMbps = 120,
            safetyScore = 76,
            communityScore = 87,
            lifestyleTags = listOf("US Timezone", "Low Cost", "Startups"),
            highlight = "US Eastern timezone alignment with HubBOG coworking & startup accelerator.",
            mapXFraction = 0.27f,
            mapYFraction = 0.56f,
            linkedHousingTitles = listOf("HubBOG")
        ),
        NomadCity(
            id = "city_tulsa",
            city = "Tulsa",
            country = "United States",
            region = "North America",
            monthlyCostUsd = 2100,
            wifiMbps = 240,
            safetyScore = 82,
            communityScore = 86,
            lifestyleTags = listOf("$10k Grant", "US Hub", "Community"),
            highlight = "Tulsa Remote offers $10,000 cash relocation grant plus coworking membership.",
            mapXFraction = 0.20f,
            mapYFraction = 0.36f,
            linkedHousingTitles = listOf("Tulsa Remote")
        ),
        NomadCity(
            id = "city_burlington",
            city = "Burlington, VT",
            country = "United States",
            region = "North America",
            monthlyCostUsd = 2700,
            wifiMbps = 200,
            safetyScore = 90,
            communityScore = 84,
            lifestyleTags = listOf("Nature", "Relocation Grant", "Quiet"),
            highlight = "Eligible for Vermont Remote Worker Grant up to $10,000 over two years.",
            mapXFraction = 0.26f,
            mapYFraction = 0.31f,
            linkedHousingTitles = listOf("Vermont Remote Worker Grant Program")
        ),
        NomadCity(
            id = "city_bali",
            city = "Canggu, Bali",
            country = "Indonesia",
            region = "Asia",
            monthlyCostUsd = 1550,
            wifiMbps = 95,
            safetyScore = 86,
            communityScore = 98,
            lifestyleTags = listOf("Tropical", "Low Cost", "Retreats"),
            highlight = "Massive global nomad ecosystem with retreats like deceler8 & coworking cafes.",
            mapXFraction = 0.81f,
            mapYFraction = 0.62f,
            linkedHousingTitles = listOf("deceler8", "Worldpackers")
        )
    )
}
