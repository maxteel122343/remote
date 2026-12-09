package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LibraryBooks
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Work
import androidx.compose.material.icons.outlined.Business
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LibraryBooks
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.WorkOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.data.model.ResourceCategory
import com.example.ui.RemoteHubViewModel
import com.example.ui.screens.CompaniesScreen
import com.example.ui.screens.CompanyDetailScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.JobDetailScreen
import com.example.ui.screens.JobsScreen
import com.example.ui.screens.NomadScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.ResourcesScreen
import com.example.ui.screens.SmartMatchScreen
import com.example.ui.theme.RemoteHubTheme
import java.net.URLDecoder
import java.net.URLEncoder

object NavRoutes {
    const val HOME = "home"
    const val JOBS = "jobs"
    const val COMPANIES = "companies"
    const val RESOURCES = "resources"
    const val PROFILE = "profile"
    const val NOMAD_HUB = "nomad_hub"
    const val SMART_MATCH = "smart_match"
    const val JOB_DETAIL = "job_detail/{jobId}"
    const val COMPANY_DETAIL = "company_detail/{companyId}"

    fun jobDetail(jobId: String): String =
        "job_detail/${URLEncoder.encode(jobId, "UTF-8")}"

    fun companyDetail(companyId: String): String =
        "company_detail/${URLEncoder.encode(companyId, "UTF-8")}"
}

private data class TopLevelDestination(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val app = application as RemoteHubApplication
        setContent {
            RemoteHubTheme {
                val viewModel: RemoteHubViewModel = viewModel(
                    factory = RemoteHubViewModel.Factory(app.repository)
                )
                RemoteHubAppShell(viewModel = viewModel)
            }
        }
    }
}

