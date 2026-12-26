package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.FolderSpecial
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Brush
import androidx.compose.material.icons.outlined.Campaign
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.FolderSpecial
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.R
import com.example.data.ArabicVoicePlayer
import com.example.data.LocalGuestRepository
import com.example.data.MulhimRepository
import com.example.data.MulhimStore
import com.example.data.MusicTrackPlayer
import com.example.ui.screens.BrandLibraryScreen
import com.example.ui.screens.CampaignLabScreen
import com.example.ui.screens.StrategistChatScreen
import com.example.ui.screens.StudioHomeScreen
import com.example.ui.screens.VisualStudioScreen
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

private data class NavTab(
    val index: Int,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
)

private val MULHIM_TABS = listOf(
    NavTab(0, "الاستوديو", Icons.Filled.AutoAwesome, Icons.Outlined.AutoAwesome, "nav_studio"),
    NavTab(1, "المصنع", Icons.Filled.Campaign, Icons.Outlined.Campaign, "nav_lab"),
    NavTab(2, "الوسائط", Icons.Filled.Brush, Icons.Outlined.Brush, "nav_visual"),
    NavTab(3, "المستشار", Icons.Filled.ChatBubble, Icons.Outlined.ChatBubbleOutline, "nav_chat"),
    NavTab(4, "براندي", Icons.Filled.FolderSpecial, Icons.Outlined.FolderSpecial, "nav_library"),
)

@Composable
fun MulhimApp() {
    val context = LocalContext.current
    val prefs = remember(context) {
        context.applicationContext.getSharedPreferences("mulhim_prefs", android.content.Context.MODE_PRIVATE)
    }
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    var guestMode by remember { mutableStateOf(prefs.getBoolean("guest_mode_enabled", false)) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
            if (auth.currentUser != null && guestMode) {
                guestMode = false
                prefs.edit().putBoolean("guest_mode_enabled", false).apply()
            }
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    when {
        user != null -> {
            key(user.uid) {
                AuthenticatedMulhimStudio(
                    scopeKey = user.uid,
                    isGuest = false,
                    userName = user.displayName,
                    userEmail = user.email,
                    onExitGuest = {},
                )
            }
        }
        guestMode -> {
            key("guest_local") {
                AuthenticatedMulhimStudio(
                    scopeKey = "guest_local",
                    isGuest = true,
                    userName = "ضيف ملهم",
                    userEmail = null,
                    onExitGuest = {
                        guestMode = false
                        prefs.edit().putBoolean("guest_mode_enabled", false).apply()
                    },
                )
            }
        }
        else -> {
            AuthScreen(
                onAuthSuccess = { currentUser = Firebase.auth.currentUser },
                onContinueAsGuest = {
                    guestMode = true
                    prefs.edit().putBoolean("guest_mode_enabled", true).apply()
                },
            )
        }
    }
}

@Composable
private fun AuthenticatedMulhimStudio(
    scopeKey: String,
    isGuest: Boolean,
    userName: String?,
    userEmail: String?,
    onExitGuest: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val voicePlayer = remember(context) { ArabicVoicePlayer(context) }
    val musicPlayer = remember(context) { MusicTrackPlayer(context) }
    val snackbarHostState = remember { SnackbarHostState() }

    DisposableEffect(voicePlayer, musicPlayer) {
        onDispose {
            voicePlayer.release()
            musicPlayer.release()
        }
    }

    val viewModel: MulhimViewModel = viewModel(
        key = scopeKey,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val store: MulhimStore = if (isGuest) {
                    LocalGuestRepository(app)
                } else {
                    val databaseId = app.getString(R.string.firestore_database_id)
                    val db = FirebaseFirestore.getInstance(databaseId)
                    MulhimRepository(db = db, userId = scopeKey)
                }
                MulhimViewModel(
                    store = store,
                    isGuest = isGuest,
                )
            }
        }
    )

    val selectedTab by viewModel.selectedTab.collectAsStateWithLifecycle()
    val brandsState by viewModel.brandsState.collectAsStateWithLifecycle()
    val assetsState by viewModel.assetsState.collectAsStateWithLifecycle()

    LaunchedEffect(viewModel) {
        viewModel.toastMessage.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    // Back press on secondary tabs returns smoothly to Studio home
    BackHandler(enabled = selectedTab != 0) {
        viewModel.openTab(0)
    }

    val cs = MaterialTheme.colorScheme

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            containerColor = cs.background,
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        containerColor = cs.surface,
                        windowInsets = WindowInsets.navigationBars,
                    ) {
                        MULHIM_TABS.forEach { tab ->
                            NavigationBarItem(
                                selected = selectedTab == tab.index,
                                onClick = { viewModel.openTab(tab.index) },
                                icon = {
                                    Icon(
                                        imageVector = if (selectedTab == tab.index) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label,
                                    )
                                },
                                label = { Text(tab.label, style = MaterialTheme.typography.labelSmall) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = cs.primary,
                                    selectedTextColor = cs.primary,
                                    indicatorColor = cs.primaryContainer,
                                    unselectedIconColor = cs.onSurfaceVariant,
                                    unselectedTextColor = cs.onSurfaceVariant,
                                ),
                                modifier = Modifier.testTag(tab.testTag),
                            )
                        }
                    }
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (useRail) {
                    NavigationRail(
                        containerColor = cs.surface,
                        modifier = Modifier
                            .fillMaxHeight()
                            .windowInsetsPadding(WindowInsets.navigationBars),
                    ) {
                        MULHIM_TABS.forEach { tab ->
                            NavigationRailItem(
                                selected = selectedTab == tab.index,
                                onClick = { viewModel.openTab(tab.index) },
                                icon = {
                                    Icon(
                                        imageVector = if (selectedTab == tab.index) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label,
                                    )
                                },
                                label = { Text(tab.label) },
                                modifier = Modifier.testTag(tab.testTag),
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    when (selectedTab) {
                        0 -> StudioHomeScreen(
                            viewModel = viewModel,
                            brandsState = brandsState,
                            assetsState = assetsState,
                            userName = userName,
                        )
                        1 -> CampaignLabScreen(
                            viewModel = viewModel,
                            voicePlayer = voicePlayer,
                        )
                        2 -> VisualStudioScreen(
                            viewModel = viewModel,
                            musicPlayer = musicPlayer,
                        )
                        3 -> StrategistChatScreen(
                            viewModel = viewModel,
                            voicePlayer = voicePlayer,
                        )
                        4 -> BrandLibraryScreen(
                            viewModel = viewModel,
                            brandsState = brandsState,
                            assetsState = assetsState,
                            userEmail = userEmail,
                            userName = userName,
                            isGuest = isGuest,
                            onGoogleSignIn = {
                                onGoogleSignInClicked(
                                    context = context,
                                    credentialManager = credentialManager,
                                    onAuthSuccess = {
                                        viewModel.openTab(4)
                                    },
                                    onAuthError = { msg ->
                                        scope.launch { snackbarHostState.showSnackbar(msg) }
                                    },
                                    scope = scope,
                                )
                            },
                            onSignOut = {
                                voicePlayer.stop()
                                musicPlayer.stop()
                                if (isGuest) onExitGuest() else signOutUser(credentialManager, scope)
                            },
                        )
                    }
                }
            }
        }
    }
}
