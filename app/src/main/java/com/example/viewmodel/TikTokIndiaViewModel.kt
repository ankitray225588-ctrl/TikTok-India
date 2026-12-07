package com.example.viewmodel

import android.app.Activity
import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.data.firebase.CloudPublishRepository
import com.example.data.firebase.FirebasePhoneAuthGateway
import com.example.data.firebase.IndianPhoneValidator
import com.example.data.firebase.PhoneAuthGateway
import com.example.data.repository.AuthRepository
import com.example.data.repository.FeedRepository
import com.example.data.repository.MessagingRepository
import com.example.data.repository.ProfileRepository
import com.example.data.repository.PrototypeAuthRepository
import com.example.data.repository.PrototypeFeedRepository
import com.example.data.repository.PrototypeMessagingRepository
import com.example.data.repository.PrototypeProfileRepository
import com.example.model.AuthFormFeedback
import com.example.model.AuthMode
import com.example.model.AuthScreenState
import com.example.model.ChatMessage
import com.example.model.ChatThread
import com.example.model.CommentItem
import com.example.model.CreateDraft
import com.example.model.CreateFlowStep
import com.example.model.Creator
import com.example.model.FeedTab
import com.example.model.InboxTab
import com.example.model.MainNavDestination
import com.example.model.NotificationItem
import com.example.model.NotificationType
import com.example.model.PhoneAuthUiState
import com.example.model.ProfileTab
import com.example.model.UploadProgressState
import com.example.model.UserProfile
import com.example.model.VideoReel
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonPink
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

data class TikTokIndiaUiState(
    val showSplash: Boolean = true,
    val isAuthenticated: Boolean = false,
    val authScreenState: AuthScreenState = AuthScreenState.LOGIN,
    val authMode: AuthMode = AuthMode.PHONE,
    val authFeedback: AuthFormFeedback? = null,
    val phoneAuthState: PhoneAuthUiState = PhoneAuthUiState(),
    val currentNav: MainNavDestination = MainNavDestination.HOME,
    val selectedFeedTab: FeedTab = FeedTab.FOR_YOU,
    val reels: List<VideoReel> = emptyList(),
    val creators: List<Creator> = emptyList(),
    val categories: List<String> = emptyList(),
    val selectedExploreCategory: String = "All",
    val exploreSearchQuery: String = "",
    val focusedReelId: String? = null,
    val inboxTab: InboxTab = InboxTab.NOTIFICATIONS,
    val notificationFilter: String = "All",
    val notifications: List<NotificationItem> = emptyList(),
    val chatThreads: List<ChatThread> = emptyList(),
    val activeChatThreadId: String? = null,
    val profileTab: ProfileTab = ProfileTab.VIDEOS,
    val userProfile: UserProfile = PrototypeProfileRepository().getDefaultProfile(),
    val createDraft: CreateDraft = CreateDraft(sampleCoverRes = R.drawable.img_reel_mumbai_dance_1796546213832),
    val createFlowStep: CreateFlowStep = CreateFlowStep.CAMERA,
    val coverFramePaths: List<String> = emptyList(),
    val uploadState: UploadProgressState = UploadProgressState.Idle,
    val firebaseUid: String? = null,
    val firebaseEmail: String? = null,
    val isSoundEnabled: Boolean = true,
    val snackbarMessage: String? = null
)

