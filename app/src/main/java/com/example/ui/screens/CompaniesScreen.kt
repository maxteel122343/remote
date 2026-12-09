package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.ui.RemoteHubUiState
import com.example.ui.RemoteHubViewModel
import com.example.ui.components.RemoteCompanyCard
import com.example.ui.components.RemoteSearchBar
import com.example.ui.components.StatusPill

@Composable
fun CompaniesScreen(
    uiState: RemoteHubUiState,
    viewModel: RemoteHubViewModel,
    onOpenCompanyDetail: (String) -> Unit
) {
    var query by rememberSaveable { mutableStateOf("") }
    var selectedFilter by rememberSaveable { mutableStateOf("All") }
    var selectedRegion by rememberSaveable { mutableStateOf("All Regions") }

    val focusFilters = listOf(
        "All",
        "100% Remote",
        "SaaS & Tech",
        "AI & Data",
        "Open Source",
        "Fintech",
        "Consulting",
        "Python",
        "React",
        "Ruby / Rails",
        "Go"
    )
    val regionFilters = listOf("All Regions", "Global", "Europe / EMEA", "US Only", "Americas / LATAM")

    val filtered = uiState.companies.filter { company ->
        val q = query.trim().lowercase()
        val matchesQuery = q.isBlank() ||
            "${company.name} ${company.description} ${company.techTags.joinToString(" ")} ${company.focusArea}"
                .lowercase().contains(q)

        val matchesFilter = when (selectedFilter) {
            "All" -> true
            "100% Remote" -> company.remotePolicy.equals("100% Remote", ignoreCase = true)
            else -> company.focusArea.equals(selectedFilter, ignoreCase = true) ||
                company.techTags.any { it.contains(selectedFilter, ignoreCase = true) }
        }

        val matchesRegion = selectedRegion == "All Regions" ||
            company.regionTag.equals(selectedRegion, ignoreCase = true)

        matchesQuery && matchesFilter && matchesRegion
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .testTag("companies_screen"),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column(modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Remote DNA Companies",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "${filtered.size} curated distributed organizations",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    StatusPill(
                        text = "${uiState.companies.size} total",
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                RemoteSearchBar(
                    query = query,
                    onQueryChange = { query = it },
                    placeholder = "Search Automattic, GitLab, Python, Open Source…",
                    testTag = "companies_search_input"
                )
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(focusFilters) { filter ->
                        FilterChip(
                            selected = selectedFilter == filter,
                            onClick = { selectedFilter = filter },
                            label = { Text(filter) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        )
                    }
                }
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(regionFilters) { region ->
                        FilterChip(
                            selected = selectedRegion == region,
                            onClick = { selectedRegion = region },
                            label = { Text(region) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        )
                    }
                }
            }
        }

        if (filtered.isEmpty()) {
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
                        Text("No companies match your filter", style = MaterialTheme.typography.titleMedium)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            "Try switching back to All Regions or clearing your search.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(filtered, key = { it.id }) { company ->
                RemoteCompanyCard(
                    company = company,
                    isFavorite = uiState.favoriteIds.contains(company.id),
                    onCardClick = { onOpenCompanyDetail(company.id) },
                    onToggleFavorite = { viewModel.toggleFavoriteCompany(company) },
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }
        }
    }
}
