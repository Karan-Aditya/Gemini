package com.example

import android.content.Context
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.attemptAutoSignIn
import com.example.auth.signOut
import com.example.data.FairMatchRepository
import com.example.data.PreferencesUpdateInput
import com.example.data.UiState
import com.example.ui.FairMatchViewModel
import com.example.ui.components.MatchCelebrationDialog
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.ChatScreen
import com.example.ui.screens.DiscoverScreen
import com.example.ui.screens.IncomingLikesScreen
import com.example.ui.screens.MatchesScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.ProfileAndSettingsScreen
import com.example.ui.theme.FairMatchTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

const val ROUTE_DISCOVER = "discover"
const val ROUTE_LIKES = "likes"
const val ROUTE_MATCHES = "matches"
const val ROUTE_PROFILE = "profile"

private data class NavTab(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val NAV_TABS = listOf(
    NavTab(ROUTE_DISCOVER, R.string.nav_discover, Icons.Filled.Explore, Icons.Outlined.Explore),
    NavTab(ROUTE_LIKES, R.string.nav_likes, Icons.Filled.Favorite, Icons.Outlined.FavoriteBorder),
    NavTab(ROUTE_MATCHES, R.string.nav_matches, Icons.Filled.ChatBubble, Icons.Outlined.ChatBubbleOutline),
    NavTab(ROUTE_PROFILE, R.string.nav_profile, Icons.Filled.Person, Icons.Outlined.Person)
)

internal fun FirebaseAuth.authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
    val listener = FirebaseAuth.AuthStateListener { auth ->
        trySend(auth.currentUser)
    }
    addAuthStateListener(listener)
    awaitClose { removeAuthStateListener(listener) }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Block in-app screenshots and screen recording across all screens
        window.setFlags(
            WindowManager.LayoutParams.FLAG_SECURE,
            WindowManager.LayoutParams.FLAG_SECURE
        )
        enableEdgeToEdge()
        setContent {
            val context = LocalContext.current
            val systemDark = isSystemInDarkTheme()
            val prefs = remember(context) {
                context.getSharedPreferences("fairmatch_prefs", Context.MODE_PRIVATE)
            }
            var isDarkMode by remember {
                mutableStateOf(
                    if (prefs.contains("dark_mode")) {
                        prefs.getBoolean("dark_mode", false)
                    } else {
                        systemDark
                    }
                )
            }
            val onToggleDarkMode: (Boolean) -> Unit = { enabled ->
                isDarkMode = enabled
                prefs.edit().putBoolean("dark_mode", enabled).apply()
            }

            val view = LocalView.current
            if (!view.isInEditMode) {
                SideEffect {
                    val controller = WindowCompat.getInsetsController(window, view)
                    controller.isAppearanceLightStatusBars = !isDarkMode
                    controller.isAppearanceLightNavigationBars = !isDarkMode
                }
            }

            FairMatchTheme(darkTheme = isDarkMode) {
                FairMatchAppRoot(
                    isDarkMode = isDarkMode,
                    onToggleDarkMode = onToggleDarkMode
                )
            }
        }
    }
}

@Composable
fun FairMatchAppRoot(
    isDarkMode: Boolean = false,
    onToggleDarkMode: (Boolean) -> Unit = {},
    auth: FirebaseAuth = Firebase.auth
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
    var autoSignInChecked by remember { mutableStateOf(auth.currentUser != null) }

    LaunchedEffect(Unit) {
        if (auth.currentUser == null) {
            attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = { autoSignInChecked = true },
                onUnauthenticated = { autoSignInChecked = true },
                scope = scope
            )
        } else {
            autoSignInChecked = true
        }
    }

    val user = currentUser
    if (user == null) {
        if (!autoSignInChecked) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
        } else {
            AuthScreen(
                onAuthSuccess = { },
                isDarkMode = isDarkMode,
                onToggleDarkMode = onToggleDarkMode
            )
        }
    } else {
        key(user.uid) {
            AuthenticatedFairMatchShell(
                currentUserId = user.uid,
                userEmail = user.email.orEmpty(),
                userDisplayName = user.displayName.orEmpty(),
                isDarkMode = isDarkMode,
                onToggleDarkMode = onToggleDarkMode,
                onSignOut = {
                    signOut(credentialManager = credentialManager, scope = scope)
                }
            )
        }
    }
}

