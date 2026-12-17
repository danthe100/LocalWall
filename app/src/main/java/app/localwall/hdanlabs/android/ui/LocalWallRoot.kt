package app.localwall.hdanlabs.android.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.localwall.hdanlabs.android.ui.screens.AlbumDetailScreen
import app.localwall.hdanlabs.android.ui.screens.AlbumsScreen
import app.localwall.hdanlabs.android.ui.screens.AppearanceScreen
import app.localwall.hdanlabs.android.ui.screens.BackupScreen
import app.localwall.hdanlabs.android.ui.screens.EffectsScreen
import app.localwall.hdanlabs.android.ui.screens.HomeScreen
import app.localwall.hdanlabs.android.ui.screens.SettingsScreen
import kotlinx.coroutines.flow.collectLatest

enum class AppTab(val label: String, val icon: ImageVector) {
    HOME("Inicio", Icons.Rounded.Home),
    ALBUMS("Álbumes", Icons.Rounded.PhotoLibrary),
    BACKUP("Copia", Icons.Rounded.Backup),
    SETTINGS("Ajustes", Icons.Rounded.Settings)
}

private const val SUB_APPEARANCE = "appearance"
private const val SUB_EFFECTS = "effects"

private fun tabFromRequest(request: String?): AppTab? = when (request) {
    "home" -> AppTab.HOME
    "albums" -> AppTab.ALBUMS
    "backup" -> AppTab.BACKUP
    "settings" -> AppTab.SETTINGS
    else -> null
}

@Composable
fun LocalWallRoot(
    vm: MainViewModel,
    tabRequest: String?,
    onTabRequestConsumed: () -> Unit
) {
    val busy by vm.busy.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        vm.messages.collectLatest { message ->
            snackbarHostState.showSnackbar(
                message = message,
                duration = SnackbarDuration.Short
            )
        }
    }

    var tab by rememberSaveable { mutableStateOf(tabFromRequest(tabRequest) ?: AppTab.HOME) }
    var detailAlbumId by rememberSaveable { mutableStateOf<String?>(null) }
    var subScreen by rememberSaveable { mutableStateOf<String?>(null) }

    LaunchedEffect(tabRequest) {
        val requested = tabFromRequest(tabRequest)
        if (requested != null) {
            tab = requested
            detailAlbumId = null
            subScreen = null
            onTabRequestConsumed()
        }
    }

    BackHandler(enabled = detailAlbumId != null || subScreen != null) {
        if (subScreen != null) {
            subScreen = null
        } else {
            detailAlbumId = null
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        bottomBar = {
            if (detailAlbumId == null && subScreen == null) {
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer
                ) {
                    AppTab.entries.forEach { item ->
                        NavigationBarItem(
                            selected = tab == item,
                            onClick = { tab = item },
                            icon = {
                                Icon(
                                    imageVector = item.icon,
                                    contentDescription = null
                                )
                            },
                            label = { Text(item.label) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                selectedTextColor = MaterialTheme.colorScheme.primary,
                                indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when {
                subScreen == SUB_APPEARANCE -> AppearanceScreen(
                    vm = vm,
                    onBack = { subScreen = null }
                )
                subScreen == SUB_EFFECTS -> EffectsScreen(
                    vm = vm,
                    onBack = { subScreen = null }
                )
                detailAlbumId != null -> AlbumDetailScreen(
                    vm = vm,
                    albumId = detailAlbumId.orEmpty(),
                    onBack = { detailAlbumId = null }
                )
                tab == AppTab.HOME -> HomeScreen(
                    vm = vm,
                    onOpenAlbums = { tab = AppTab.ALBUMS }
                )
                tab == AppTab.ALBUMS -> AlbumsScreen(
                    vm = vm,
                    onOpenAlbum = { detailAlbumId = it }
                )
                tab == AppTab.BACKUP -> BackupScreen(vm = vm)
                else -> SettingsScreen(
                    vm = vm,
                    onOpenAppearance = { subScreen = SUB_APPEARANCE },
                    onOpenEffects = { subScreen = SUB_EFFECTS }
                )
            }

            if (busy != null) {
                BusyOverlay(label = busy.orEmpty())
            }
        }
    }
}

@Composable
private fun BusyOverlay(label: String) {
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.45f))
            .clickable(
                interactionSource = interaction,
                indication = null,
                onClick = {}
            ),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            tonalElevation = 6.dp,
            shadowElevation = 8.dp
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 28.dp, vertical = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                CircularProgressIndicator(
                    color = MaterialTheme.colorScheme.primary,
                    strokeWidth = 4.dp
                )
                Spacer(Modifier.height(16.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}
