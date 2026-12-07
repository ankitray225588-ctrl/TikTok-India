package com.example.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.data.firebase.FirebasePublishRepository
import com.example.data.firebase.attemptAutoSignIn
import com.example.data.firebase.authStateFlow
import com.example.data.firebase.signOutWithCredentialManager
import com.example.model.MainNavDestination
import com.example.ui.components.TikTokIndiaBottomBar
import com.example.ui.components.TikTokIndiaNavRail
import com.example.ui.screens.auth.AuthFlowScreen
import com.example.ui.screens.create.CreateScreen
import com.example.ui.screens.explore.ExploreScreen
import com.example.ui.screens.home.HomeFeedScreen
import com.example.ui.screens.inbox.InboxScreen
import com.example.ui.screens.profile.ProfileScreen
import com.example.ui.screens.splash.SplashScreen
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.TextPrimary
import com.example.viewmodel.TikTokIndiaViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.auth

@Composable
fun TikTokIndiaApp() {
    val context = LocalContext.current
    val appContext = context.applicationContext
    val factory = remember(appContext) {
        viewModelFactory {
            initializer {
                TikTokIndiaViewModel(
                    cloudPublishRepository = FirebasePublishRepository(appContext)
                )
            }
        }
    }
    val viewModel: TikTokIndiaViewModel = viewModel(factory = factory)
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val firebaseUser by remember { Firebase.auth.authStateFlow() }
        .collectAsStateWithLifecycle(initialValue = Firebase.auth.currentUser)

    LaunchedEffect(Unit) {
        attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            scope = scope,
            onAuthSuccess = { user -> viewModel.onFirebaseUserChanged(user) },
            onUnauthenticated = {}
        )
    }

    LaunchedEffect(firebaseUser?.uid) {
        if (firebaseUser != null) {
            viewModel.onFirebaseUserChanged(firebaseUser)
        }
    }

    LaunchedEffect(state.snackbarMessage) {
        val message = state.snackbarMessage
        if (message != null) {
            snackbarHostState.showSnackbar(message)
            viewModel.clearSnackbar()
        }
    }

    when {
        state.showSplash -> {
            SplashScreen(onFinished = { viewModel.dismissSplash() })
        }
        !state.isAuthenticated -> {
            AuthFlowScreen(
                screenState = state.authScreenState,
                authMode = state.authMode,
                feedback = state.authFeedback,
                phoneAuthState = state.phoneAuthState,
                onSelectScreenState = viewModel::setAuthScreenState,
                onSelectAuthMode = viewModel::setAuthMode,
                onPhoneInputChanged = viewModel::updatePhoneDigits,
                onSendPhoneOtp = { activity -> viewModel.sendPhoneOtp(activity, isResend = false) },
                onOtpCodeChanged = viewModel::updateOtpCode,
                onVerifyPhoneOtp = viewModel::verifyPhoneOtp,
                onResendPhoneOtp = { activity -> viewModel.sendPhoneOtp(activity, isResend = true) },
                onBackFromOtp = viewModel::backFromOtpVerification,
                onSignInEmail = viewModel::signInWithEmail,
                onFirebaseGoogleSuccess = viewModel::onFirebaseUserChanged,
                onFirebaseGoogleError = viewModel::onGoogleAuthError,
                onCreateAccount = viewModel::createAccount,
                onSendPasswordReset = viewModel::sendPasswordReset,
                onContinueAsGuest = viewModel::continueAsGuest
            )
        }
        else -> {
            val navController = rememberNavController()
            val unreadInboxCount = remember(state.notifications, state.chatThreads) {
                state.notifications.count { it.isUnread } + state.chatThreads.sumOf { it.unreadCount }
            }

            LaunchedEffect(state.currentNav) {
                val targetRoute = state.currentNav.route
                if (navController.currentDestination?.route != targetRoute) {
                    navController.navigate(targetRoute) {
                        popUpTo(MainNavDestination.HOME.route) { saveState = true }
                        launchSingleTop = true
                        restoreState = true
                    }
                }
            }

            val onSelectTab: (MainNavDestination) -> Unit = { dest ->
                viewModel.selectMainNav(dest)
            }

            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val useNavRail = maxWidth >= 600.dp

                Scaffold(
                    containerColor = ObsidianBlack,
                    contentWindowInsets = WindowInsets(0, 0, 0, 0),
                    snackbarHost = {
                        SnackbarHost(hostState = snackbarHostState) { data ->
                            Snackbar(
                                snackbarData = data,
                                containerColor = ObsidianElevated,
                                contentColor = TextPrimary,
                                actionColor = NeonCyan
                            )
                        }
                    },
                    bottomBar = {
                        if (!useNavRail) {
                            TikTokIndiaBottomBar(
                                currentDestination = state.currentNav,
                                unreadInboxCount = unreadInboxCount,
                                onSelect = onSelectTab
                            )
                        }
                    }
                ) { innerPadding ->
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        if (useNavRail) {
                            TikTokIndiaNavRail(
                                currentDestination = state.currentNav,
                                unreadInboxCount = unreadInboxCount,
                                onSelect = onSelectTab
                            )
                        }

                        Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                            NavHost(
                                navController = navController,
                                startDestination = MainNavDestination.HOME.route
                            ) {
                                composable(MainNavDestination.HOME.route) {
                                    HomeFeedScreen(
                                        reels = state.reels,
                                        creators = state.creators,
                                        selectedTab = state.selectedFeedTab,
                                        focusedReelId = state.focusedReelId,
                                        isScreenActive = state.currentNav == MainNavDestination.HOME,
                                        isSoundEnabled = state.isSoundEnabled,
                                        onToggleSound = viewModel::toggleSoundEnabled,
                                        onEnableSound = { viewModel.setSoundEnabled(true) },
                                        onSelectTab = viewModel::selectFeedTab,
                                        onClearFocusedReel = viewModel::clearFocusedReel,
                                        onToggleLike = viewModel::toggleLikeReel,
                                        onToggleSave = viewModel::toggleSaveReel,
                                        onToggleFollow = viewModel::toggleFollowCreator,
                                        onAddComment = viewModel::addComment,
                                        onToggleCommentLike = viewModel::toggleCommentLike,
                                        onShareReel = viewModel::recordShare,
                                        onDuetReel = viewModel::openDuetWithReel,
                                        onMessageFriend = viewModel::openChatWithCreator,
                                        onSearchClick = { viewModel.selectMainNav(MainNavDestination.EXPLORE) },
                                        onHashtagClick = { tag ->
                                            viewModel.setExploreSearchQuery(tag)
                                            viewModel.selectMainNav(MainNavDestination.EXPLORE)
                                        }
                                    )
                                }

                                composable(MainNavDestination.EXPLORE.route) {
                                    ExploreScreen(
                                        reels = state.reels,
                                        creators = state.creators,
                                        categories = state.categories,
                                        selectedCategory = state.selectedExploreCategory,
                                        searchQuery = state.exploreSearchQuery,
                                        onSearchQueryChange = viewModel::setExploreSearchQuery,
                                        onSelectCategory = viewModel::setExploreCategory,
                                        onToggleFollowCreator = viewModel::toggleFollowCreator,
                                        onOpenReel = viewModel::openReelInHomeFeed,
                                        onOpenFriends = viewModel::openFriendsFeed
                                    )
                                }

                                composable(MainNavDestination.CREATE.route) {
                                    CreateScreen(
                                        draft = state.createDraft,
                                        flowStep = state.createFlowStep,
                                        coverFramePaths = state.coverFramePaths,
                                        uploadState = state.uploadState,
                                        firebaseUser = firebaseUser,
                                        onSetFlowStep = viewModel::setCreateFlowStep,
                                        onUpdateFilter = viewModel::updateDraftFilter,
                                        onUpdateSound = viewModel::updateDraftSound,
                                        onUpdateSpeed = viewModel::updateDraftSpeed,
                                        onUpdateTimer = viewModel::updateDraftTimer,
                                        onUpdateRecordedSeconds = viewModel::updateDraftRecordedSeconds,
                                        onVideoRecorded = viewModel::onVideoRecorded,
                                        onPickedMediaUri = viewModel::setPickedMediaUri,
                                        onVideoMetadataProbed = viewModel::setProbedVideoMetadata,
                                        onUpdateTrimRange = viewModel::updateTrimRange,
                                        onSelectCoverFrame = viewModel::selectCoverFrame,
                                        onPickCustomCoverUri = viewModel::setCustomCoverUri,
                                        onRemoveVideo = viewModel::removeSelectedVideo,
                                        onUpdateCaption = viewModel::updateDraftCaption,
                                        onAddHashtag = viewModel::addDraftHashtag,
                                        onRemoveHashtag = viewModel::removeDraftHashtag,
                                        onUpdatePrivacy = viewModel::updateDraftPrivacy,
                                        onToggleComments = viewModel::toggleDraftComments,
                                        onToggleDuet = viewModel::toggleDraftDuet,
                                        onGoogleSignInSuccess = viewModel::onFirebaseUserChanged,
                                        onGoogleSignInError = viewModel::onGoogleAuthError,
                                        onSaveDraft = viewModel::saveDraftPrototype,
                                        onPostToCloud = { viewModel.publishReelToCloud(context) },
                                        onDismissUploadState = viewModel::dismissUploadState,
                                        onCloseToHome = { viewModel.selectMainNav(MainNavDestination.HOME) }
                                    )
                                }

                                composable(MainNavDestination.INBOX.route) {
                                    InboxScreen(
                                        selectedTab = state.inboxTab,
                                        notificationFilter = state.notificationFilter,
                                        notifications = state.notifications,
                                        chatThreads = state.chatThreads,
                                        activeChatThreadId = state.activeChatThreadId,
                                        onSelectTab = viewModel::selectInboxTab,
                                        onSelectNotificationFilter = viewModel::selectNotificationFilter,
                                        onMarkAllRead = viewModel::markAllNotificationsRead,
                                        onOpenReel = viewModel::openReelInHomeFeed,
                                        onOpenChatThread = viewModel::openChatThread,
                                        onSendMessage = viewModel::sendChatMessage,
                                        onOpenFriends = viewModel::openFriendsFeed
                                    )
                                }

                                composable(MainNavDestination.PROFILE.route) {
                                    ProfileScreen(
                                        userProfile = state.userProfile,
                                        allReels = state.reels,
                                        selectedTab = state.profileTab,
                                        onSelectTab = viewModel::selectProfileTab,
                                        onUpdateProfilePhoto = viewModel::updateProfilePhoto,
                                        onUpdateProfile = viewModel::updateProfile,
                                        onOpenReel = viewModel::openReelInHomeFeed,
                                        onOpenFriends = viewModel::openFriendsFeed,
                                        onCreateReelClick = { viewModel.selectMainNav(MainNavDestination.CREATE) },
                                        onShareProfile = {
                                            viewModel.showSnackbar("Profile link copied for ${state.userProfile.handle}")
                                        },
                                        onSignOut = {
                                            signOutWithCredentialManager(
                                                credentialManager = credentialManager,
                                                scope = scope,
                                                onSignOutComplete = { viewModel.signOutToAuth() }
                                            )
                                        }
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
