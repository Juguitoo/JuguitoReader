package com.juguito.juguitoreader.ui.navigation

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.WindowInsetsSides
import com.juguito.juguitoreader.ui.common.components.wideWindow
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.juguito.juguitoreader.ui.stats.StreakViewModel
import com.juguito.juguitoreader.ui.stats.components.StreakDialog
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.juguito.juguitoreader.R
import com.juguito.juguitoreader.domain.enums.BookStatus
import com.juguito.juguitoreader.ui.about.AboutScreen
import com.juguito.juguitoreader.ui.book.add.AddBookScreen
import com.juguito.juguitoreader.ui.book.detail.BookDetailScreen
import com.juguito.juguitoreader.ui.changelog.ChangelogScreen
import com.juguito.juguitoreader.ui.changelog.WhatsNewDialog
import com.juguito.juguitoreader.ui.changelog.WhatsNewEvent
import com.juguito.juguitoreader.ui.changelog.WhatsNewUiState
import com.juguito.juguitoreader.ui.changelog.WhatsNewViewModel
import com.juguito.juguitoreader.ui.folder.FolderScreen
import com.juguito.juguitoreader.ui.home.HomeScreen
import com.juguito.juguitoreader.ui.library.LibraryScreen
import com.juguito.juguitoreader.ui.tbr.TbrScreen
import com.juguito.juguitoreader.ui.management.ManagementScreen
import com.juguito.juguitoreader.ui.onboarding.OnboardingEvent
import com.juguito.juguitoreader.ui.onboarding.OnboardingScreen
import com.juguito.juguitoreader.ui.onboarding.OnboardingUiState
import com.juguito.juguitoreader.ui.onboarding.OnboardingViewModel
import com.juguito.juguitoreader.ui.reader.ReaderScreen
import com.juguito.juguitoreader.ui.physicalsession.PhysicalReadingSessionScreen
import com.juguito.juguitoreader.ui.registry.RegistryScreen
import com.juguito.juguitoreader.ui.settings.SettingsScreen
import com.juguito.juguitoreader.ui.stats.StatsScreen
import kotlinx.coroutines.launch

