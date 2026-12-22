package com.example.ui.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.ui.screens.AdminScreen
import com.example.ui.screens.DetailScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.PlayerScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.SearchScreen
import com.example.ui.screens.WatchlistScreen
import com.example.ui.theme.CinemaElevated
import com.example.ui.theme.CinemaOnyx
import com.example.ui.theme.CinemaVoid
import com.example.ui.theme.CrimsonPrimary
import com.example.ui.theme.InkMuted
import com.example.ui.theme.InkPrimary
import com.example.ui.viewmodel.BajadViewModel

object Routes {
    const val HOME = "home"
    const val SEARCH = "search"
    const val WATCHLIST = "watchlist"
    const val PROFILE = "profile"
    const val ADMIN = "admin"
    const val DETAIL = "detail/{mediaId}"
    const val PLAYER = "player/{mediaId}?episodeId={episodeId}"

    fun detail(mediaId: String) = "detail/$mediaId"
    fun player(mediaId: String, episodeId: String? = null) =
        if (episodeId.isNullOrBlank()) "player/$mediaId" else "player/$mediaId?episodeId=$episodeId"
}

private data class TopTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val topTabs = listOf(
    TopTab(Routes.HOME, "Home", Icons.Rounded.Home, Icons.Outlined.Home),
    TopTab(Routes.SEARCH, "Search", Icons.Rounded.Search, Icons.Outlined.Search),
    TopTab(Routes.WATCHLIST, "My List", Icons.Rounded.Bookmark, Icons.Outlined.BookmarkBorder),
    TopTab(Routes.PROFILE, "Profile", Icons.Rounded.Person, Icons.Outlined.Person)
)

