package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.ui.RemoteHubUiState
import com.example.ui.RemoteHubViewModel
import com.example.ui.components.CuratedResourceCard
import com.example.ui.components.RemoteCompanyCard
import com.example.ui.components.RemoteJobCard
import com.example.ui.components.StatusPill
import com.example.ui.components.openExternalUrl
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.SuccessGreenContainer

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SmartMatchScreen(
    uiState: RemoteHubUiState,
    viewModel: RemoteHubViewModel,
    onBack: () -> Unit,
    onOpenJobDetail: (String) -> Unit,
    onOpenCompanyDetail: (String) -> Unit
) {
    val context = LocalContext.current
    var newSkill by rememberSaveable { mutableStateOf("") }
    val profile = uiState.userProfile
    val levels = listOf("Junior", "Mid", "Senior", "Staff")

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Smart Skill Match", style = MaterialTheme.typography.titleLarge) },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("smart_match_back")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(padding)
                .testTag("smart_match_screen"),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.AutoAwesome,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Your Match Profile", style = MaterialTheme.typography.titleMedium)
                        }
                        Spacer(modifier = Modifier.height(10.dp))

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            OutlinedTextField(
                                value = newSkill,
                                onValueChange = { newSkill = it },
                                placeholder = { Text("Add skill (e.g. Go, Figma, DevOps)") },
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("smart_match_skill_input"),
                                shape = RoundedCornerShape(12.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            IconButton(
                                onClick = {
                                    val trimmed = newSkill.trim()
                                    if (trimmed.isNotBlank() && !profile.skills.any { it.equals(trimmed, true) }) {
                                        viewModel.updateProfile(
                                            profile.displayName,
                                            profile.headline,
                                            profile.experienceLevel,
                                            profile.preferredLocation,
                                            profile.skills + trimmed,
                                            profile.nomadBudgetUsd
                                        )
                                        newSkill = ""
                                    }
                                },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("smart_match_add_skill")
                            ) {
                                Icon(Icons.Default.Add, contentDescription = "Add skill", tint = MaterialTheme.colorScheme.primary)
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            profile.skills.forEach { skill ->
                                InputChip(
                                    selected = true,
                                    onClick = {
                                        viewModel.updateProfile(
                                            profile.displayName,
                                            profile.headline,
                                            profile.experienceLevel,
                                            profile.preferredLocation,
                                            profile.skills.filterNot { it == skill },
                                            profile.nomadBudgetUsd
                                        )
                                    },
                                    label = { Text(skill) },
                                    trailingIcon = {
                                        Icon(Icons.Default.Close, contentDescription = "Remove $skill", modifier = Modifier.size(16.dp))
                                    }
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        Text("Experience Level", style = MaterialTheme.typography.labelLarge)
                        Spacer(modifier = Modifier.height(6.dp))
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            levels.forEach { level ->
                                FilterChip(
                                    selected = profile.experienceLevel.equals(level, true),
                                    onClick = {
                                        viewModel.updateProfile(
                                            profile.displayName,
                                            profile.headline,
                                            level,
                                            profile.preferredLocation,
                                            profile.skills,
                                            profile.nomadBudgetUsd
                                        )
                                    },
                                    label = { Text(level) }
                                )
                            }
                        }
                    }
                }
            }

            item {
                Text("Top Matched Remote Jobs", style = MaterialTheme.typography.titleLarge)
            }
            items(uiState.matchedJobs.take(6), key = { "match_job_${it.item.id}" }) { match ->
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        StatusPill(
                            text = "${match.matchPercent}% Fit",
                            containerColor = SuccessGreenContainer,
                            contentColor = SuccessGreen
                        )
                        match.reasons.forEach { reason ->
                            StatusPill(
                                text = reason,
                                containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    RemoteJobCard(
                        job = match.item,
                        isSaved = uiState.savedJobIds.contains(match.item.id),
                        isApplied = uiState.appliedJobIds.contains(match.item.id),
                        onCardClick = { onOpenJobDetail(match.item.id) },
                        onToggleSave = { viewModel.toggleSaveJob(match.item) },
                        onApplyClick = {
                            viewModel.markJobApplied(match.item)
                            openExternalUrl(context, match.item.url)
                        }
                    )
                }
            }

            item {
                Text("Recommended Remote DNA Companies", style = MaterialTheme.typography.titleLarge)
            }
            items(uiState.matchedCompanies.take(5), key = { "match_comp_${it.item.id}" }) { match ->
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        StatusPill(
                            text = "${match.matchPercent}% Match",
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        match.reasons.forEach { reason ->
                            StatusPill(
                                text = reason,
                                containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    RemoteCompanyCard(
                        company = match.item,
                        isFavorite = uiState.favoriteIds.contains(match.item.id),
                        onCardClick = { onOpenCompanyDetail(match.item.id) },
                        onToggleFavorite = { viewModel.toggleFavoriteCompany(match.item) }
                    )
                }
            }

            item {
                Text("Recommended Guides & Tools", style = MaterialTheme.typography.titleLarge)
            }
            items(uiState.matchedResources.take(5), key = { "match_res_${it.item.id}" }) { match ->
                CuratedResourceCard(
                    resource = match.item,
                    isFavorite = uiState.favoriteIds.contains(match.item.id),
                    onOpenClick = { openExternalUrl(context, match.item.url) },
                    onToggleFavorite = { viewModel.toggleFavoriteResource(match.item) }
                )
            }
        }
    }
}