@Composable
fun RemoteHubAppShell(viewModel: RemoteHubViewModel) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    var resourceInitialCategory by rememberSaveable { mutableStateOf<String?>(null) }
    var profileInitialTab by rememberSaveable { mutableIntStateOf(0) }

    val topDestinations = listOf(
        TopLevelDestination(NavRoutes.HOME, "Home", Icons.Filled.Home, Icons.Outlined.Home),
        TopLevelDestination(NavRoutes.JOBS, "Jobs", Icons.Filled.Work, Icons.Outlined.WorkOutline),
        TopLevelDestination(NavRoutes.COMPANIES, "Companies", Icons.Filled.Business, Icons.Outlined.Business),
        TopLevelDestination(NavRoutes.RESOURCES, "Resources", Icons.Filled.LibraryBooks, Icons.Outlined.LibraryBooks),
        TopLevelDestination(NavRoutes.PROFILE, "Profile", Icons.Filled.Person, Icons.Outlined.Person)
    )

    val showChrome = currentRoute in topDestinations.map { it.route }

    fun navigateTopLevel(route: String) {
        navController.navigate(route) {
            popUpTo(NavRoutes.HOME) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 680.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            bottomBar = {
                if (showChrome && !useRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 2.dp
                    ) {
                        topDestinations.forEach { dest ->
                            val selected = currentRoute == dest.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = {
                                    if (dest.route == NavRoutes.RESOURCES) {
                                        resourceInitialCategory = null
                                    }
                                    if (dest.route == NavRoutes.PROFILE) {
                                        profileInitialTab = 0
                                    }
                                    navigateTopLevel(dest.route)
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = dest.label
                                    )
                                },
                                label = {
                                    Text(
                                        text = dest.label,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                modifier = Modifier.testTag("nav_${dest.route}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (showChrome && useRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        topDestinations.forEach { dest ->
                            val selected = currentRoute == dest.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTopLevel(dest.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = dest.label
                                    )
                                },
                                label = { Text(dest.label) }
                            )
                        }
                    }
                }

                NavHost(
                    navController = navController,
                    startDestination = NavRoutes.HOME,
                    modifier = Modifier
                        .weight(1f)
                        .widthIn(max = 920.dp)
                        .align(Alignment.Top)
                ) {
                    composable(NavRoutes.HOME) {
                        HomeScreen(
                            uiState = uiState,
                            viewModel = viewModel,
                            onOpenJobs = { navigateTopLevel(NavRoutes.JOBS) },
                            onOpenCompanies = { navigateTopLevel(NavRoutes.COMPANIES) },
                            onOpenResources = { cat ->
                                resourceInitialCategory = cat?.id
                                navigateTopLevel(NavRoutes.RESOURCES)
                            },
                            onOpenNomadHub = { navController.navigate(NavRoutes.NOMAD_HUB) },
                            onOpenSmartMatch = { navController.navigate(NavRoutes.SMART_MATCH) },
                            onOpenAlerts = {
                                profileInitialTab = 1
                                navigateTopLevel(NavRoutes.PROFILE)
                            },
                            onOpenJobDetail = { id -> navController.navigate(NavRoutes.jobDetail(id)) },
                            onOpenCompanyDetail = { id -> navController.navigate(NavRoutes.companyDetail(id)) }
                        )
                    }

                    composable(NavRoutes.JOBS) {
                        JobsScreen(
                            uiState = uiState,
                            viewModel = viewModel,
                            onOpenJobDetail = { id -> navController.navigate(NavRoutes.jobDetail(id)) },
                            onOpenJobBoards = {
                                resourceInitialCategory = ResourceCategory.JOB_BOARDS.id
                                navigateTopLevel(NavRoutes.RESOURCES)
                            }
                        )
                    }

                    composable(NavRoutes.COMPANIES) {
                        CompaniesScreen(
                            uiState = uiState,
                            viewModel = viewModel,
                            onOpenCompanyDetail = { id -> navController.navigate(NavRoutes.companyDetail(id)) }
                        )
                    }

                    composable(NavRoutes.RESOURCES) {
                        val cat = ResourceCategory.entries.firstOrNull { it.id == resourceInitialCategory }
                        ResourcesScreen(
                            uiState = uiState,
                            viewModel = viewModel,
                            initialCategory = cat,
                            onOpenNomadHub = { navController.navigate(NavRoutes.NOMAD_HUB) }
                        )
                    }

                    composable(NavRoutes.PROFILE) {
                        ProfileScreen(
                            uiState = uiState,
                            viewModel = viewModel,
                            initialTabIndex = profileInitialTab,
                            onOpenJobDetail = { id -> navController.navigate(NavRoutes.jobDetail(id)) },
                            onOpenSmartMatch = { navController.navigate(NavRoutes.SMART_MATCH) }
                        )
                    }

                    composable(NavRoutes.NOMAD_HUB) {
                        NomadScreen(
                            uiState = uiState,
                            viewModel = viewModel,
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable(NavRoutes.SMART_MATCH) {
                        SmartMatchScreen(
                            uiState = uiState,
                            viewModel = viewModel,
                            onBack = { navController.popBackStack() },
                            onOpenJobDetail = { id -> navController.navigate(NavRoutes.jobDetail(id)) },
                            onOpenCompanyDetail = { id -> navController.navigate(NavRoutes.companyDetail(id)) }
                        )
                    }

                    composable(
                        route = NavRoutes.JOB_DETAIL,
                        arguments = listOf(navArgument("jobId") { type = NavType.StringType })
                    ) { backStackEntry ->
                        val rawId = backStackEntry.arguments?.getString("jobId").orEmpty()
                        val jobId = URLDecoder.decode(rawId, "UTF-8")
                        JobDetailScreen(
                            jobId = jobId,
                            uiState = uiState,
                            viewModel = viewModel,
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable(
                        route = NavRoutes.COMPANY_DETAIL,
                        arguments = listOf(navArgument("companyId") { type = NavType.StringType })
                    ) { backStackEntry ->
                        val rawId = backStackEntry.arguments?.getString("companyId").orEmpty()
                        val companyId = URLDecoder.decode(rawId, "UTF-8")
                        CompanyDetailScreen(
                            companyId = companyId,
                            uiState = uiState,
                            viewModel = viewModel,
                            onBack = { navController.popBackStack() },
                            onOpenJobDetail = { id -> navController.navigate(NavRoutes.jobDetail(id)) }
                        )
                    }
                }
            }
        }
    }
}
