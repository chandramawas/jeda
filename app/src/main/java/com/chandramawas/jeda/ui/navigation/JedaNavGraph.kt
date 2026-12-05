package com.chandramawas.jeda.ui.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.chandramawas.jeda.ui.apps.TargetAppsScreen
import com.chandramawas.jeda.ui.dashboard.DashboardScreen
import com.chandramawas.jeda.ui.onboarding.OnboardingScreen
import com.chandramawas.jeda.ui.research.ResearchDemoScreen
import com.chandramawas.jeda.ui.settings.SettingsScreen

object JedaRoutes {
    const val ONBOARDING = "onboarding"
    const val DASHBOARD = "dashboard"
    const val TARGET_APPS = "target_apps"
    const val SETTINGS = "settings"
    const val RESEARCH_DEMO = "research_demo"
}

@Composable
fun JedaNavGraph(
    startDestination: String,
    onCompleteOnboarding: () -> Unit,
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination

    val topLevelRoutes = listOf(
        Triple(JedaRoutes.DASHBOARD, "Dashboard", Icons.Default.Home),
        Triple(JedaRoutes.TARGET_APPS, "Aplikasi", Icons.Default.Apps),
        Triple(JedaRoutes.SETTINGS, "Pengaturan", Icons.Default.Settings),
    )

    val showBottomBar = topLevelRoutes.any { (route, _, _) ->
        currentDestination?.route == route
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            if (showBottomBar) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                ) {
                    topLevelRoutes.forEach { (route, label, icon) ->
                        val selected = currentDestination?.hierarchy?.any { it.route == route } == true
                        NavigationBarItem(
                            selected = selected,
                            onClick = {
                                navController.navigate(route) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.primary,
                                selectedTextColor = MaterialTheme.colorScheme.primary,
                                indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            ),
                            icon = { Icon(imageVector = icon, contentDescription = label) },
                            label = { Text(label) },
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = startDestination,
            modifier = Modifier.padding(innerPadding),
        ) {
            composable(JedaRoutes.ONBOARDING) {
                OnboardingScreen(
                    onFinished = {
                        onCompleteOnboarding()
                        navController.navigate(JedaRoutes.DASHBOARD) {
                            popUpTo(JedaRoutes.ONBOARDING) { inclusive = true }
                        }
                    }
                )
            }
            composable(JedaRoutes.DASHBOARD) {
                DashboardScreen()
            }
            composable(JedaRoutes.TARGET_APPS) {
                TargetAppsScreen()
            }
            composable(JedaRoutes.SETTINGS) {
                SettingsScreen(
                    onOpenResearchMenu = { navController.navigate(JedaRoutes.RESEARCH_DEMO) },
                    onOpenOnboarding = { navController.navigate(JedaRoutes.ONBOARDING) },
                )
            }
            composable(JedaRoutes.RESEARCH_DEMO) {
                ResearchDemoScreen(
                    onBack = { navController.popBackStack() },
                )
            }
        }
    }
}
