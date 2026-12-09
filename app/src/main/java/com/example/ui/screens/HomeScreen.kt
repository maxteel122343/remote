package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.WorkOutline
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.ResourceCategory
import com.example.ui.RemoteHubUiState
import com.example.ui.components.CompanyAvatarBadge
import com.example.ui.components.CuratedResourceCard
import com.example.ui.components.RemoteCompanyCard
import com.example.ui.components.RemoteJobCard
import com.example.ui.components.RemoteSearchBar
import com.example.ui.components.StatusPill
import com.example.ui.components.openExternalUrl
import com.example.ui.RemoteHubViewModel
import java.util.Calendar

@Composable
fun HomeScreen(
    uiState: RemoteHubUiState,
    viewModel: RemoteHubViewModel,
    onOpenJobs: () -> Unit,
    onOpenCompanies: () -> Unit,
    onOpenResources: (ResourceCategory?) -> Unit,
    onOpenNomadHub: () -> Unit,
    onOpenSmartMatch: () -> Unit,
    onOpenAlerts: () -> Unit,
    onOpenJobDetail: (String) -> Unit,
    onOpenCompanyDetail: (String) -> Unit
) {
    val context = LocalContext.current
    var globalQuery by rememberSaveable { mutableStateOf("") }

    val greeting = rememberGreeting(uiState.userProfile.displayName.substringBefore(" "))

    val searchResults = if (globalQuery.isBlank()) null else {
        val q = globalQuery.trim().lowercase()
        Triple(
            uiState.jobs.filter {
                "${it.title} ${it.companyName} ${it.tags.joinToString(" ")}".lowercase().contains(q)
            }.take(6),
            uiState.companies.filter {
                "${it.name} ${it.description} ${it.techTags.joinToString(" ")}".lowercase().contains(q)
            }.take(6),
            uiState.resources.filter {
                "${it.title} ${it.description} ${it.subCategory}".lowercase().contains(q)
            }.take(6)
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .testTag("home_screen"),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = greeting,
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "${uiState.userProfile.headline} • ${uiState.userProfile.preferredLocation}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .clickable(onClick = onOpenSmartMatch)
                            .testTag("home_match_badge"),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.AutoAwesome,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "For You",
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                RemoteSearchBar(
                    query = globalQuery,
                    onQueryChange = { globalQuery = it },
                    placeholder = "Search remote jobs, 200+ companies, tools…",
                    testTag = "home_global_search"
                )
            }
        }

        if (searchResults != null) {
            val (matchedJobs, matchedCompanies, matchedResources) = searchResults
            item {
                Text(
                    text = "Global Results (${matchedJobs.size + matchedCompanies.size + matchedResources.size})",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }
            if (matchedJobs.isEmpty() && matchedCompanies.isEmpty() && matchedResources.isEmpty()) {
                item {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text("No matches for \"$globalQuery\"", style = MaterialTheme.typography.titleMedium)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                "Try searching a stack like Kotlin, Python, React, or a city/tool.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
            items(matchedJobs, key = { "search_job_${it.id}" }) { job ->
                RemoteJobCard(
                    job = job,
                    isSaved = uiState.savedJobIds.contains(job.id),
                    isApplied = uiState.appliedJobIds.contains(job.id),
                    onCardClick = { onOpenJobDetail(job.id) },
                    onToggleSave = { viewModel.toggleSaveJob(job) },
                    onApplyClick = {
                        viewModel.markJobApplied(job)
                        openExternalUrl(context, job.url)
                    },
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }
            items(matchedCompanies, key = { "search_comp_${it.id}" }) { company ->
                RemoteCompanyCard(
                    company = company,
                    isFavorite = uiState.favoriteIds.contains(company.id),
                    onCardClick = { onOpenCompanyDetail(company.id) },
                    onToggleFavorite = { viewModel.toggleFavoriteCompany(company) },
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }
            items(matchedResources, key = { "search_res_${it.id}" }) { resource ->
                CuratedResourceCard(
                    resource = resource,
                    isFavorite = uiState.favoriteIds.contains(resource.id),
                    onOpenClick = { openExternalUrl(context, resource.url) },
                    onToggleFavorite = { viewModel.toggleFavoriteResource(resource) },
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }
        } else {
            // Hero Banner Card
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .clip(MaterialTheme.shapes.large)
                        .clickable(onClick = onOpenJobs)
                        .testTag("home_hero_card"),
                    shape = MaterialTheme.shapes.large,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Box(modifier = Modifier.height(176.dp)) {
                        Image(
                            painter = painterResource(id = R.drawable.img_hero_remote),
                            contentDescription = "Remote workspace overlooking coastline",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(
                                            Color.Transparent,
                                            Color(0xD9074A64)
                                        )
                                    )
                                )
                        )
                        Column(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(16.dp)
                        ) {
                            StatusPill(
                                text = "AWESOME REMOTE JOB CURATED",
                                containerColor = Color(0xFFCCFBF1),
                                contentColor = Color(0xFF115E59)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "Work from anywhere, curated daily",
                                style = MaterialTheme.typography.titleLarge,
                                color = Color.White
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "${uiState.companies.size} Remote DNA companies • ${uiState.resources.size} resources • ${uiState.jobs.size} open roles",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFFE0F2FE)
                            )
                        }
                    }
                }
            }

            // Quick Actions
            item {
                Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                    Text(
                        text = "Explore Hubs",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        QuickShortcutTile(
                            title = "Smart Match",
                            subtitle = "Skill fit",
                            icon = Icons.Default.AutoAwesome,
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            onClick = onOpenSmartMatch,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("shortcut_smart_match")
                        )
                        QuickShortcutTile(
                            title = "Nomads",
                            subtitle = "Cities & Grants",
                            icon = Icons.Default.Explore,
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                            onClick = onOpenNomadHub,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("shortcut_nomad_hub")
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        QuickShortcutTile(
                            title = "Job Boards",
                            subtitle = "${uiState.resourcesForCategory(ResourceCategory.JOB_BOARDS).size} boards",
                            icon = Icons.Default.WorkOutline,
                            containerColor = MaterialTheme.colorScheme.surface,
                            contentColor = MaterialTheme.colorScheme.onSurface,
                            onClick = { onOpenResources(ResourceCategory.JOB_BOARDS) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("shortcut_job_boards")
                        )
                        QuickShortcutTile(
                            title = "Job Alerts",
                            subtitle = "${uiState.activeAlertsCount} active",
                            icon = Icons.Default.NotificationsActive,
                            containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                            contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                            onClick = onOpenAlerts,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("shortcut_alerts")
                        )
                    }
                }
            }

            // Jobs of the Day Section
            item {
                SectionHeader(
                    title = "Jobs of the Day",
                    subtitle = uiState.jobsSourceSummary,
                    actionLabel = "All jobs",
                    onActionClick = onOpenJobs
                )
            }

            if (uiState.isLoadingJobs && uiState.jobs.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator()
                    }
                }
            } else {
                items(uiState.matchedJobs.take(4), key = { "home_job_${it.item.id}" }) { match ->
                    RemoteJobCard(
                        job = match.item,
                        isSaved = uiState.savedJobIds.contains(match.item.id),
                        isApplied = uiState.appliedJobIds.contains(match.item.id),
                        matchPercent = match.matchPercent,
                        onCardClick = { onOpenJobDetail(match.item.id) },
                        onToggleSave = { viewModel.toggleSaveJob(match.item) },
                        onApplyClick = {
                            viewModel.markJobApplied(match.item)
                            openExternalUrl(context, match.item.url)
                        },
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }
            }

            // Featured Remote DNA Companies
            item {
                SectionHeader(
                    title = "Remote DNA Companies",
                    subtitle = "${uiState.companies.size} distributed pioneers",
                    actionLabel = "Browse all",
                    onActionClick = onOpenCompanies
                )
            }

            item {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(uiState.matchedCompanies.take(10), key = { "home_comp_${it.item.id}" }) { match ->
                        val company = match.item
                        Card(
                            modifier = Modifier
                                .width(238.dp)
                                .clip(MaterialTheme.shapes.medium)
                                .clickable { onOpenCompanyDetail(company.id) },
                            shape = MaterialTheme.shapes.medium,
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    CompanyAvatarBadge(name = company.name, size = 40.dp)
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = company.name,
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = company.remotePolicy,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.secondary
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = company.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 3,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.height(48.dp)
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    company.techTags.take(2).forEach { tag ->
                                        StatusPill(
                                            text = tag,
                                            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickShortcutTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    containerColor: Color,
    contentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = containerColor,
        contentColor = contentColor,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.65f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                    tint = contentColor
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = contentColor.copy(alpha = 0.8f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun SectionHeader(
    title: String,
    subtitle: String,
    actionLabel: String,
    onActionClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        TextButton(onClick = onActionClick) {
            Text(actionLabel)
            Spacer(modifier = Modifier.width(4.dp))
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = null,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

private fun rememberGreeting(firstName: String): String {
    val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
    val prefix = when {
        hour < 12 -> "Good morning"
        hour < 18 -> "Good afternoon"
        else -> "Good evening"
    }
    return "$prefix, ${firstName.ifBlank { "Explorer" }}"
}