@Composable
private fun AuthenticatedFairMatchShell(
    currentUserId: String,
    userEmail: String,
    userDisplayName: String,
    isDarkMode: Boolean,
    onToggleDarkMode: (Boolean) -> Unit,
    onSignOut: () -> Unit
) {
    val viewModel: FairMatchViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                FairMatchViewModel(FairMatchRepository(db), currentUserId)
            }
        }
    )

    val sessionState by viewModel.sessionState.collectAsStateWithLifecycle()
    val discoveryState by viewModel.discoveryState.collectAsStateWithLifecycle()
    val incomingLikesState by viewModel.incomingLikesState.collectAsStateWithLifecycle()
    val matchesState by viewModel.matchesState.collectAsStateWithLifecycle()
    val isSaving by viewModel.isSaving.collectAsStateWithLifecycle()
    val actionMessage by viewModel.actionMessage.collectAsStateWithLifecycle()
    val matchCelebration by viewModel.matchCelebration.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(actionMessage) {
        val msg = actionMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearActionMessage()
        }
    }

    var currentTab by rememberSaveable { mutableStateOf(ROUTE_DISCOVER) }
    var activeChatMatchId by rememberSaveable { mutableStateOf<String?>(null) }

    when (val session = sessionState) {
        is UiState.Loading -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
        }
        is UiState.Error -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = session.message,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.error
                )
            }
        }
        is UiState.Success -> {
            val sessionData = session.data
            if (!sessionData.isOnboardingComplete) {
                OnboardingScreen(
                    email = userEmail,
                    initialDisplayName = userDisplayName,
                    isSaving = isSaving,
                    onSignOut = onSignOut,
                    onComplete = { birthYear, name, gender, city, lat, lon, bio, photos, intention, interests, lifestyle, personality, comm, minAge, maxAge, dist, prefGenders ->
                        viewModel.completeOnboarding(
                            email = userEmail,
                            birthYear = birthYear,
                            displayName = name,
                            gender = gender,
                            city = city,
                            latitude = lat,
                            longitude = lon,
                            bio = bio,
                            photos = photos,
                            intention = intention,
                            interests = interests,
                            lifestyle = lifestyle,
                            personality = personality,
                            communication = comm,
                            preferredAgeMin = minAge,
                            preferredAgeMax = maxAge,
                            preferredDistanceKm = dist,
                            preferredGenders = prefGenders
                        )
                    }
                )
            } else {
                val activeMatches = (matchesState as? UiState.Success)?.data.orEmpty()
                val activeChatMatch = activeChatMatchId?.let { id ->
                    activeMatches.firstOrNull { it.id == id }
                }
                val activeLikesCount = (incomingLikesState as? UiState.Success)?.data?.activeInbox?.size ?: 0

                if (activeChatMatch != null) {
                    val chatMessagesState by viewModel.observeChatMessages(activeChatMatch.id)
                        .collectAsStateWithLifecycle(initialValue = UiState.Loading)

                    ChatScreen(
                        currentUserId = currentUserId,
                        match = activeChatMatch,
                        messagesState = chatMessagesState,
                        onBack = { activeChatMatchId = null },
                        onSendMessage = { text -> viewModel.sendMessage(activeChatMatch, text) },
                        onUnmatch = {
                            viewModel.unmatch(activeChatMatch.id) {
                                activeChatMatchId = null
                            }
                        },
                        onBlock = { reason ->
                            viewModel.blockUser(
                                targetUserId = activeChatMatch.partnerId(currentUserId),
                                reason = reason,
                                activeMatchId = activeChatMatch.id
                            ) {
                                activeChatMatchId = null
                            }
                        },
                        onReport = { reason, details ->
                            viewModel.reportUser(
                                targetUserId = activeChatMatch.partnerId(currentUserId),
                                reason = reason,
                                details = details
                            )
                        }
                    )
                } else {
                    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                        val useRail = maxWidth >= 600.dp

                        Scaffold(
                            modifier = Modifier.fillMaxSize(),
                            contentWindowInsets = WindowInsets.safeDrawing,
                            snackbarHost = { SnackbarHost(snackbarHostState) },
                            bottomBar = {
                                if (!useRail) {
                                    NavigationBar(windowInsets = WindowInsets.navigationBars) {
                                        NAV_TABS.forEach { tab ->
                                            val selected = currentTab == tab.route
                                            val label = stringResource(tab.labelRes)
                                            NavigationBarItem(
                                                selected = selected,
                                                onClick = { currentTab = tab.route },
                                                icon = {
                                                    TabIconWithBadge(
                                                        tab = tab,
                                                        selected = selected,
                                                        likesBadgeCount = activeLikesCount,
                                                        contentDescription = label
                                                    )
                                                },
                                                label = { Text(label) },
                                                modifier = Modifier.testTag("nav_tab_${tab.route}")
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
                                if (useRail) {
                                    NavigationRail {
                                        NAV_TABS.forEach { tab ->
                                            val selected = currentTab == tab.route
                                            val label = stringResource(tab.labelRes)
                                            NavigationRailItem(
                                                selected = selected,
                                                onClick = { currentTab = tab.route },
                                                icon = {
                                                    TabIconWithBadge(
                                                        tab = tab,
                                                        selected = selected,
                                                        likesBadgeCount = activeLikesCount,
                                                        contentDescription = label
                                                    )
                                                },
                                                label = { Text(label) },
                                                modifier = Modifier.testTag("nav_rail_${tab.route}")
                                            )
                                        }
                                    }
                                }

                                Box(modifier = Modifier.weight(1f)) {
                                    when (currentTab) {
                                        ROUTE_DISCOVER -> DiscoverScreen(
                                            state = discoveryState,
                                            onDecision = viewModel::onDiscoverDecision,
                                            onImpression = viewModel::recordCandidateImpression,
                                            onResumeDiscovery = {
                                                val u = sessionData.privateUser!!
                                                val p = sessionData.profile!!
                                                viewModel.updatePreferencesAndPrivacy(
                                                    input = PreferencesUpdateInput(
                                                        discoveryPaused = false,
                                                        incognitoMode = u.incognitoMode,
                                                        hideName = u.hideName,
                                                        autoBestPhoto = u.autoBestPhoto,
                                                        showExactCity = u.showExactCity,
                                                        showLifestyleDetails = u.showLifestyleDetails,
                                                        travelCity = u.travelCity,
                                                        city = p.city,
                                                        latitude = p.latitude,
                                                        longitude = p.longitude,
                                                        preferredAgeMin = u.preferredAgeMin.toInt(),
                                                        preferredAgeMax = u.preferredAgeMax.toInt(),
                                                        preferredDistanceKm = u.preferredDistanceKm.toInt(),
                                                        preferredGenders = u.preferredGenders
                                                    ),
                                                    feedbackMessage = "Discovery resumed"
                                                )
                                            },
                                            onResetPasses = viewModel::resetPasses,
                                            onToggleWalkthrough = viewModel::toggleWalkthroughPreview,
                                            onOpenSettings = { currentTab = ROUTE_PROFILE },
                                            onReportUser = { uid, reason, details ->
                                                viewModel.reportUser(uid, reason, details)
                                            }
                                        )
                                        ROUTE_LIKES -> IncomingLikesScreen(
                                            state = incomingLikesState,
                                            onRespond = viewModel::respondToIncomingLike
                                        )
                                        ROUTE_MATCHES -> MatchesScreen(
                                            currentUserId = currentUserId,
                                            state = matchesState,
                                            onOpenChat = { match -> activeChatMatchId = match.id }
                                        )
                                        ROUTE_PROFILE -> ProfileAndSettingsScreen(
                                            privateUser = sessionData.privateUser!!,
                                            profile = sessionData.profile!!,
                                            isSaving = isSaving,
                                            isDarkMode = isDarkMode,
                                            onToggleDarkMode = onToggleDarkMode,
                                            onUpdateProfile = viewModel::updateMyProfile,
                                            onSavePreferences = viewModel::updatePreferencesAndPrivacy,
                                            onResetPasses = viewModel::resetPasses,
                                            onSignOut = onSignOut,
                                            onDeleteAccount = { viewModel.deleteAccountAndSignOut(onSignOut) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    matchCelebration?.let { outcome ->
        MatchCelebrationDialog(
            outcome = outcome,
            onOpenChat = { matchId ->
                viewModel.dismissMatchCelebration()
                currentTab = ROUTE_MATCHES
                activeChatMatchId = matchId
            },
            onDismiss = { viewModel.dismissMatchCelebration() }
        )
    }
}

@Composable
private fun TabIconWithBadge(
    tab: NavTab,
    selected: Boolean,
    likesBadgeCount: Int,
    contentDescription: String
) {
    val iconVector = if (selected) tab.selectedIcon else tab.unselectedIcon
    if (tab.route == ROUTE_LIKES && likesBadgeCount > 0) {
        BadgedBox(
            badge = {
                Badge {
                    Text(text = likesBadgeCount.coerceAtMost(20).toString())
                }
            }
        ) {
            Icon(imageVector = iconVector, contentDescription = contentDescription)
        }
    } else {
        Icon(imageVector = iconVector, contentDescription = contentDescription)
    }
}