@Composable
fun BajadFlixRoot(
    viewModel: BajadViewModel,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    val visibleMedia by viewModel.visibleMedia.collectAsStateWithLifecycle()
    val allMedia by viewModel.allMedia.collectAsStateWithLifecycle()
    val allEpisodes by viewModel.allEpisodes.collectAsStateWithLifecycle()
    val allSubtitles by viewModel.allSubtitles.collectAsStateWithLifecycle()
    val continueWatching by viewModel.continueWatching.collectAsStateWithLifecycle()
    val progressList by viewModel.progressList.collectAsStateWithLifecycle()
    val watchlistIds by viewModel.watchlistIds.collectAsStateWithLifecycle()
    val genres by viewModel.availableGenres.collectAsStateWithLifecycle()
    val homeGenre by viewModel.homeGenre.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val searchGenre by viewModel.searchGenre.collectAsStateWithLifecycle()
    val searchType by viewModel.searchType.collectAsStateWithLifecycle()
    val searchResults by viewModel.searchResults.collectAsStateWithLifecycle()
    val serverHealth by viewModel.serverHealth.collectAsStateWithLifecycle()
    val tmdbLive by viewModel.tmdbLive.collectAsStateWithLifecycle()
    val isTmdbLoading by viewModel.isTmdbLoading.collectAsStateWithLifecycle()
    val cloudError by viewModel.cloudError.collectAsStateWithLifecycle()
    val preferences by viewModel.preferences.collectAsStateWithLifecycle()
    val adminStats by viewModel.adminStats.collectAsStateWithLifecycle()
    val scanLogs by viewModel.scanLogs.collectAsStateWithLifecycle()
    val isScanning by viewModel.isScanning.collectAsStateWithLifecycle()
    val toastMessage by viewModel.toastMessage.collectAsStateWithLifecycle()
    val activePlayback by viewModel.activePlayback.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(toastMessage) {
        if (toastMessage != null) {
            snackbarHostState.showSnackbar(toastMessage!!)
            viewModel.clearToast()
        }
    }

    val showChrome = currentRoute in setOf(Routes.HOME, Routes.SEARCH, Routes.WATCHLIST, Routes.PROFILE)

    BoxWithConstraints(modifier = modifier.fillMaxSize().background(CinemaOnyx)) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            containerColor = CinemaOnyx,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            snackbarHost = {
                SnackbarHost(hostState = snackbarHostState) { data ->
                    Snackbar(
                        snackbarData = data,
                        containerColor = CinemaElevated,
                        contentColor = InkPrimary
                    )
                }
            },
            bottomBar = {
                if (showChrome && !useRail) {
                    NavigationBar(
                        containerColor = CinemaVoid.copy(alpha = 0.96f),
                        windowInsets = WindowInsets.navigationBars
                    ) {
                        topTabs.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = {
                                    if (!selected) {
                                        navController.navigate(tab.route) {
                                            popUpTo(Routes.HOME) { saveState = true }
                                            launchSingleTop = true
                                            restoreState = true
                                        }
                                    }
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = Color.White,
                                    selectedTextColor = InkPrimary,
                                    indicatorColor = CrimsonPrimary,
                                    unselectedIconColor = InkMuted,
                                    unselectedTextColor = InkMuted
                                ),
                                modifier = Modifier.testTag("nav_${tab.route}")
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
                    NavigationRail(containerColor = CinemaVoid) {
                        topTabs.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = {
                                    if (!selected) {
                                        navController.navigate(tab.route) {
                                            popUpTo(Routes.HOME) { saveState = true }
                                            launchSingleTop = true
                                            restoreState = true
                                        }
                                    }
                                },
                                icon = {
                                    Icon(
                                        if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        tab.label
                                    )
                                },
                                label = { Text(tab.label) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = Color.White,
                                    selectedTextColor = InkPrimary,
                                    indicatorColor = CrimsonPrimary,
                                    unselectedIconColor = InkMuted,
                                    unselectedTextColor = InkMuted
                                )
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                    NavHost(navController = navController, startDestination = Routes.HOME) {
                        composable(Routes.HOME) {
                            HomeScreen(
                                mediaItems = visibleMedia,
                                continueWatching = continueWatching,
                                progressList = progressList,
                                watchlistIds = watchlistIds,
                                genres = genres,
                                selectedGenre = homeGenre,
                                serverHealth = serverHealth,
                                tmdbLive = tmdbLive,
                                isTmdbLoading = isTmdbLoading,
                                onSelectGenre = viewModel::setHomeGenre,
                                onOpenDetail = { id -> navController.navigate(Routes.detail(id)) },
                                onPlayMedia = { media, epId ->
                                    val ep = epId?.let { target -> allEpisodes.firstOrNull { it.id == target } }
                                    viewModel.preparePlayback(media, ep)
                                    navController.navigate(Routes.player(media.id, epId))
                                },
                                onToggleWatchlist = viewModel::toggleWatchlist
                            )
                        }

                        composable(Routes.SEARCH) {
                            SearchScreen(
                                query = searchQuery,
                                selectedGenre = searchGenre,
                                selectedType = searchType,
                                genres = genres,
                                results = searchResults,
                                onQueryChange = viewModel::setSearchQuery,
                                onSelectGenre = viewModel::setSearchGenre,
                                onSelectType = viewModel::setSearchType,
                                onOpenDetail = { id -> navController.navigate(Routes.detail(id)) }
                            )
                        }

                        composable(Routes.WATCHLIST) {
                            val saved = remember(visibleMedia, watchlistIds) {
                                visibleMedia.filter { watchlistIds.contains(it.id) }
                            }
                            WatchlistScreen(
                                items = saved,
                                progressList = progressList,
                                onOpenDetail = { id -> navController.navigate(Routes.detail(id)) }
                            )
                        }

                        composable(Routes.PROFILE) {
                            ProfileScreen(
                                displayName = viewModel.currentUserName,
                                email = viewModel.currentUserEmail,
                                serverHealth = serverHealth,
                                preferences = preferences,
                                cloudError = cloudError,
                                onSignOut = onSignOut,
                                onConnectServer = viewModel::connectServer,
                                onScanLocalFolder = viewModel::scanLocalFolder,
                                onOpenAdmin = { navController.navigate(Routes.ADMIN) },
                                onSetSubtitleLang = viewModel::setPreferredSubtitleLang,
                                onSetAutoPlayNext = viewModel::setAutoPlayNext
                            )
                        }

                        composable(Routes.ADMIN) {
                            AdminScreen(
                                stats = adminStats,
                                mediaItems = allMedia,
                                scanLogs = scanLogs,
                                isScanning = isScanning,
                                onBack = { navController.popBackStack() },
                                onRescanLibrary = viewModel::triggerLibraryRescan,
                                onToggleVisibility = viewModel::toggleMediaVisibility,
                                onUpdateMetadata = viewModel::updateMetadata
                            )
                        }

                        composable(
                            route = Routes.DETAIL,
                            arguments = listOf(navArgument("mediaId") { type = NavType.StringType })
                        ) { entry ->
                            val mediaId = entry.arguments?.getString("mediaId").orEmpty()
                            val media = allMedia.firstOrNull { it.id == mediaId }
                            if (media != null) {
                                LaunchedEffect(media.id) {
                                    if (media.tmdbId != null) {
                                        viewModel.loadTmdbDetails(media)
                                    }
                                }
                                val episodes = remember(allEpisodes, media.id) { allEpisodes.filter { it.mediaId == media.id } }
                                val subtitles = remember(allSubtitles, media.id) { allSubtitles.filter { it.mediaId == media.id } }
                                val progress = progressList.firstOrNull { it.mediaId == media.id }
                                DetailScreen(
                                    media = media,
                                    episodes = episodes,
                                    subtitles = subtitles,
                                    progress = progress,
                                    inWatchlist = watchlistIds.contains(media.id),
                                    onBack = { navController.popBackStack() },
                                    onPlay = { ep, restart ->
                                        viewModel.preparePlayback(media, ep, forceRestart = restart)
                                        navController.navigate(Routes.player(media.id, ep?.id))
                                    },
                                    onToggleWatchlist = { viewModel.toggleWatchlist(media.id) }
                                )
                            }
                        }

                        composable(
                            route = Routes.PLAYER,
                            arguments = listOf(
                                navArgument("mediaId") { type = NavType.StringType },
                                navArgument("episodeId") { type = NavType.StringType; nullable = true; defaultValue = null }
                            )
                        ) { entry ->
                            val mediaId = entry.arguments?.getString("mediaId").orEmpty()
                            val epId = entry.arguments?.getString("episodeId")
                            val media = activePlayback?.media?.takeIf { it.id == mediaId }
                                ?: allMedia.firstOrNull { it.id == mediaId }
                            if (media != null) {
                                val episodes = remember(allEpisodes, media.id) { allEpisodes.filter { it.mediaId == media.id } }
                                val episode = epId?.let { target -> episodes.firstOrNull { it.id == target } }
                                val nextEpisode = if (episode != null) {
                                    val idx = episodes.indexOfFirst { it.id == episode.id }
                                    if (idx >= 0 && idx + 1 < episodes.size) episodes[idx + 1] else null
                                } else null
                                val subtitles = remember(allSubtitles, media.id) { allSubtitles.filter { it.mediaId == media.id } }
                                val startMs = activePlayback?.startPositionMs ?: 0L

                                PlayerScreen(
                                    media = media,
                                    episode = episode,
                                    nextEpisode = nextEpisode,
                                    subtitles = subtitles,
                                    startPositionMs = startMs,
                                    defaultSpeed = preferences.defaultPlaybackSpeed,
                                    preferredSubtitleLang = preferences.preferredSubtitleLang,
                                    onSaveProgress = { pos, dur -> viewModel.saveProgress(media.id, episode?.id, pos, dur) },
                                    onSelectNextEpisode = { next ->
                                        viewModel.preparePlayback(media, next, forceRestart = true)
                                        navController.navigate(Routes.player(media.id, next.id)) {
                                            popUpTo(Routes.PLAYER) { inclusive = true }
                                        }
                                    },
                                    onClose = { navController.popBackStack() }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
