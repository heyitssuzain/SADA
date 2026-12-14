package com.sada.audio.ui

import android.net.Uri
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.sada.audio.SadaApplication
import com.sada.audio.ui.components.BrandMark
import com.sada.audio.ui.components.Hairline
import com.sada.audio.ui.components.MiniPlayer
import com.sada.audio.ui.components.SadaIcons
import com.sada.audio.ui.components.ThinProgress
import com.sada.audio.ui.screens.AudioPreferencesScreen
import com.sada.audio.ui.screens.CategoryScreen
import com.sada.audio.ui.screens.ChannelProfileScreen
import com.sada.audio.ui.screens.ChannelsScreen
import com.sada.audio.ui.screens.CreatorScreen
import com.sada.audio.ui.screens.ExploreScreen
import com.sada.audio.ui.screens.HomeScreen
import com.sada.audio.ui.screens.InfoScreen
import com.sada.audio.ui.screens.LibraryScreen
import com.sada.audio.ui.screens.NowPlayingScreen
import com.sada.audio.ui.screens.PlaylistScreen
import com.sada.audio.ui.screens.SearchScreen
import com.sada.audio.ui.screens.SettingsScreen
import com.sada.audio.ui.theme.Ink
import com.sada.audio.ui.theme.Ivory
import com.sada.audio.ui.theme.IvoryDim
import com.sada.audio.ui.theme.LocalReducedMotion
import com.sada.audio.ui.theme.Muted
import com.sada.audio.ui.theme.Olive
import com.sada.audio.ui.theme.Surface
import com.sada.audio.ui.theme.SurfaceHigh
import com.sada.audio.ui.theme.rememberSystemAnimationsDisabled
import kotlinx.coroutines.launch

private data class RootDestination(
    val route: String,
    val label: String,
    val icon: ImageVector
)

private val rootDestinations = listOf(
    RootDestination("home", "Home", SadaIcons.Home),
    RootDestination("channels", "Channels", SadaIcons.Explore),
    RootDestination("search", "Search", SadaIcons.Search),
    RootDestination("library", "Library", SadaIcons.Library),
    RootDestination("settings", "Settings", SadaIcons.Settings)
)

private val rootRoutes = rootDestinations.map { it.route }.toSet()

@Composable
fun SadaApp() {
    val app = SadaApplication.from(LocalContext.current)
    val ready by app.registryRepository.ready.collectAsStateWithLifecycle(false)
    val reducedPreference by app.preferences.isReducedMotion.collectAsStateWithLifecycle(false)
    val systemReduced = rememberSystemAnimationsDisabled()
    val reduced = reducedPreference || systemReduced

    CompositionLocalProvider(LocalReducedMotion provides reduced) {
        Surface(modifier = Modifier.fillMaxSize(), color = Ink) {
            if (ready) {
                SadaRoot(reduced = reduced)
            } else {
                RegistrySplash(reduced = reduced)
            }
        }
    }
}

@Composable
private fun RegistrySplash(reduced: Boolean) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Ink),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            BrandMark(size = 54.dp, tint = Olive)
            Spacer(Modifier.height(22.dp))
            Text(
                text = "SADA",
                style = MaterialTheme.typography.displayMedium,
                color = Ivory,
                letterSpacing = 8.sp
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "AN AUDIO SPACE FOR THE SOUL",
                style = MaterialTheme.typography.labelSmall,
                color = Muted
            )
            Spacer(Modifier.height(34.dp))
            if (reduced) {
                Hairline(modifier = Modifier.width(120.dp))
            } else {
                ThinProgress(modifier = Modifier.width(150.dp))
            }
            Spacer(Modifier.height(14.dp))
            Text(
                text = "Opening Islamic audio discovery",
                style = MaterialTheme.typography.bodySmall,
                color = IvoryDim
            )
        }
    }
}

