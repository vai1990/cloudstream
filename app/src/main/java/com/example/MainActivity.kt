package com.example

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Extension
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.ui.StreamVaultViewModel
import com.example.ui.components.DirectStreamDialog
import com.example.ui.player.VideoPlayerScreen
import com.example.ui.screens.DetailScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.ProfileSelectScreen
import com.example.ui.screens.ReposAndSettingsScreen
import com.example.ui.screens.SearchScreen
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.StreamVaultTheme

private const val ROUTE_HOME = "home"
private const val ROUTE_SEARCH = "search"
private const val ROUTE_LIBRARY = "library"
private const val ROUTE_SOURCES = "sources"
private const val ROUTE_DETAIL = "detail/{mediaId}"
private const val ROUTE_PLAYER = "player"

private data class NavDestination(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val TopLevelDestinations = listOf(
    NavDestination(ROUTE_HOME, R.string.nav_home, Icons.Rounded.Home, Icons.Outlined.Home),
    NavDestination(ROUTE_SEARCH, R.string.nav_search, Icons.Rounded.Search, Icons.Outlined.Search),
    NavDestination(ROUTE_LIBRARY, R.string.nav_library, Icons.Rounded.Bookmark, Icons.Outlined.BookmarkBorder),
    NavDestination(ROUTE_SOURCES, R.string.nav_repos, Icons.Rounded.Extension, Icons.Outlined.Extension)
)

class MainActivity : ComponentActivity() {
    private val viewModel: StreamVaultViewModel by viewModels()
    private val pendingDeepLinkPlay = mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )
        processIntent(intent)

        setContent {
            StreamVaultTheme {
                StreamVaultApp(
                    viewModel = viewModel,
                    shouldLaunchPlayer = pendingDeepLinkPlay.value,
                    onConsumedDeepLinkPlay = { pendingDeepLinkPlay.value = false }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        processIntent(intent)
    }

    private fun processIntent(intent: Intent?) {
        val uri = intent?.data ?: return
        if (viewModel.handleIncomingUri(uri)) {
            pendingDeepLinkPlay.value = true
        }
    }
}

@Composable
private fun StreamVaultApp(
    viewModel: StreamVaultViewModel,
    shouldLaunchPlayer: Boolean,
    onConsumedDeepLinkPlay: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val activePlayback by viewModel.activePlayback.collectAsStateWithLifecycle()
    var showDirectStreamDialog by remember { mutableStateOf(false) }

    // Entry point: Local Profile Selection (AccountSelect equivalent) unless deep link jumps directly to player
    if (uiState.activeProfile == null && !shouldLaunchPlayer) {
        ProfileSelectScreen(
            profiles = uiState.profiles,
            onSelectProfile = viewModel::selectProfile,
            onCreateProfile = viewModel::createProfile,
            onDeleteProfile = viewModel::deleteProfile
        )
        return
    }

    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: ROUTE_HOME
    val showChrome = currentRoute in TopLevelDestinations.map { it.route }

    LaunchedEffect(shouldLaunchPlayer, activePlayback) {
        if (shouldLaunchPlayer && activePlayback != null) {
            onConsumedDeepLinkPlay()
            navController.navigate(ROUTE_PLAYER)
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 600.dp

        Row(modifier = Modifier.fillMaxSize()) {
            if (useNavRail && showChrome) {
                NavigationRail(
                    containerColor = ObsidianSurface,
                    modifier = Modifier.navigationBarsPadding()
                ) {
                    TopLevelDestinations.forEach { dest ->
                        val selected = currentRoute == dest.route
                        NavigationRailItem(
                            selected = selected,
                            onClick = {
                                navController.navigate(dest.route) {
                                    popUpTo(ROUTE_HOME) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = {
                                Icon(
                                    imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                    contentDescription = stringResource(dest.labelRes)
                                )
                            },
                            label = { Text(stringResource(dest.labelRes)) },
                            colors = NavigationRailItemDefaults.colors(
                                selectedIconColor = ElectricCyan,
                                selectedTextColor = ElectricCyan,
                                indicatorColor = ElectricCyan.copy(alpha = 0.16f)
                            ),
                            modifier = Modifier.testTag("nav_rail_${dest.route}")
                        )
                    }
                }
            }

            Scaffold(
                containerColor = ObsidianVoid,
                bottomBar = {
                    if (!useNavRail && showChrome) {
                        NavigationBar(
                            containerColor = ObsidianSurface,
                            tonalElevation = 0.dp
                        ) {
                            TopLevelDestinations.forEach { dest ->
                                val selected = currentRoute == dest.route
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = {
                                        navController.navigate(dest.route) {
                                            popUpTo(ROUTE_HOME) { saveState = true }
                                            launchSingleTop = true
                                            restoreState = true
                                        }
                                    },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                            contentDescription = stringResource(dest.labelRes)
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = stringResource(dest.labelRes),
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = ElectricCyan,
                                        selectedTextColor = ElectricCyan,
                                        indicatorColor = ElectricCyan.copy(alpha = 0.16f),
                                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                    ),
                                    modifier = Modifier.testTag("nav_bar_${dest.route}")
                                )
                            }
                        }
                    }
                },
                modifier = Modifier.weight(1f)
            ) { innerPadding ->
                Box(modifier = Modifier.fillMaxSize()) {
                    NavHost(
                        navController = navController,
                        startDestination = ROUTE_HOME
                    ) {
                        composable(ROUTE_HOME) {
                            HomeScreen(
                                uiState = uiState,
                                onOpenMediaDetail = { media ->
                                    navController.navigate("detail/${media.id}")
                                },
                                onQuickPlay = { media ->
                                    val ep = media.episodes.firstOrNull()
                                    if (viewModel.prepareMediaPlayback(media, ep) != null) {
                                        navController.navigate(ROUTE_PLAYER)
                                    }
                                },
                                onToggleBookmark = viewModel::toggleBookmark,
                                onResumeHistory = { entry ->
                                    viewModel.prepareHistoryResume(entry)
                                    navController.navigate(ROUTE_PLAYER)
                                },
                                onRemoveHistory = viewModel::removeHistoryItem,
                                onSelectProviderFilter = viewModel::setProviderFilter,
                                onOpenDirectStream = { showDirectStreamDialog = true },
                                onSwitchProfile = viewModel::switchProfile,
                                contentPadding = PaddingValues(bottom = innerPadding.calculateBottomPadding())
                            )
                        }

                        composable(ROUTE_SEARCH) {
                            SearchScreen(
                                uiState = uiState,
                                onQueryChange = viewModel::updateSearchQuery,
                                onSelectType = viewModel::setSearchTypeFilter,
                                onOpenMediaDetail = { media ->
                                    navController.navigate("detail/${media.id}")
                                },
                                contentPadding = PaddingValues(bottom = innerPadding.calculateBottomPadding())
                            )
                        }

                        composable(ROUTE_LIBRARY) {
                            LibraryScreen(
                                uiState = uiState,
                                onOpenMediaDetail = { media ->
                                    navController.navigate("detail/${media.id}")
                                },
                                onResumeHistory = { entry ->
                                    viewModel.prepareHistoryResume(entry)
                                    navController.navigate(ROUTE_PLAYER)
                                },
                                onRemoveHistory = viewModel::removeHistoryItem,
                                onClearHistory = viewModel::clearHistory,
                                contentPadding = PaddingValues(bottom = innerPadding.calculateBottomPadding())
                            )
                        }

                        composable(ROUTE_SOURCES) {
                            ReposAndSettingsScreen(
                                uiState = uiState,
                                onToggleProvider = viewModel::setProviderEnabled,
                                onAddRemoteRepo = viewModel::addRemoteJsonRepo,
                                onImportSampleRepo = viewModel::importSampleJsonRepo,
                                onDeleteCustomRepo = viewModel::deleteCustomRepo,
                                onSwitchProfile = viewModel::switchProfile,
                                onOpenDirectStream = { showDirectStreamDialog = true },
                                onSetDefaultSpeed = viewModel::setDefaultSpeed,
                                onSetAutoPlayNext = viewModel::setAutoPlayNext,
                                onSetDefaultResizeMode = viewModel::setDefaultResizeMode,
                                onSetSubtitlesEnabled = viewModel::setSubtitlesEnabled,
                                onDismissBanner = viewModel::clearStatusBanner,
                                contentPadding = PaddingValues(bottom = innerPadding.calculateBottomPadding())
                            )
                        }

                        composable(
                            route = ROUTE_DETAIL,
                            arguments = listOf(navArgument("mediaId") { type = NavType.StringType })
                        ) { entry ->
                            val mediaId = entry.arguments?.getString("mediaId")
                            val mediaItem = uiState.catalog.allItems.firstOrNull { it.id == mediaId }
                            if (mediaItem != null) {
                                val resumeEntry = uiState.watchHistory.firstOrNull { it.mediaId == mediaItem.id }
                                DetailScreen(
                                    item = mediaItem,
                                    isBookmarked = mediaItem.id in uiState.bookmarkedIds,
                                    resumeEntry = resumeEntry,
                                    onBack = { navController.popBackStack() },
                                    onToggleBookmark = { viewModel.toggleBookmark(mediaItem.id) },
                                    onPlayStream = { sourceIdx ->
                                        if (viewModel.prepareMediaPlayback(mediaItem, selectedSourceIndex = sourceIdx) != null) {
                                            navController.navigate(ROUTE_PLAYER)
                                        }
                                    },
                                    onPlayEpisode = { episode ->
                                        if (viewModel.prepareMediaPlayback(mediaItem, episode = episode) != null) {
                                            navController.navigate(ROUTE_PLAYER)
                                        }
                                    }
                                )
                            } else {
                                LaunchedEffect(Unit) { navController.popBackStack() }
                            }
                        }

                        composable(ROUTE_PLAYER) {
                            val req = activePlayback
                            if (req != null) {
                                val nextEpExists = remember(req.mediaId, req.episodeId, uiState.catalog.allItems) {
                                    val media = uiState.catalog.allItems.firstOrNull { it.id == req.mediaId }
                                    val idx = media?.episodes?.indexOfFirst { it.id == req.episodeId } ?: -1
                                    media != null && idx >= 0 && idx + 1 < media.episodes.size
                                }
                                VideoPlayerScreen(
                                    request = req,
                                    preferences = uiState.preferences,
                                    hasNextEpisode = nextEpExists,
                                    onPlayNextEpisode = {
                                        viewModel.findNextEpisode(req)
                                    },
                                    onSaveProgress = { source, pos, dur ->
                                        viewModel.savePlaybackProgress(req, source, pos, dur)
                                    },
                                    onBack = { navController.popBackStack() }
                                )
                            } else {
                                LaunchedEffect(Unit) { navController.popBackStack() }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showDirectStreamDialog) {
        DirectStreamDialog(
            onDismiss = { showDirectStreamDialog = false },
            onPlay = { title, url, subUrl ->
                showDirectStreamDialog = false
                viewModel.prepareDirectStream(title, url, subUrl)
                navController.navigate(ROUTE_PLAYER)
            }
        )
    }
}
