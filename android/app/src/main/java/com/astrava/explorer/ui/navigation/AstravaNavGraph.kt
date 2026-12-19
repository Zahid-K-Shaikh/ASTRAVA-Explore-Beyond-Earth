package com.astrava.explorer.ui.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.astrava.explorer.ui.components.AstravaBottomNavBar
import com.astrava.explorer.ui.screens.ai.AiAssistantScreen
import com.astrava.explorer.ui.screens.ar.ArSkyExplorerScreen
import com.astrava.explorer.ui.screens.auth.AuthScreen
import com.astrava.explorer.ui.screens.details.ObjectDetailsScreen
import com.astrava.explorer.ui.screens.discover.SearchDiscoverScreen
import com.astrava.explorer.ui.screens.favorites.FavoritesScreen
import com.astrava.explorer.ui.screens.home.HomeScreen
import com.astrava.explorer.ui.screens.onboarding.OnboardingScreen
import com.astrava.explorer.ui.screens.permissions.PermissionsScreen
import com.astrava.explorer.ui.screens.profile.ProfileScreen
import com.astrava.explorer.ui.screens.settings.SettingsScreen
import com.astrava.explorer.ui.screens.solar.SolarSystemScreen
import com.astrava.explorer.ui.screens.space3d.SpaceExplorer3DScreen
import com.astrava.explorer.ui.screens.splash.SplashScreen

@Composable
fun AstravaNavGraph() {
    val navController = rememberNavController()
    val backStack by navController.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route ?: Routes.SPLASH

    val tabsWithBottomBar = setOf(Routes.HOME, Routes.DISCOVER, Routes.FAVORITES, Routes.PROFILE)

    Box(modifier = Modifier.fillMaxSize()) {
        NavHost(navController = navController, startDestination = Routes.SPLASH) {
            composable(Routes.SPLASH) {
                SplashScreen(
                    onBegin = {
                        navController.navigate(Routes.ONBOARDING) {
                            popUpTo(Routes.SPLASH) { inclusive = true }
                        }
                    },
                )
            }
            composable(Routes.ONBOARDING) {
                OnboardingScreen(
                    onFinish = {
                        navController.navigate(Routes.AUTH) {
                            popUpTo(Routes.ONBOARDING) { inclusive = true }
                        }
                    },
                )
            }
            composable(Routes.AUTH) {
                AuthScreen(
                    onSuccess = {
                        navController.navigate(Routes.PERMISSIONS) {
                            popUpTo(Routes.AUTH) { inclusive = true }
                        }
                    },
                )
            }
            composable(Routes.PERMISSIONS) {
                PermissionsScreen(
                    onContinue = {
                        navController.navigate(Routes.HOME) {
                            popUpTo(Routes.PERMISSIONS) { inclusive = true }
                        }
                    },
                )
            }
            composable(Routes.HOME) {
                HomeScreen(
                    onOpenAr = { navController.navigate(Routes.AR_EXPLORER) },
                    onOpen3D = { navController.navigate(Routes.SPACE_3D) },
                    onOpenSolarSystem = { navController.navigate(Routes.SOLAR_SYSTEM) },
                    onOpenDiscover = { navController.navigate(Routes.DISCOVER) },
                    onOpenAi = { navController.navigate(Routes.AI_ASSISTANT) },
                    onOpenProfile = { navController.navigate(Routes.PROFILE) },
                    onOpenDetails = { id -> navController.navigate(Routes.objectDetails(id)) },
                )
            }
            composable(Routes.AR_EXPLORER) {
                ArSkyExplorerScreen(
                    onBack = { navController.popBackStack() },
                    onOpenDetails = { id -> navController.navigate(Routes.objectDetails(id)) },
                    onOpenSearch = { navController.navigate(Routes.DISCOVER) },
                    onOpen3D = { navController.navigate(Routes.SPACE_3D) },
                    onOpenAi = { navController.navigate(Routes.AI_ASSISTANT) },
                )
            }
            composable(Routes.SPACE_3D) {
                SpaceExplorer3DScreen(
                    onBack = { navController.popBackStack() },
                    onInspectObject = { id -> navController.navigate(Routes.objectDetails(id)) },
                )
            }
            composable(Routes.SOLAR_SYSTEM) {
                SolarSystemScreen(
                    onBack = { navController.popBackStack() },
                    onOpen3D = { navController.navigate(Routes.SPACE_3D) },
                    onOpenPlanet = { id -> navController.navigate(Routes.objectDetails(id)) },
                )
            }
            composable(
                route = Routes.OBJECT_DETAILS,
                arguments = listOf(navArgument("objectId") { type = NavType.StringType }),
            ) {
                ObjectDetailsScreen(
                    onBack = { navController.popBackStack() },
                    onExplore3D = { navController.navigate(Routes.SPACE_3D) },
                    onAskAi = { id -> navController.navigate(Routes.aiWithContext(id)) },
                )
            }
            composable(
                route = Routes.AI_WITH_QUERY,
                arguments = listOf(navArgument("context") { type = NavType.StringType; nullable = true; defaultValue = null }),
            ) {
                AiAssistantScreen(onBack = { navController.popBackStack() })
            }
            composable(Routes.DISCOVER) {
                SearchDiscoverScreen(onOpenDetails = { id -> navController.navigate(Routes.objectDetails(id)) })
            }
            composable(Routes.FAVORITES) {
                FavoritesScreen(onOpenDetails = { id -> navController.navigate(Routes.objectDetails(id)) })
            }
            composable(Routes.PROFILE) {
                ProfileScreen(
                    onOpenSettings = { navController.navigate(Routes.SETTINGS) },
                    onOpenFavorites = { navController.navigate(Routes.FAVORITES) },
                    onOpenAi = { navController.navigate(Routes.AI_ASSISTANT) },
                    onSignOutOrSignIn = {
                        navController.navigate(Routes.AUTH) {
                            popUpTo(Routes.HOME) { inclusive = true }
                        }
                    },
                )
            }
            composable(Routes.SETTINGS) {
                SettingsScreen(
                    onBack = { navController.popBackStack() },
                    onOpenPermissions = { navController.navigate(Routes.PERMISSIONS) },
                )
            }
        }

        if (currentRoute in tabsWithBottomBar) {
            Box(modifier = Modifier.align(Alignment.BottomCenter)) {
                AstravaBottomNavBar(
                    currentRoute = currentRoute,
                    onNavigate = { route ->
                        navController.navigate(route) {
                            if (route != Routes.AR_EXPLORER) {
                                popUpTo(Routes.HOME) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }
                    },
                )
            }
        }
    }
}