class TikTokIndiaViewModel(
    private val authRepository: AuthRepository = PrototypeAuthRepository(),
    private val feedRepository: FeedRepository = PrototypeFeedRepository(),
    private val messagingRepository: MessagingRepository = PrototypeMessagingRepository(),
    private val profileRepository: ProfileRepository = PrototypeProfileRepository(),
    private val cloudPublishRepository: CloudPublishRepository? = null,
    private val phoneAuthGateway: PhoneAuthGateway = FirebasePhoneAuthGateway()
) : ViewModel() {

    private var cloudReelsJob: Job? = null
    private var otpTimerJob: Job? = null

    private val _uiState = MutableStateFlow(
        TikTokIndiaUiState(
            reels = feedRepository.getInitialReels(),
            creators = feedRepository.getPopularCreators(),
            categories = feedRepository.getExploreCategories(),
            notifications = messagingRepository.getInitialNotifications(),
            chatThreads = messagingRepository.getInitialChatThreads(),
            userProfile = profileRepository.getDefaultProfile()
        )
    )
    val uiState: StateFlow<TikTokIndiaUiState> = _uiState.asStateFlow()

    fun dismissSplash() {
        _uiState.update { it.copy(showSplash = false) }
    }

    fun setAuthScreenState(screenState: AuthScreenState) {
        _uiState.update { it.copy(authScreenState = screenState, authFeedback = null) }
    }

    fun setAuthMode(mode: AuthMode) {
        _uiState.update {
            it.copy(
                authMode = mode,
                authFeedback = null,
                phoneAuthState = it.phoneAuthState.copy(errorMessage = null)
            )
        }
    }

    fun clearAuthFeedback() {
        _uiState.update { it.copy(authFeedback = null) }
    }

    fun updatePhoneDigits(rawInput: String) {
        val clean = IndianPhoneValidator.normalizeDigits(rawInput)
        _uiState.update { state ->
            state.copy(
                authFeedback = null,
                phoneAuthState = state.phoneAuthState.copy(
                    phoneDigits = clean,
                    errorMessage = null,
                    statusMessage = null
                )
            )
        }
    }

    fun sendPhoneOtp(activity: Activity?, isResend: Boolean = false) {
        val currentPhone = _uiState.value.phoneAuthState
        if (currentPhone.isSendingOtp || currentPhone.isVerifyingOtp) return

        val validation = IndianPhoneValidator.validateIndianMobile(currentPhone.phoneDigits)
        val e164Phone = validation.getOrElse { err ->
            val msg = err.message ?: "Enter a valid 10-digit Indian mobile number (+91)."
            _uiState.update { state ->
                state.copy(
                    authFeedback = AuthFormFeedback(false, msg),
                    phoneAuthState = state.phoneAuthState.copy(errorMessage = msg)
                )
            }
            return
        }

        if (activity == null) {
            val msg = "Unable to start OTP verification from this screen. Please reopen the app."
            _uiState.update { state ->
                state.copy(
                    authFeedback = AuthFormFeedback(false, msg),
                    phoneAuthState = state.phoneAuthState.copy(errorMessage = msg)
                )
            }
            return
        }

        _uiState.update { state ->
            state.copy(
                authFeedback = null,
                phoneAuthState = state.phoneAuthState.copy(
                    formattedPhoneE164 = e164Phone,
                    isSendingOtp = true,
                    errorMessage = null,
                    statusMessage = null
                )
            )
        }

        phoneAuthGateway.sendVerificationCode(
            activity = activity,
            e164Phone = e164Phone,
            isResend = isResend,
            onCodeSent = { verificationId ->
                val formattedDisplay = IndianPhoneValidator.formatDisplayPhone(e164Phone)
                _uiState.update { state ->
                    state.copy(
                        authScreenState = AuthScreenState.OTP_VERIFICATION,
                        authFeedback = null,
                        phoneAuthState = state.phoneAuthState.copy(
                            formattedPhoneE164 = e164Phone,
                            verificationId = verificationId,
                            isSendingOtp = false,
                            otpCode = "",
                            errorMessage = null,
                            statusMessage = "6-digit OTP sent to $formattedDisplay"
                        )
                    )
                }
                startOtpResendCountdown()
            },
            onAutoVerified = { user ->
                otpTimerJob?.cancel()
                _uiState.update { state ->
                    state.copy(
                        phoneAuthState = PhoneAuthUiState(),
                        snackbarMessage = "Mobile number verified automatically!"
                    )
                }
                onFirebaseUserChanged(user)
            },
            onVerificationFailed = { message ->
                _uiState.update { state ->
                    state.copy(
                        authFeedback = if (state.authScreenState == AuthScreenState.LOGIN) {
                            AuthFormFeedback(false, message)
                        } else {
                            null
                        },
                        phoneAuthState = state.phoneAuthState.copy(
                            isSendingOtp = false,
                            errorMessage = message,
                            statusMessage = null
                        )
                    )
                }
            }
        )
    }

    fun updateOtpCode(rawCode: String) {
        val clean = rawCode.filter { it.isDigit() }.take(6)
        _uiState.update { state ->
            state.copy(
                phoneAuthState = state.phoneAuthState.copy(
                    otpCode = clean,
                    errorMessage = null
                )
            )
        }
    }

    fun verifyPhoneOtp() {
        val phoneState = _uiState.value.phoneAuthState
        if (phoneState.isVerifyingOtp || phoneState.isSendingOtp) return

        val verificationId = phoneState.verificationId
        if (verificationId.isNullOrBlank()) {
            _uiState.update { state ->
                state.copy(
                    phoneAuthState = state.phoneAuthState.copy(
                        errorMessage = "OTP session expired. Tap Resend OTP to receive a new code."
                    )
                )
            }
            return
        }

        if (phoneState.otpCode.length != 6) {
            _uiState.update { state ->
                state.copy(
                    phoneAuthState = state.phoneAuthState.copy(
                        errorMessage = "Enter the 6-digit OTP sent to your mobile number."
                    )
                )
            }
            return
        }

        _uiState.update { state ->
            state.copy(
                phoneAuthState = state.phoneAuthState.copy(
                    isVerifyingOtp = true,
                    errorMessage = null
                )
            )
        }

        viewModelScope.launch {
            val result = phoneAuthGateway.verifyOtpCode(verificationId, phoneState.otpCode)
            result.onSuccess { user ->
                otpTimerJob?.cancel()
                _uiState.update { state ->
                    state.copy(
                        phoneAuthState = PhoneAuthUiState(),
                        snackbarMessage = "Mobile number verified! Welcome to TikTok India"
                    )
                }
                onFirebaseUserChanged(user)
            }.onFailure { error ->
                _uiState.update { state ->
                    state.copy(
                        phoneAuthState = state.phoneAuthState.copy(
                            isVerifyingOtp = false,
                            errorMessage = error.message ?: "OTP verification failed. Please retry."
                        )
                    )
                }
            }
        }
    }

    fun backFromOtpVerification() {
        otpTimerJob?.cancel()
        _uiState.update { state ->
            state.copy(
                authScreenState = AuthScreenState.LOGIN,
                authFeedback = null,
                phoneAuthState = state.phoneAuthState.copy(
                    isSendingOtp = false,
                    isVerifyingOtp = false,
                    otpCode = "",
                    resendSecondsRemaining = 0,
                    errorMessage = null,
                    statusMessage = null
                )
            )
        }
    }

    private fun startOtpResendCountdown() {
        otpTimerJob?.cancel()
        otpTimerJob = viewModelScope.launch {
            for (remaining in 60 downTo 0) {
                _uiState.update { state ->
                    state.copy(
                        phoneAuthState = state.phoneAuthState.copy(
                            resendSecondsRemaining = remaining
                        )
                    )
                }
                if (remaining > 0) {
                    delay(1000L)
                }
            }
        }
    }

    fun signInWithEmail(email: String, password: String) {
        viewModelScope.launch {
            authRepository.signInWithEmailPrototype(email, password)
                .onSuccess { profile ->
                    _uiState.update {
                        it.copy(
                            isAuthenticated = true,
                            userProfile = profile,
                            authFeedback = null,
                            snackbarMessage = "Signed in as ${profile.handle} (Prototype Mode)"
                        )
                    }
                }
                .onFailure { error ->
                    _uiState.update {
                        it.copy(authFeedback = AuthFormFeedback(false, error.message ?: "Email sign-in error"))
                    }
                }
        }
    }

    fun signInWithGooglePrototype() {
        viewModelScope.launch {
            authRepository.signInWithGooglePrototype()
                .onSuccess { profile ->
                    _uiState.update {
                        it.copy(
                            isAuthenticated = true,
                            userProfile = profile,
                            authFeedback = null,
                            snackbarMessage = "Google preview profile loaded (${profile.handle})"
                        )
                    }
                }
        }
    }

    fun createAccount(fullName: String, handle: String, contact: String) {
        viewModelScope.launch {
            authRepository.createAccountPrototype(fullName, handle, contact)
                .onSuccess { profile ->
                    _uiState.update {
                        it.copy(
                            isAuthenticated = true,
                            userProfile = profile,
                            authScreenState = AuthScreenState.LOGIN,
                            authFeedback = null,
                            snackbarMessage = "Prototype account ${profile.handle} ready!"
                        )
                    }
                }
                .onFailure { error ->
                    _uiState.update {
                        it.copy(authFeedback = AuthFormFeedback(false, error.message ?: "Could not create account"))
                    }
                }
        }
    }

    fun sendPasswordReset(contactOrEmail: String) {
        viewModelScope.launch {
            authRepository.sendPasswordResetPrototype(contactOrEmail)
                .onSuccess { message ->
                    _uiState.update {
                        it.copy(authFeedback = AuthFormFeedback(true, message))
                    }
                }
                .onFailure { error ->
                    _uiState.update {
                        it.copy(authFeedback = AuthFormFeedback(false, error.message ?: "Invalid input"))
                    }
                }
        }
    }

    fun continueAsGuest() {
        viewModelScope.launch {
            val guest = authRepository.continueAsGuestPrototype()
            _uiState.update {
                it.copy(
                    isAuthenticated = true,
                    userProfile = guest,
                    authFeedback = null,
                    snackbarMessage = "Exploring in Guest Prototype Mode"
                )
            }
        }
    }

    fun onFirebaseUserChanged(user: FirebaseUser?) {
        if (user == null) {
            cloudReelsJob?.cancel()
            cloudReelsJob = null
            _uiState.update { state ->
                state.copy(
                    firebaseUid = null,
                    firebaseEmail = null,
                    reels = state.reels.filter { it.videoUrl == null }
                )
            }
            return
        }

        val phoneDigitsSuffix = user.phoneNumber
            ?.filter { it.isDigit() }
            ?.takeLast(4)
            ?.takeIf { it.isNotBlank() }

        val displayName = user.displayName?.takeIf { it.isNotBlank() }
            ?: if (phoneDigitsSuffix != null) "Creator $phoneDigitsSuffix" else "Bharat Creator"

        val derivedHandle = user.email?.substringBefore("@")
            ?.lowercase()
            ?.replace(Regex("[^a-z0-9_]"), "_")
            ?.take(24)
            ?.ifBlank { null }
            ?: if (phoneDigitsSuffix != null) {
                "creator_$phoneDigitsSuffix"
            } else {
                "user_${user.uid.take(6).lowercase()}"
            }
        val handle = "@$derivedHandle"

        _uiState.update { state ->
            val isSameUser = state.firebaseUid == user.uid
            val baseProfile = if (isSameUser) {
                state.userProfile.copy(
                    id = user.uid,
                    displayName = state.userProfile.displayName.ifBlank { displayName },
                    handle = state.userProfile.handle.ifBlank { handle },
                    avatarPhotoUri = user.photoUrl?.toString() ?: state.userProfile.avatarPhotoUri,
                    isGuestPreview = false
                )
            } else {
                UserProfile(
                    id = user.uid,
                    displayName = displayName,
                    handle = handle,
                    bio = if (!user.phoneNumber.isNullOrBlank()) {
                        "Verified mobile creator on TikTok India"
                    } else {
                        "Creator on TikTok India"
                    },
                    city = "India",
                    followersCount = 0,
                    followingCount = 0,
                    totalLikesCount = 0,
                    avatarColor = NeonCyan,
                    avatarDrawableRes = null,
                    avatarPhotoUri = user.photoUrl?.toString(),
                    isGuestPreview = false
                )
            }
            state.copy(
                isAuthenticated = true,
                authScreenState = AuthScreenState.LOGIN,
                currentNav = if (!state.isAuthenticated) MainNavDestination.HOME else state.currentNav,
                firebaseUid = user.uid,
                firebaseEmail = user.email,
                authFeedback = null,
                userProfile = baseProfile
            )
        }

        hydrateFirestoreProfile(user.uid)
        startObservingCloudReels(user.uid)
    }

    private fun hydrateFirestoreProfile(uid: String) {
        val repo = cloudPublishRepository ?: return
        viewModelScope.launch {
            repo.getUserProfile(uid).onSuccess { doc ->
                if (doc != null) {
                    _uiState.update { state ->
                        if (state.firebaseUid != uid) return@update state
                        state.copy(
                            userProfile = state.userProfile.copy(
                                displayName = doc.displayName.ifBlank { state.userProfile.displayName },
                                handle = doc.handle.ifBlank { state.userProfile.handle },
                                bio = doc.bio.ifBlank { state.userProfile.bio },
                                city = doc.city.ifBlank { state.userProfile.city },
                                avatarPhotoUri = doc.avatarUrl ?: state.userProfile.avatarPhotoUri
                            )
                        )
                    }
                }
            }
        }
    }

    fun onGoogleAuthError(message: String) {
        _uiState.update {
            it.copy(
                authFeedback = AuthFormFeedback(false, message),
                snackbarMessage = message
            )
        }
    }

    private fun startObservingCloudReels(uid: String) {
        val repo = cloudPublishRepository ?: return
        cloudReelsJob?.cancel()
        cloudReelsJob = viewModelScope.launch {
            try {
                repo.observeUserReels(uid).collect { docs ->
                    val city = _uiState.value.userProfile.city
                    val cloudReels = docs.map { it.toVideoReel(locationTag = city) }
                    _uiState.update { state ->
                        val localAndSampleReels = state.reels.filter { existing ->
                            existing.videoUrl == null && cloudReels.none { it.id == existing.id }
                        }
                        state.copy(reels = cloudReels + localAndSampleReels)
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // Handled gracefully in repository log; never crash UI on listener hiccup
            }
        }
    }

    fun signOutToAuth() {
        cloudReelsJob?.cancel()
        cloudReelsJob = null
        otpTimerJob?.cancel()
        otpTimerJob = null
        phoneAuthGateway.clearSession()
        _uiState.update {
            it.copy(
                isAuthenticated = false,
                firebaseUid = null,
                firebaseEmail = null,
                authScreenState = AuthScreenState.LOGIN,
                authFeedback = null,
                phoneAuthState = PhoneAuthUiState(),
                userProfile = profileRepository.getDefaultProfile(),
                currentNav = MainNavDestination.HOME,
                activeChatThreadId = null
            )
        }
    }

    fun selectMainNav(destination: MainNavDestination) {
        _uiState.update {
            it.copy(
                currentNav = destination,
                activeChatThreadId = if (destination != MainNavDestination.INBOX) null else it.activeChatThreadId
            )
        }
    }

    fun selectFeedTab(tab: FeedTab) {
        _uiState.update { it.copy(selectedFeedTab = tab) }
    }

    fun toggleSoundEnabled() {
        _uiState.update { state ->
            val next = !state.isSoundEnabled
            state.copy(isSoundEnabled = next)
        }
    }

    fun setSoundEnabled(enabled: Boolean) {
        _uiState.update { it.copy(isSoundEnabled = enabled) }
    }

    fun toggleLikeReel(reelId: String, forceLike: Boolean = false) {
        _uiState.update { state ->
            var likeDelta = 0
            val updatedReels = state.reels.map { reel ->
                if (reel.id == reelId) {
                    val newLiked = if (forceLike) true else !reel.isLiked
                    if (newLiked != reel.isLiked) {
                        likeDelta = if (newLiked) 1 else -1
                        reel.copy(
                            isLiked = newLiked,
                            likesCount = (reel.likesCount + likeDelta).coerceAtLeast(0)
                        )
                    } else reel
                } else reel
            }
            state.copy(
                reels = updatedReels,
                userProfile = state.userProfile.copy(
                    totalLikesCount = (state.userProfile.totalLikesCount + likeDelta).coerceAtLeast(0)
                )
            )
        }
    }

    fun toggleSaveReel(reelId: String) {
        _uiState.update { state ->
            var savedNow = false
            val updated = state.reels.map { reel ->
                if (reel.id == reelId) {
                    savedNow = !reel.isSaved
                    reel.copy(isSaved = savedNow)
                } else reel
            }
            state.copy(
                reels = updated,
                snackbarMessage = if (savedNow) "Saved to Profile" else "Removed from Saved"
            )
        }
    }

    fun toggleFollowCreator(creatorId: String) {
        _uiState.update { state ->
            var nowFollowing = false
            var targetHandle = state.creators.find { it.id == creatorId }?.handle
                ?: state.reels.find { it.creatorId == creatorId }?.creatorHandle
                ?: "creator"
            val updatedCreators = state.creators.map { creator ->
                if (creator.id == creatorId) {
                    nowFollowing = !creator.isFollowing
                    targetHandle = creator.handle
                    creator.copy(
                        isFollowing = nowFollowing,
                        followersCount = (creator.followersCount + if (nowFollowing) 1 else -1).coerceAtLeast(0)
                    )
                } else creator
            }
            val updatedReels = state.reels.map { reel ->
                if (reel.creatorId == creatorId) {
                    val creatorMatch = updatedCreators.find { it.id == creatorId }
                    val targetState = creatorMatch?.isFollowing ?: !reel.isFollowingCreator
                    nowFollowing = targetState
                    reel.copy(
                        isFollowingCreator = targetState,
                        isFollowingFeed = targetState
                    )
                } else reel
            }
            val followingDelta = if (nowFollowing) 1 else -1
            state.copy(
                creators = updatedCreators,
                reels = updatedReels,
                userProfile = state.userProfile.copy(
                    followingCount = (state.userProfile.followingCount + followingDelta).coerceAtLeast(0)
                ),
                snackbarMessage = if (nowFollowing) "Following $targetHandle" else "Unfollowed $targetHandle"
            )
        }
    }

    fun toggleCommentLike(reelId: String, commentId: String) {
        _uiState.update { state ->
            val updatedReels = state.reels.map { reel ->
                if (reel.id == reelId) {
                    reel.copy(
                        comments = reel.comments.map { comment ->
                            if (comment.id == commentId) {
                                val nextLiked = !comment.isLiked
                                comment.copy(
                                    isLiked = nextLiked,
                                    likesCount = (comment.likesCount + if (nextLiked) 1 else -1).coerceAtLeast(0)
                                )
                            } else comment
                        }
                    )
                } else reel
            }
            state.copy(reels = updatedReels)
        }
    }

    fun addComment(reelId: String, commentText: String) {
        val trimmed = commentText.trim()
        if (trimmed.isEmpty()) return
        _uiState.update { state ->
            val initials = state.userProfile.displayName
                .split(" ")
                .filter { it.isNotBlank() }
                .take(2)
                .joinToString("") { it.first().uppercase() }
                .ifBlank { "IN" }
            val newComment = CommentItem(
                id = "c_${UUID.randomUUID()}",
                authorHandle = state.userProfile.handle,
                authorInitials = initials,
                authorColor = state.userProfile.avatarColor,
                text = trimmed,
                timestampLabel = "Just now",
                likesCount = 0
            )
            val updatedReels = state.reels.map { reel ->
                if (reel.id == reelId) {
                    reel.copy(
                        commentsCount = reel.commentsCount + 1,
                        comments = listOf(newComment) + reel.comments
                    )
                } else reel
            }
            state.copy(reels = updatedReels)
        }
    }

    fun recordShare(reelId: String, channel: String) {
        _uiState.update { state ->
            val updated = state.reels.map { reel ->
                if (reel.id == reelId) reel.copy(sharesCount = reel.sharesCount + 1) else reel
            }
            state.copy(
                reels = updated,
                snackbarMessage = "Shared via $channel"
            )
        }
    }

    fun openDuetWithReel(reel: VideoReel) {
        _uiState.update { state ->
            state.copy(
                createDraft = state.createDraft.copy(
                    selectedSound = reel.audioTrack,
                    sampleCoverRes = reel.coverDrawableRes ?: state.createDraft.sampleCoverRes,
                    caption = "Duet with ${reel.creatorHandle} #TikTokIndia"
                ),
                createFlowStep = CreateFlowStep.CAMERA,
                currentNav = MainNavDestination.CREATE,
                snackbarMessage = "Duet studio ready with ${reel.creatorHandle}'s sound"
            )
        }
    }

    fun openReelInHomeFeed(reelId: String) {
        _uiState.update {
            it.copy(
                selectedFeedTab = FeedTab.FOR_YOU,
                focusedReelId = reelId,
                currentNav = MainNavDestination.HOME
            )
        }
    }

    fun clearFocusedReel() {
        _uiState.update { it.copy(focusedReelId = null) }
    }

    fun setExploreSearchQuery(query: String) {
        _uiState.update { it.copy(exploreSearchQuery = query) }
    }

    fun setExploreCategory(category: String) {
        _uiState.update { it.copy(selectedExploreCategory = category) }
    }

    // Create screen mutations
    fun updateDraftFilter(filter: String) {
        _uiState.update { it.copy(createDraft = it.createDraft.copy(filterName = filter)) }
    }

    fun updateDraftSound(sound: String) {
        _uiState.update { it.copy(createDraft = it.createDraft.copy(selectedSound = sound)) }
    }

    fun updateDraftSpeed(speed: String) {
        _uiState.update { it.copy(createDraft = it.createDraft.copy(speedLabel = speed)) }
    }

    fun updateDraftTimer(seconds: Int) {
        _uiState.update { it.copy(createDraft = it.createDraft.copy(timerSeconds = seconds)) }
    }

    fun updateDraftRecordedSeconds(seconds: Int) {
        _uiState.update { it.copy(createDraft = it.createDraft.copy(recordedSeconds = seconds)) }
    }

    fun setCreateFlowStep(step: CreateFlowStep) {
        _uiState.update { it.copy(createFlowStep = step) }
    }

    fun onVideoRecorded(filePath: String, durationSeconds: Int) {
        val durationMs = durationSeconds.coerceAtLeast(1) * 1000L
        _uiState.update {
            it.copy(
                createDraft = it.createDraft.copy(
                    recordedVideoPath = filePath,
                    pickedMediaUri = null,
                    recordedSeconds = durationSeconds.coerceAtLeast(1),
                    mediaDurationMs = durationMs,
                    trimStartMs = 0L,
                    trimEndMs = durationMs,
                    selectedCoverFrameIndex = 0,
                    selectedCoverTimeMs = 0L,
                    customCoverUri = null
                ),
                coverFramePaths = emptyList(),
                uploadState = UploadProgressState.Idle,
                createFlowStep = CreateFlowStep.EDIT
            )
        }
    }

    fun setPickedMediaUri(uriString: String?) {
        _uiState.update {
            it.copy(
                createDraft = it.createDraft.copy(
                    pickedMediaUri = uriString,
                    recordedVideoPath = if (uriString != null) null else it.createDraft.recordedVideoPath,
                    recordedSeconds = if (uriString != null) 12 else 0,
                    mediaDurationMs = 0L,
                    trimStartMs = 0L,
                    trimEndMs = 0L,
                    selectedCoverFrameIndex = 0,
                    selectedCoverTimeMs = 0L,
                    customCoverUri = null
                ),
                coverFramePaths = emptyList(),
                uploadState = UploadProgressState.Idle,
                createFlowStep = if (uriString != null) CreateFlowStep.EDIT else CreateFlowStep.CAMERA
            )
        }
    }

    fun setProbedVideoMetadata(durationMs: Long, coverPaths: List<String>) {
        val safeDuration = durationMs.coerceAtLeast(1000L)
        _uiState.update { state ->
            val currentDraft = state.createDraft
            val currentEnd = currentDraft.trimEndMs
            val validEnd = if (currentEnd <= currentDraft.trimStartMs || currentEnd > safeDuration) {
                safeDuration
            } else {
                currentEnd
            }
            state.copy(
                createDraft = currentDraft.copy(
                    mediaDurationMs = safeDuration,
                    trimStartMs = currentDraft.trimStartMs.coerceIn(0L, safeDuration - 500L),
                    trimEndMs = validEnd,
                    recordedSeconds = (safeDuration / 1000L).toInt().coerceAtLeast(1)
                ),
                coverFramePaths = coverPaths
            )
        }
    }

    fun updateTrimRange(startMs: Long, endMs: Long) {
        _uiState.update { state ->
            val maxDur = state.createDraft.mediaDurationMs.coerceAtLeast(1000L)
            val cleanStart = startMs.coerceIn(0L, maxDur - 500L)
            val cleanEnd = endMs.coerceIn(cleanStart + 500L, maxDur)
            state.copy(
                createDraft = state.createDraft.copy(
                    trimStartMs = cleanStart,
                    trimEndMs = cleanEnd
                )
            )
        }
    }

    fun selectCoverFrame(index: Int, timeMs: Long) {
        _uiState.update {
            it.copy(
                createDraft = it.createDraft.copy(
                    selectedCoverFrameIndex = index.coerceAtLeast(0),
                    selectedCoverTimeMs = timeMs.coerceAtLeast(0L),
                    customCoverUri = null
                )
            )
        }
    }

    fun setCustomCoverUri(uriString: String) {
        _uiState.update {
            it.copy(
                createDraft = it.createDraft.copy(customCoverUri = uriString)
            )
        }
    }

    fun removeSelectedVideo() {
        _uiState.update {
            it.copy(
                createDraft = it.createDraft.copy(
                    recordedVideoPath = null,
                    pickedMediaUri = null,
                    recordedSeconds = 0,
                    mediaDurationMs = 0L,
                    trimStartMs = 0L,
                    trimEndMs = 0L,
                    selectedCoverFrameIndex = 0,
                    selectedCoverTimeMs = 0L,
                    customCoverUri = null
                ),
                coverFramePaths = emptyList(),
                uploadState = UploadProgressState.Idle,
                createFlowStep = CreateFlowStep.CAMERA
            )
        }
    }

    fun updateDraftCaption(caption: String) {
        _uiState.update { it.copy(createDraft = it.createDraft.copy(caption = caption)) }
    }

    fun addDraftHashtag(rawTag: String) {
        val clean = rawTag.trim().replace(" ", "")
        if (clean.isEmpty()) return
        val normalized = if (clean.startsWith("#")) clean else "#$clean"
        if (normalized.length < 2) return
        _uiState.update { state ->
            if (state.createDraft.hashtags.contains(normalized)) return@update state
            state.copy(
                createDraft = state.createDraft.copy(
                    hashtags = (state.createDraft.hashtags + normalized).take(15)
                )
            )
        }
    }

    fun removeDraftHashtag(tag: String) {
        _uiState.update { state ->
            state.copy(
                createDraft = state.createDraft.copy(
                    hashtags = state.createDraft.hashtags.filterNot { it == tag }
                )
            )
        }
    }

    fun updateDraftPrivacy(privacy: String) {
        _uiState.update { it.copy(createDraft = it.createDraft.copy(privacy = privacy)) }
    }

    fun toggleDraftComments(allow: Boolean) {
        _uiState.update { it.copy(createDraft = it.createDraft.copy(allowComments = allow)) }
    }

    fun toggleDraftDuet(allow: Boolean) {
        _uiState.update { it.copy(createDraft = it.createDraft.copy(allowDuet = allow)) }
    }

    fun saveDraftPrototype() {
        _uiState.update {
            it.copy(
                snackbarMessage = "Draft saved locally on device (not uploaded to Firebase)",
                createFlowStep = CreateFlowStep.CAMERA
            )
        }
    }

    fun dismissUploadState() {
        _uiState.update { it.copy(uploadState = UploadProgressState.Idle) }
    }

    fun publishReelToCloud(context: Context) {
        val currentState = _uiState.value
        val activeUriStr = currentState.createDraft.activeVideoUriString
        if (activeUriStr.isNullOrBlank()) {
            _uiState.update {
                it.copy(
                    uploadState = UploadProgressState.Error("Record or pick a video first before posting.")
                )
            }
            return
        }

        val repo = cloudPublishRepository
        if (repo == null) {
            _uiState.update {
                it.copy(
                    uploadState = UploadProgressState.Error("Firebase Cloud upload service is not initialized.")
                )
            }
            return
        }

        val uid = currentState.firebaseUid
        if (uid.isNullOrBlank()) {
            _uiState.update {
                it.copy(
                    uploadState = UploadProgressState.Error(
                        message = "Please sign in with Google first to upload to Firebase Cloud Storage & Firestore.",
                        requiresGoogleSignIn = true
                    )
                )
            }
            return
        }

        val coverPath = currentState.coverFramePaths.getOrNull(currentState.createDraft.selectedCoverFrameIndex)
        _uiState.update {
            it.copy(uploadState = UploadProgressState.Preparing("Preparing video for Firebase Cloud Storage..."))
        }

        viewModelScope.launch {
            val result = repo.publishVideoToCloud(
                context = context,
                draft = currentState.createDraft,
                sourceVideoUri = Uri.parse(activeUriStr),
                coverFilePath = coverPath,
                creatorHandle = currentState.userProfile.handle,
                creatorName = currentState.userProfile.displayName,
                creatorCity = currentState.userProfile.city,
                onProgress = { progress, status ->
                    _uiState.update {
                        it.copy(uploadState = UploadProgressState.Uploading(progress, status))
                    }
                }
            )

            result.onSuccess { publishedReel ->
                val initials = currentState.userProfile.displayName
                    .split(" ")
                    .filter { it.isNotBlank() }
                    .take(2)
                    .joinToString("") { it.first().uppercase() }
                    .ifBlank { "IN" }

                val newNotification = NotificationItem(
                    id = "notif_pub_${publishedReel.id}",
                    type = NotificationType.MENTION,
                    actorHandle = currentState.userProfile.handle,
                    actorInitials = initials,
                    actorColor = currentState.userProfile.avatarColor,
                    message = "uploaded a reel to Firebase Cloud (${currentState.createDraft.privacy})",
                    timeLabel = "Just now",
                    isUnread = true,
                    relatedReelId = publishedReel.id
                )

                _uiState.update { state ->
                    val dedupedReels = listOf(publishedReel) + state.reels.filterNot { it.id == publishedReel.id }
                    state.copy(
                        reels = dedupedReels,
                        notifications = listOf(newNotification) + state.notifications,
                        createDraft = CreateDraft(sampleCoverRes = R.drawable.img_reel_mumbai_dance_1796546213832),
                        coverFramePaths = emptyList(),
                        createFlowStep = CreateFlowStep.CAMERA,
                        uploadState = UploadProgressState.Success(
                            reelId = publishedReel.id,
                            message = "Uploaded to Firebase Cloud Storage & Firestore!"
                        ),
                        focusedReelId = publishedReel.id,
                        currentNav = MainNavDestination.PROFILE,
                        profileTab = ProfileTab.VIDEOS,
                        snackbarMessage = "Reel published to Firebase Cloud Storage & Firestore!"
                    )
                }
            }.onFailure { error ->
                val msg = error.localizedMessage ?: "Upload failed. Video was not published."
                _uiState.update {
                    it.copy(
                        uploadState = UploadProgressState.Error(msg),
                        snackbarMessage = msg
                    )
                }
            }
        }
    }

    // Inbox actions
    fun selectInboxTab(tab: InboxTab) {
        _uiState.update { it.copy(inboxTab = tab) }
    }

    fun selectNotificationFilter(filter: String) {
        _uiState.update { it.copy(notificationFilter = filter) }
    }

    fun markAllNotificationsRead() {
        _uiState.update { state ->
            state.copy(
                notifications = state.notifications.map { it.copy(isUnread = false) },
                snackbarMessage = "All notifications marked as read"
            )
        }
    }

    fun openChatThread(threadId: String?) {
        _uiState.update { state ->
            val updatedThreads = if (threadId != null) {
                state.chatThreads.map {
                    if (it.id == threadId) it.copy(unreadCount = 0) else it
                }
            } else state.chatThreads
            state.copy(activeChatThreadId = threadId, chatThreads = updatedThreads)
        }
    }

    fun sendChatMessage(threadId: String, text: String) {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return
        _uiState.update { state ->
            val newMsg = ChatMessage(
                id = "msg_${UUID.randomUUID()}",
                senderId = state.userProfile.id,
                text = trimmed,
                timeLabel = "Now",
                isFromCurrentUser = true
            )
            val updatedThreads = state.chatThreads.map { thread ->
                if (thread.id == threadId) {
                    thread.copy(
                        lastMessagePreview = trimmed,
                        lastTimeLabel = "Now",
                        messages = thread.messages + newMsg
                    )
                } else thread
            }
            state.copy(chatThreads = updatedThreads)
        }
    }

    // Profile actions
    fun selectProfileTab(tab: ProfileTab) {
        _uiState.update { it.copy(profileTab = tab) }
    }

    fun updateProfilePhoto(photoUri: String?) {
        if (photoUri == null) return
        _uiState.update { state ->
            state.copy(
                userProfile = state.userProfile.copy(avatarPhotoUri = photoUri),
                snackbarMessage = "Profile photo updated locally"
            )
        }
    }

    fun updateProfile(displayName: String, handle: String, bio: String, city: String) {
        val cleanName = displayName.trim()
        val cleanHandle = handle.trim().let {
            if (it.isBlank()) "@creator_india" else if (it.startsWith("@")) it else "@$it"
        }
        if (cleanName.isBlank()) return
        val isCloudUser = _uiState.value.firebaseUid != null
        _uiState.update { state ->
            val updatedProfile = state.userProfile.copy(
                displayName = cleanName,
                handle = cleanHandle.lowercase().replace(" ", "_"),
                bio = bio.trim(),
                city = city.trim().ifBlank { "India" }
            )
            val updatedReels = state.reels.map { reel ->
                if (reel.creatorId == state.userProfile.id) {
                    reel.copy(
                        creatorHandle = updatedProfile.handle,
                        creatorName = updatedProfile.displayName
                    )
                } else reel
            }
            state.copy(
                userProfile = updatedProfile,
                reels = updatedReels,
                snackbarMessage = if (isCloudUser) "Profile updated" else "Profile updated locally"
            )
        }
        if (isCloudUser) {
            val latest = _uiState.value.userProfile
            viewModelScope.launch {
                cloudPublishRepository?.upsertUserProfile(
                    displayName = latest.displayName,
                    handle = latest.handle,
                    bio = latest.bio,
                    city = latest.city
                )
            }
        }
    }

    fun openFriendsFeed() {
        _uiState.update {
            it.copy(
                selectedFeedTab = FeedTab.FRIENDS,
                currentNav = MainNavDestination.HOME
            )
        }
    }

    fun openChatWithCreator(creator: Creator) {
        _uiState.update { state ->
            val existing = state.chatThreads.find { it.creatorHandle == creator.handle }
            if (existing != null) {
                state.copy(
                    currentNav = MainNavDestination.INBOX,
                    inboxTab = InboxTab.MESSAGES,
                    activeChatThreadId = existing.id
                )
            } else {
                val newThread = ChatThread(
                    id = "chat_${creator.id}",
                    creatorHandle = creator.handle,
                    creatorName = creator.displayName,
                    creatorInitials = creator.initials,
                    creatorColor = creator.avatarColor,
                    isOnline = true,
                    unreadCount = 0,
                    lastMessagePreview = "Start a conversation",
                    lastTimeLabel = "Now",
                    messages = emptyList()
                )
                state.copy(
                    chatThreads = listOf(newThread) + state.chatThreads,
                    currentNav = MainNavDestination.INBOX,
                    inboxTab = InboxTab.MESSAGES,
                    activeChatThreadId = newThread.id
                )
            }
        }
    }

    fun showSnackbar(message: String) {
        _uiState.update { it.copy(snackbarMessage = message) }
    }

    fun clearSnackbar() {
        _uiState.update { it.copy(snackbarMessage = null) }
    }
}