@Composable
private fun SadaRoot(reduced: Boolean) {
    val app = SadaApplication.from(LocalContext.current)
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val playback by app.playerManager.playbackState.collectAsStateWithLifecycle()

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    val showMessage: (String) -> Unit = { message ->
        scope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(
                message = message,
                withDismissAction = false,
                duration = SnackbarDuration.Short
            )
        }
    }

    val openRoot: (String) -> Unit = { route ->
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    val openPlayer: () -> Unit = {
        if (currentRoute != "player") navController.navigate("player")
    }

    val openInfo: (String) -> Unit = { kind ->
        navController.navigate("info/$kind")
    }

    Scaffold(
        containerColor = Ink,
        snackbarHost = {
            SnackbarHost(hostState = snackbarHostState) { data ->
                Snackbar(
                    snackbarData = data,
                    containerColor = SurfaceHigh,
                    contentColor = Ivory,
                    actionColor = Olive
                )
            }
        },
        bottomBar = {
            if (currentRoute != "player") {
                Column(Modifier.navigationBarsPadding()) {
                    val showMini = playback.currentTrack != null
                    if (showMini) {
                        MiniPlayer(
                            state = playback,
                            category = playback.currentTrack?.let { app.gateway.categoryOf(it) },
                            onOpen = openPlayer,
                            onToggle = { app.playerManager.togglePlayPause() },
                            onNext = { app.playerManager.playNext() }
                        )
                    }
                    if (currentRoute != null && currentRoute in rootRoutes) {
                        SadaBottomBar(
                            currentRoute = currentRoute,
                            onSelect = openRoot
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        val enter: EnterTransition = if (reduced) EnterTransition.None else fadeIn(tween(220))
        val exit: ExitTransition = if (reduced) ExitTransition.None else fadeOut(tween(140))

        // The Now Playing surface is the one full-bleed destination: it draws behind the
        // transparent system bars and applies its own safe-area padding to controls.
        val contentModifier = if (currentRoute == "player") {
            Modifier.fillMaxSize()
        } else {
            Modifier.fillMaxSize().padding(innerPadding)
        }

        NavHost(
            navController = navController,
            startDestination = "home",
            modifier = contentModifier,
            enterTransition = { enter },
            exitTransition = { exit },
            popEnterTransition = { enter },
            popExitTransition = { exit }
        ) {
            composable("home") {
                HomeScreen(
                    onOpenPlayer = openPlayer,
                    onCategory = { navController.navigate("category/${it.key}") },
                    onCreator = { navController.navigate("creator/${Uri.encode(it)}") },
                    onChannel = { navController.navigate("channel/${Uri.encode(it)}") },
                    onSearch = { openRoot("search") },
                    onOpenPolicy = { openInfo("policy") },
                    onPreferences = { navController.navigate("preferences") },
                    onMessage = showMessage
                )
            }

            composable("channels") {
                ChannelsScreen(
                    onOpenChannel = { navController.navigate("channel/${Uri.encode(it)}") },
                    onPreferences = { navController.navigate("preferences") },
                    onExplore = { navController.navigate("explore") },
                    onMessage = showMessage
                )
            }

            composable("preferences") {
                AudioPreferencesScreen(
                    onBack = { navController.popBackStack() },
                    onOpenChannel = { navController.navigate("channel/${Uri.encode(it)}") },
                    onMessage = showMessage
                )
            }

            composable("channel/{id}") { entry ->
                ChannelProfileScreen(
                    channelId = Uri.decode(entry.arguments?.getString("id").orEmpty()),
                    onBack = { navController.popBackStack() },
                    onOpenPlayer = openPlayer,
                    onMessage = showMessage
                )
            }

            // Legacy Explore surface kept reachable from the Channels header: categories,
            // language lanes, registry picks and voices still work as before.
            composable("explore") {
                ExploreScreen(
                    onCategory = { navController.navigate("category/${it.key}") },
                    onCreator = { navController.navigate("creator/${Uri.encode(it)}") },
                    onSearch = { openRoot("search") },
                    onOpenPolicy = { openInfo("policy") },
                    onBack = { navController.popBackStack() }
                )
            }

            composable("search") {
                SearchScreen(
                    onOpenPlayer = openPlayer,
                    onExplore = { openRoot("channels") },
                    onCreator = { navController.navigate("creator/${Uri.encode(it)}") },
                    onChannel = { navController.navigate("channel/${Uri.encode(it)}") },
                    onOpenPolicy = { openInfo("policy") },
                    onMessage = showMessage
                )
            }

            composable("library") {
                LibraryScreen(
                    onOpenPlayer = openPlayer,
                    onPlaylist = { navController.navigate("playlist/$it") },
                    onCreator = { navController.navigate("creator/${Uri.encode(it)}") },
                    onSettings = { openRoot("settings") },
                    onMessage = showMessage
                )
            }

            composable("settings") {
                SettingsScreen(
                    onOpenPlayer = openPlayer,
                    onOpenLibrary = { openRoot("library") },
                    onOpenPreferences = { navController.navigate("preferences") },
                    onOpenPolicy = { openInfo("policy") },
                    onOpenPrivacy = { openInfo("privacy") },
                    onOpenSources = { openInfo("sources") },
                    onOpenAbout = { openInfo("about") },
                    onMessage = showMessage
                )
            }

            composable("player") {
                NowPlayingScreen(
                    onBack = { navController.popBackStack() },
                    onCreator = { navController.navigate("creator/${Uri.encode(it)}") },
                    onMessage = showMessage
                )
            }

            composable("category/{key}") { entry ->
                CategoryScreen(
                    categoryKey = entry.arguments?.getString("key").orEmpty(),
                    onBack = { navController.popBackStack() },
                    onOpenPlayer = openPlayer,
                    onCreator = { navController.navigate("creator/${Uri.encode(it)}") },
                    onOpenPolicy = { openInfo("policy") },
                    onMessage = showMessage
                )
            }

            composable("playlist/{id}") { entry ->
                PlaylistScreen(
                    playlistId = entry.arguments?.getString("id").orEmpty(),
                    onBack = { navController.popBackStack() },
                    onOpenPlayer = openPlayer,
                    onExplore = { openRoot("channels") },
                    onCreator = { navController.navigate("creator/${Uri.encode(it)}") },
                    onMessage = showMessage
                )
            }

            composable("creator/{name}") { entry ->
                val raw = entry.arguments?.getString("name").orEmpty()
                CreatorScreen(
                    creatorName = Uri.decode(raw),
                    onBack = { navController.popBackStack() },
                    onOpenPlayer = openPlayer,
                    onOpenPolicy = { openInfo("policy") },
                    onMessage = showMessage
                )
            }

            composable("info/{kind}") { entry ->
                InfoScreen(
                    kind = entry.arguments?.getString("kind").orEmpty(),
                    onBack = { navController.popBackStack() },
                    onOpenInfo = { openInfo(it) }
                )
            }
        }
    }
}

@Composable
private fun SadaBottomBar(
    currentRoute: String?,
    onSelect: (String) -> Unit
) {
    Column(Modifier.background(Surface)) {
        Hairline()
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 7.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            rootDestinations.forEach { destination ->
                val selected = currentRoute == destination.route
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onSelect(destination.route) }
                        .padding(vertical = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        destination.icon,
                        contentDescription = destination.label,
                        tint = if (selected) Olive else Muted,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = destination.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (selected) Olive else Muted,
                        maxLines = 1
                    )
                    Spacer(Modifier.height(3.dp))
                    Box(
                        Modifier
                            .width(14.dp)
                            .height(1.5.dp)
                            .background(if (selected) Olive else Color.Transparent)
                    )
                }
            }
        }
    }
}
