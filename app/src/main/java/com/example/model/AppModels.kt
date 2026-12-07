package com.example.model

import androidx.annotation.DrawableRes
import androidx.annotation.RawRes
import androidx.compose.ui.graphics.Color

enum class FeedTab {
    FRIENDS,
    FOLLOWING,
    FOR_YOU
}

enum class AuthMode {
    PHONE,
    EMAIL
}

enum class AuthScreenState {
    LOGIN,
    OTP_VERIFICATION,
    SIGN_UP,
    FORGOT_PASSWORD
}

enum class InboxTab {
    NOTIFICATIONS,
    MESSAGES
}

enum class ProfileTab {
    VIDEOS,
    LIKED,
    SAVED
}

enum class NotificationType {
    LIKE,
    COMMENT,
    FOLLOW,
    MENTION
}

enum class MainNavDestination(val route: String, val label: String) {
    HOME("home", "Home"),
    EXPLORE("explore", "Explore"),
    CREATE("create", "Create"),
    INBOX("inbox", "Inbox"),
    PROFILE("profile", "Profile")
}

data class Creator(
    val id: String,
    val handle: String,
    val displayName: String,
    val city: String,
    val category: String,
    val followersCount: Int,
    val isVerified: Boolean,
    val isFollowing: Boolean,
    val isMutualFriend: Boolean = false,
    val avatarColor: Color,
    val initials: String,
    @DrawableRes val avatarDrawableRes: Int? = null
)

data class CommentItem(
    val id: String,
    val authorHandle: String,
    val authorInitials: String,
    val authorColor: Color,
    val text: String,
    val timestampLabel: String,
    val likesCount: Int,
    val isLiked: Boolean = false
)

data class VideoReel(
    val id: String,
    val creatorId: String,
    val creatorHandle: String,
    val creatorName: String,
    val creatorInitials: String,
    val creatorColor: Color,
    val isCreatorVerified: Boolean,
    val locationTag: String,
    val caption: String,
    val hashtags: List<String>,
    val category: String,
    val audioTrack: String,
    @DrawableRes val coverDrawableRes: Int? = null,
    @RawRes val videoRawRes: Int? = null,
    val localMediaUri: String? = null,
    val videoUrl: String? = null,
    val accentColor: Color,
    val secondaryAccent: Color,
    val durationSeconds: Int,
    val viewsLabel: String,
    val likesCount: Int,
    val commentsCount: Int,
    val sharesCount: Int,
    val isLiked: Boolean = false,
    val isSaved: Boolean = false,
    val isFollowingCreator: Boolean = false,
    val isFollowingFeed: Boolean = false,
    val isFriendReel: Boolean = false,
    val filterTag: String = "Original",
    val comments: List<CommentItem> = emptyList()
)

data class NotificationItem(
    val id: String,
    val type: NotificationType,
    val actorHandle: String,
    val actorInitials: String,
    val actorColor: Color,
    val message: String,
    val timeLabel: String,
    val isUnread: Boolean,
    val relatedReelId: String? = null
)

data class ChatMessage(
    val id: String,
    val senderId: String,
    val text: String,
    val timeLabel: String,
    val isFromCurrentUser: Boolean
)

data class ChatThread(
    val id: String,
    val creatorHandle: String,
    val creatorName: String,
    val creatorInitials: String,
    val creatorColor: Color,
    val isOnline: Boolean,
    val unreadCount: Int,
    val lastMessagePreview: String,
    val lastTimeLabel: String,
    val messages: List<ChatMessage>
)

data class UserProfile(
    val id: String,
    val displayName: String,
    val handle: String,
    val bio: String,
    val city: String,
    val followersCount: Int,
    val followingCount: Int,
    val totalLikesCount: Int,
    val avatarColor: Color,
    @DrawableRes val avatarDrawableRes: Int? = null,
    val avatarPhotoUri: String? = null,
    val isGuestPreview: Boolean = false
)

data class AuthFormFeedback(
    val isSuccess: Boolean,
    val message: String
)

data class PhoneAuthUiState(
    val phoneDigits: String = "",
    val formattedPhoneE164: String = "",
    val verificationId: String? = null,
    val isSendingOtp: Boolean = false,
    val isVerifyingOtp: Boolean = false,
    val otpCode: String = "",
    val resendSecondsRemaining: Int = 0,
    val errorMessage: String? = null,
    val statusMessage: String? = null
)

data class CreateDraft(
    val filterName: String = "Original",
    val selectedSound: String = "Desi Lo-Fi Beat • Original Audio",
    val speedLabel: String = "1x",
    val timerSeconds: Int = 15,
    val recordedSeconds: Int = 0,
    val recordedVideoPath: String? = null,
    val pickedMediaUri: String? = null,
    val sampleCoverRes: Int? = null,
    val mediaDurationMs: Long = 0L,
    val trimStartMs: Long = 0L,
    val trimEndMs: Long = 0L,
    val selectedCoverFrameIndex: Int = 0,
    val selectedCoverTimeMs: Long = 0L,
    val customCoverUri: String? = null,
    val hashtags: List<String> = listOf("#TikTokIndia", "#BharatCreators"),
    val caption: String = "",
    val privacy: String = "Everyone",
    val allowComments: Boolean = true,
    val allowDuet: Boolean = true
) {
    val activeVideoUriString: String?
        get() = pickedMediaUri ?: recordedVideoPath?.let { "file://$it" }
}

sealed interface UploadProgressState {
    data object Idle : UploadProgressState
    data class Preparing(val status: String) : UploadProgressState
    data class Uploading(val progress: Float, val status: String) : UploadProgressState
    data class Success(val reelId: String, val message: String) : UploadProgressState
    data class Error(val message: String, val requiresGoogleSignIn: Boolean = false) : UploadProgressState
}

enum class CreateFlowStep {
    CAMERA,
    EDIT,
    PUBLISH
}

