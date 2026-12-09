package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.data.model.NomadCity
import com.example.data.model.ResourceCategory
import com.example.ui.RemoteHubUiState
import com.example.ui.RemoteHubViewModel
import com.example.ui.components.CuratedResourceCard
import com.example.ui.components.StatusPill
import com.example.ui.components.openExternalUrl
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun NomadScreen(
    uiState: RemoteHubUiState,
    viewModel: RemoteHubViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    var maxBudget by rememberSaveable { mutableIntStateOf(4000) }
    var selectedLifestyle by rememberSaveable { mutableStateOf("All") }
    var selectedCityId by rememberSaveable { mutableStateOf(uiState.nomadCities.firstOrNull()?.id ?: "") }

    val lifestyleOptions = listOf("All", "Coliving", "Beach", "Surf", "$10k Grant", "Low Cost", "Tech Hub")

    val filteredCities = uiState.nomadCities.filter { city ->
        val matchesBudget = city.monthlyCostUsd <= maxBudget
        val matchesLifestyle = selectedLifestyle == "All" ||
            city.lifestyleTags.any { it.contains(selectedLifestyle, ignoreCase = true) }
        matchesBudget && matchesLifestyle
    }

    val activeCity = filteredCities.firstOrNull { it.id == selectedCityId } ?: filteredCities.firstOrNull()
    val housingResources = uiState.resourcesForCategory(ResourceCategory.HOUSING)
    val relocationResources = uiState.resourcesForCategory(ResourceCategory.RELOCATION)

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Digital Nomad Hub", style = MaterialTheme.typography.titleLarge) },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("nomad_back_button")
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
                .testTag("nomad_screen"),
            contentPadding = PaddingValues(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Interactive World Map Card
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Interactive Nomad Map",
                                style = MaterialTheme.typography.titleMedium
                            )
                            StatusPill(
                                text = "${filteredCities.size} hubs",
                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))

                        InteractiveNomadMap(
                            cities = filteredCities,
                            selectedCityId = activeCity?.id,
                            onSelectCity = { selectedCityId = it.id }
                        )

                        if (activeCity != null) {
                            Spacer(modifier = Modifier.height(12.dp))
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "${activeCity.city}, ${activeCity.country}",
                                            style = MaterialTheme.typography.titleMedium
                                        )
                                        StatusPill(
                                            text = "$${activeCity.monthlyCostUsd}/mo",
                                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = activeCity.highlight,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Default.Wifi, contentDescription = null, modifier = Modifier.size(15.dp), tint = MaterialTheme.colorScheme.primary)
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("${activeCity.wifiMbps} Mbps", style = MaterialTheme.typography.labelSmall)
                                        }
                                        Text("Safety ${activeCity.safetyScore}/100", style = MaterialTheme.typography.labelSmall)
                                        Text("Community ${activeCity.communityScore}/100", style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Budget & Lifestyle Filters
            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val budgets = listOf(1600 to "Under $1.6k", 2500 to "Under $2.5k", 4000 to "All Budgets")
                        items(budgets) { (limit, label) ->
                            FilterChip(
                                selected = maxBudget == limit,
                                onClick = { maxBudget = limit },
                                label = { Text(label) }
                            )
                        }
                    }
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(lifestyleOptions) { tag ->
                            FilterChip(
                                selected = selectedLifestyle == tag,
                                onClick = { selectedLifestyle = tag },
                                label = { Text(tag) }
                            )
                        }
                    }
                }
            }

            // Ranked Nomad Cities
            item {
                Text(
                    text = "Ranked Cities",
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }

            items(filteredCities, key = { it.id }) { city ->
                val isSelected = activeCity?.id == city.id
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .clip(MaterialTheme.shapes.medium)
                        .clickable { selectedCityId = city.id },
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.cardColors(
                        containerColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f) else MaterialTheme.colorScheme.surface
                    ),
                    border = BorderStroke(
                        width = if (isSelected) 1.5.dp else 1.dp,
                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                    )
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${city.city}, ${city.country}", style = MaterialTheme.typography.titleMedium)
                                Text(city.region, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.AttachMoney, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.secondary)
                                Text(
                                    text = "${city.monthlyCostUsd}/mo",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.secondary
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(city.highlight, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(modifier = Modifier.height(8.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            city.lifestyleTags.forEach { tag ->
                                StatusPill(
                                    text = tag,
                                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            // Relocation Grants from README.md
            item {
                Text(
                    text = "Relocation Incentives (${relocationResources.size})",
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }
            items(relocationResources, key = { it.id }) { res ->
                CuratedResourceCard(
                    resource = res,
                    isFavorite = uiState.favoriteIds.contains(res.id),
                    onOpenClick = { openExternalUrl(context, res.url) },
                    onToggleFavorite = { viewModel.toggleFavoriteResource(res) },
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }

            // Housing & Coliving from README.md
            item {
                Text(
                    text = "Coliving & Coworking Spaces (${housingResources.size})",
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }
            items(housingResources, key = { it.id }) { res ->
                CuratedResourceCard(
                    resource = res,
                    isFavorite = uiState.favoriteIds.contains(res.id),
                    onOpenClick = { openExternalUrl(context, res.url) },
                    onToggleFavorite = { viewModel.toggleFavoriteResource(res) },
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }
        }
    }
}

@Composable
private fun InteractiveNomadMap(
    cities: List<NomadCity>,
    selectedCityId: String?,
    onSelectCity: (NomadCity) -> Unit
) {
    val oceanColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
    val landColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.85f)
    val gridColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .height(190.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(oceanColor)
    ) {
        val widthPx = constraints.maxWidth.toFloat()
        val heightPx = constraints.maxHeight.toFloat()

        Canvas(modifier = Modifier.fillMaxSize()) {
            // Subtle lat/long grid
            for (i in 1..4) {
                val y = size.height * (i / 5f)
                drawLine(gridColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1.5f)
            }
            for (i in 1..5) {
                val x = size.width * (i / 6f)
                drawLine(gridColor, Offset(x, 0f), Offset(x, size.height), strokeWidth = 1.5f)
            }

            // Stylized simplified continents
            val northAmerica = Path().apply {
                moveTo(size.width * 0.10f, size.height * 0.22f)
                lineTo(size.width * 0.30f, size.height * 0.18f)
                lineTo(size.width * 0.32f, size.height * 0.38f)
                lineTo(size.width * 0.22f, size.height * 0.46f)
                lineTo(size.width * 0.14f, size.height * 0.36f)
                close()
            }
            val southAmerica = Path().apply {
                moveTo(size.width * 0.23f, size.height * 0.49f)
                lineTo(size.width * 0.34f, size.height * 0.56f)
                lineTo(size.width * 0.29f, size.height * 0.84f)
                lineTo(size.width * 0.23f, size.height * 0.72f)
                close()
            }
            val europeAfrica = Path().apply {
                moveTo(size.width * 0.42f, size.height * 0.20f)
                lineTo(size.width * 0.58f, size.height * 0.18f)
                lineTo(size.width * 0.56f, size.height * 0.39f)
                lineTo(size.width * 0.59f, size.height * 0.55f)
                lineTo(size.width * 0.52f, size.height * 0.80f)
                lineTo(size.width * 0.43f, size.height * 0.54f)
                close()
            }
            val asiaOceania = Path().apply {
                moveTo(size.width * 0.60f, size.height * 0.20f)
                lineTo(size.width * 0.88f, size.height * 0.24f)
                lineTo(size.width * 0.86f, size.height * 0.56f)
                lineTo(size.width * 0.72f, size.height * 0.66f)
                lineTo(size.width * 0.63f, size.height * 0.44f)
                close()
            }
            drawPath(northAmerica, landColor)
            drawPath(southAmerica, landColor)
            drawPath(europeAfrica, landColor)
            drawPath(asiaOceania, landColor)
        }

        cities.forEach { city ->
            val isSelected = city.id == selectedCityId
            val pinSize = if (isSelected) 34.dp else 26.dp
            val xPx = (city.mapXFraction * widthPx).roundToInt()
            val yPx = (city.mapYFraction * heightPx).roundToInt()

            Box(
                modifier = Modifier
                    .offset { IntOffset(x = (xPx - 36).coerceAtLeast(0), y = (yPx - 36).coerceAtLeast(0)) }
                    .size(48.dp)
                    .clip(CircleShape)
                    .clickable { onSelectCity(city) }
                    .testTag("map_pin_${city.id}"),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    modifier = Modifier.size(pinSize),
                    shape = CircleShape,
                    color = if (isSelected) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary,
                    contentColor = Color.White,
                    shadowElevation = if (isSelected) 4.dp else 1.dp
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.LocationOn,
                            contentDescription = "${city.city}, ${city.country}",
                            modifier = Modifier.size(if (isSelected) 20.dp else 15.dp)
                        )
                    }
                }
            }
        }
    }
}