@Composable
fun JuguitoApp(
    resumeBookId: Int? = null,
    streakViewModel: StreakViewModel = hiltViewModel(),
    whatsNewViewModel: WhatsNewViewModel = hiltViewModel(),
    onboardingViewModel: OnboardingViewModel = hiltViewModel()
) {
    val scope = rememberCoroutineScope()
    val navController = rememberNavController()

    val currentBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = currentBackStackEntry?.destination?.route
    val whatsNewState by whatsNewViewModel.uiState.collectAsState()
    val onboardingState by onboardingViewModel.uiState.collectAsState()
    val isOnboardingVisible = onboardingState is OnboardingUiState.Visible
    val isWhatsNewVisible = whatsNewState is WhatsNewUiState.Visible && !isOnboardingVisible
    val context = LocalContext.current
    val notificationPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }

    val growth by streakViewModel.uiState.collectAsStateWithLifecycle(minActiveState = Lifecycle.State.RESUMED)
    if (!isOnboardingVisible && !isWhatsNewVisible) {
        growth?.let { result ->
            StreakDialog(result) { streakViewModel.dismiss(result) }
        }
    }

    if (isWhatsNewVisible) {
        WhatsNewDialog(
            state = whatsNewState,
            onDismissRequest = { whatsNewViewModel.onEvent(WhatsNewEvent.OnDismiss) }
        )
    }

    val showTabs = shouldShowNavigationBar(currentRoute) &&
        WindowInsets.ime.getBottom(LocalDensity.current) == 0
    val rail = wideWindow()
    val navigation: @Composable () -> Unit = {
        JuguitoNavigationBar(
            currentRoute = currentRoute,
            onHomeClick = {
                scope.launch {
                    navController.navigateToTopLevel("home")
                }
            },
            onLibraryClick = {
                scope.launch {
                    navController.navigateToTopLevel("library")
                }
            },
            onTbrClick = { navController.navigateToTopLevel("tbr") },
            onRegistryClick = {
                scope.launch {
                    navController.navigateToTopLevel("registry")
                }
            },
            onStatsClick = {
                scope.launch {
                    navController.navigateToTopLevel("statistics")
                }
            }
        )
    }
    NavigationLayout(showTabs, rail, navigation) { contentModifier ->
        NavHost(
            modifier = contentModifier,
            navController = navController,
            startDestination = "home",
            enterTransition = { fadeIn(animationSpec = tween(300)) },
            exitTransition = { fadeOut(animationSpec = tween(300)) }
        ) {
            composable(route = "home") { backStackEntry ->
                val savedStateHandle = backStackEntry.savedStateHandle
                val snackbarMessage by savedStateHandle
                    .getStateFlow<Int?>("snackbar_result", null)
                    .collectAsState()

                HomeScreen(
                    snackbarMessage = snackbarMessage,
                    onClearSnackbarMessage = {
                        savedStateHandle.remove<Int>("snackbar_result")
                    },
                    onNavigateToAddBook = {
                        navController.navigate("add_book")
                    },
                    onNavigateToBookDetail = { bookId ->
                        navController.navigate("book_detail/$bookId")
                    },
                    onNavigateToReadBook = { bookId ->
                        navController.navigate("reader/$bookId")
                    },
                    onNavigateToPhysicalSession = { bookId ->
                        navController.navigate("physical_session/$bookId") { launchSingleTop = true }
                    },
                    onNavigateToSettings = {
                        navController.navigate("settings")
                    },
                    onViewActiveReadings = {
                        navController.navigate("library?status=${BookStatus.READING.name}")
                    },
                    onViewFavourites = {
                        navController.navigate("library?favourites=true")
                    },
                    onViewPending = {
                        navController.navigate("library?status=${BookStatus.PENDING.name}")
                    }
                )
            }

            composable(route = "add_book") {
                AddBookScreen(
                    onNavigateBack = { navController.popBackStack() },
                    onBookSavedSuccessfully = {
                        navController.popBackStack()
                    },
                    onNavigateToAddFolder = { navController.navigate("add_folder") }
                )
            }

            composable(route = "add_folder") {
                FolderScreen(
                    onNavigateBack = { navController.popBackStack() },
                    onFolderSavedSuccessfully = {
                        navController.previousBackStackEntry
                            ?.savedStateHandle
                            ?.set("snackbar_result", R.string.folder_created)
                        navController.popBackStack()
                    }
                )
            }

            composable(
                route = "edit_folder/{folderId}",
                arguments = listOf(navArgument("folderId") { type = NavType.IntType })
            ) {
                FolderScreen(
                    onNavigateBack = { navController.popBackStack() },
                    onFolderSavedSuccessfully = {
                        navController.previousBackStackEntry
                            ?.savedStateHandle
                            ?.set("snackbar_result", R.string.folder_updated)
                        navController.popBackStack()
                    }
                )
            }

            composable(route = "management") { backStackEntry ->
                val savedStateHandle = backStackEntry.savedStateHandle
                val snackbarMessage by savedStateHandle
                    .getStateFlow<Int?>("snackbar_result", null)
                    .collectAsState()

                ManagementScreen(
                    onNavigateBack = { navController.popBackStack() },
                    managementMessage = snackbarMessage,
                    onClearManagementMessage = {
                        savedStateHandle.remove<Int>("snackbar_result")
                    },
                    onNavigateToEditFolder = { folderId ->
                        navController.navigate("edit_folder/$folderId")
                    },
                    onNavigateToAddFolder = { navController.navigate("add_folder") }
                )
            }

            composable(
                route = "book_detail/{bookId}",
                arguments = listOf(navArgument("bookId") { type = NavType.IntType })
            ) { entry ->
                val refreshAfterSession by entry.savedStateHandle
                    .getStateFlow("physical_session_result", false)
                    .collectAsState()
                BookDetailScreen(
                    onNavigateBack = { navController.popBackStack() },
                    onNavigateToAddFolder = { navController.navigate("add_folder") },
                    onNavigateToReadBook = { bookId ->
                        navController.navigate("reader/$bookId")
                    },
                    onNavigateToPhysicalSession = { bookId ->
                        navController.navigate("physical_session/$bookId") { launchSingleTop = true }
                    },
                    refreshAfterSession = refreshAfterSession,
                    onSessionRefreshHandled = {
                        entry.savedStateHandle["physical_session_result"] = false
                    }
                )
            }

            composable(route = "registry") {
                RegistryScreen(
                    onNavigateBack = { navController.popBackStack() },
                    onNavigateToAddBook = {
                        navController.navigate("add_book")
                    },
                    onNavigateToBookDetail = { bookId ->
                        navController.navigate("book_detail/$bookId")
                    },
                    onNavigateToContentManager = {
                        navController.navigate("management")
                    }
                )
            }

            composable(route = "statistics") {
                StatsScreen(
                    onNavigateToBookDetail = { bookId ->
                        navController.navigate("book_detail/$bookId")
                    },
                    onNavigateToSettings = {
                        navController.navigate("settings")
                    },
                    onViewFinishedBooks = {
                        navController.navigate("library?status=${BookStatus.FINISHED.name}")
                    }
                )
            }

            composable(
                route = "library?favourites={favourites}&status={status}",
                arguments = listOf(
                    navArgument("favourites") {
                        type = NavType.BoolType
                        defaultValue = false
                    },
                    navArgument("status") {
                        type = NavType.StringType
                        nullable = true
                        defaultValue = null
                    }
                )
            ) {
                LibraryScreen(
                    onNavigateToContentManager = {
                        navController.navigate("management")
                    },
                    onNavigateToAddBook = {
                        navController.navigate("add_book")
                    },
                    onNavigateToReadBook = { bookId ->
                        navController.navigate("reader/$bookId")
                    },
                    onNavigateToBookDetail = { bookId ->
                        navController.navigate("book_detail/$bookId")
                    }
                )
            }

            composable(
                route = "reader/{bookId}",
                arguments = listOf(navArgument("bookId") { type = NavType.IntType })
            ) {
                ReaderScreen(
                    onNavigateBack = { navController.popBackStack() }
                )
            }

            composable(
                route = "physical_session/{bookId}",
                arguments = listOf(navArgument("bookId") { type = NavType.IntType })
            ) {
                PhysicalReadingSessionScreen(
                    onNavigateBack = {
                        val previous = navController.previousBackStackEntry
                        if (previous?.destination?.route == "book_detail/{bookId}") {
                            previous.savedStateHandle["physical_session_result"] = true
                        }
                        navController.popBackStack()
                    }
                )
            }

            composable(
                route = "settings"
            ) {
                SettingsScreen(
                    onNavigateBack = { navController.popBackStack() },
                    onNavigateToAbout = { navController.navigate("about") }
                )
            }

            composable(route = "tbr") {
                TbrScreen()
            }

            composable(route = "about") {
                AboutScreen(
                    onNavigateBack = { navController.popBackStack() },
                    onOpenChangelog = { navController.navigate("changelog") }
                )
            }

            composable(route = "changelog") {
                ChangelogScreen(
                    onNavigateBack = { navController.popBackStack() },
                )
            }
        }
    }

    LaunchedEffect(resumeBookId) {
        if (resumeBookId != null && navController.currentDestination?.route == "home") {
            navController.navigate("physical_session/$resumeBookId") { launchSingleTop = true }
        }
    }

    if (isOnboardingVisible) {
        OnboardingScreen(onFinished = {
            onboardingViewModel.onEvent(OnboardingEvent.OnFinished)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
            ) {
                notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        })
    }
}

@Composable
private fun NavigationLayout(
    showTabs: Boolean,
    rail: Boolean,
    navigation: @Composable () -> Unit,
    content: @Composable (Modifier) -> Unit
) {
    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = { if (showTabs && !rail) navigation() }
    ) { padding ->
        val edges = WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom
        Row(
            Modifier.padding(bottom = padding.calculateBottomPadding())
                .then(if (showTabs && rail) Modifier.windowInsetsPadding(WindowInsets.safeDrawing.only(edges)) else Modifier)
        ) {
            if (showTabs && rail) navigation()
            content(Modifier.weight(1f))
        }
    }
}
