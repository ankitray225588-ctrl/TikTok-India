package com.example.data.repository

import com.example.R
import com.example.model.ChatMessage
import com.example.model.ChatThread
import com.example.model.CommentItem
import com.example.model.Creator
import com.example.model.NotificationItem
import com.example.model.NotificationType
import com.example.model.UserProfile
import com.example.model.VideoReel
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonPink
import com.example.ui.theme.TricolorGreen
import com.example.ui.theme.TricolorSaffron

class PrototypeAuthRepository : AuthRepository {
    override suspend fun signInWithPhonePrototype(phoneDigits: String): Result<UserProfile> {
        val clean = phoneDigits.filter { it.isDigit() }
        if (clean.length != 10) {
            return Result.failure(IllegalArgumentException("Enter a valid 10-digit Indian mobile number."))
        }
        return Result.success(
            PrototypeDataSource.defaultProfile.copy(
                id = "current_user_01",
                displayName = "Sample Creator",
                handle = "@creator_india",
                bio = "Short-form storyteller • Culture, food & music across Bharat",
                city = "New Delhi, India",
                isGuestPreview = false
            )
        )
    }

    override suspend fun signInWithEmailPrototype(email: String, password: String): Result<UserProfile> {
        if (!email.contains("@") || password.length < 6) {
            return Result.failure(IllegalArgumentException("Enter a valid email and 6+ character password."))
        }
        val prefix = email.substringBefore("@").lowercase().replace(Regex("[^a-z0-9_]"), "")
            .ifBlank { "creator_india" }
        return Result.success(
            PrototypeDataSource.defaultProfile.copy(
                id = "current_user_01",
                displayName = "Sample Creator",
                handle = "@$prefix",
                bio = "Short video storyteller | Made for Bharat",
                city = "Bengaluru, India",
                avatarColor = NeonPink,
                isGuestPreview = false
            )
        )
    }

    override suspend fun signInWithGooglePrototype(): Result<UserProfile> {
        return Result.success(
            PrototypeDataSource.defaultProfile.copy(
                id = "current_user_01",
                displayName = "Sample Creator",
                handle = "@creator_india",
                bio = "Dance, street food & sunset reels across India",
                city = "Mumbai, India",
                avatarColor = TricolorSaffron,
                isGuestPreview = false
            )
        )
    }

    override suspend fun createAccountPrototype(
        fullName: String,
        handle: String,
        contact: String
    ): Result<UserProfile> {
        if (fullName.isBlank() || handle.isBlank() || contact.isBlank()) {
            return Result.failure(IllegalArgumentException("Please complete all account fields."))
        }
        val normalizedHandle = if (handle.startsWith("@")) handle.lowercase() else "@${handle.lowercase()}"
        return Result.success(
            UserProfile(
                id = "current_user_01",
                displayName = fullName.trim(),
                handle = normalizedHandle.replace(" ", "_"),
                bio = "New creator on TikTok India | Prototype Profile",
                city = "India",
                followersCount = 1,
                followingCount = 3,
                totalLikesCount = 0,
                avatarColor = TricolorGreen,
                avatarDrawableRes = R.drawable.img_reel_jaipur_palace_1796546213425,
                isGuestPreview = false
            )
        )
    }

    override suspend fun sendPasswordResetPrototype(contactOrEmail: String): Result<String> {
        if (contactOrEmail.isBlank()) {
            return Result.failure(IllegalArgumentException("Enter your registered email or +91 phone number."))
        }
        return Result.success("Prototype reset preview sent for $contactOrEmail. Connect Firebase Auth for live OTP/email delivery.")
    }

    override suspend fun continueAsGuestPrototype(): UserProfile {
        return PrototypeDataSource.defaultProfile.copy(isGuestPreview = true)
    }
}

class PrototypeFeedRepository : FeedRepository {
    override fun getInitialReels(): List<VideoReel> = PrototypeDataSource.initialReels
    override fun getPopularCreators(): List<Creator> = PrototypeDataSource.popularCreators
    override fun getExploreCategories(): List<String> = PrototypeDataSource.exploreCategories
}

class PrototypeMessagingRepository : MessagingRepository {
    override fun getInitialNotifications(): List<NotificationItem> = PrototypeDataSource.initialNotifications
    override fun getInitialChatThreads(): List<ChatThread> = PrototypeDataSource.initialChatThreads
}

class PrototypeProfileRepository : ProfileRepository {
    override fun getDefaultProfile(): UserProfile = PrototypeDataSource.defaultProfile
}

object PrototypeDataSource {
    val defaultProfile = UserProfile(
        id = "current_user_01",
        displayName = "Sample Creator",
        handle = "@creator_india",
        bio = "Short-form storyteller • Culture, street food & music across Bharat",
        city = "New Delhi, India",
        followersCount = 18450,
        followingCount = 214,
        totalLikesCount = 142800,
        avatarColor = NeonCyan,
        avatarDrawableRes = R.drawable.img_reel_jaipur_palace_1796546213425,
        isGuestPreview = false
    )

    val exploreCategories = listOf(
        "All",
        "Trending",
        "Dance",
        "Travel India",
        "Street Food",
        "Cricket",
        "Comedy",
        "Tech & AI"
    )

    val popularCreators = listOf(
        Creator(
            id = "cr_kabir",
            handle = "@kabir_steps",
            displayName = "Kabir Kapoor",
            city = "Mumbai",
            category = "Dance",
            followersCount = 842000,
            isVerified = true,
            isFollowing = true,
            isMutualFriend = true,
            avatarColor = NeonCyan,
            initials = "KK",
            avatarDrawableRes = R.drawable.img_reel_mumbai_dance_1796546213832
        ),
        Creator(
            id = "cr_ananya",
            handle = "@ananya_trails",
            displayName = "Ananya Rathore",
            city = "Jaipur",
            category = "Travel India",
            followersCount = 519000,
            isVerified = true,
            isFollowing = false,
            isMutualFriend = true,
            avatarColor = TricolorSaffron,
            initials = "AR",
            avatarDrawableRes = R.drawable.img_reel_jaipur_palace_1796546213425
        ),
        Creator(
            id = "cr_chacha",
            handle = "@chandni_chaat",
            displayName = "Vikram Zaika",
            city = "Old Delhi",
            category = "Street Food",
            followersCount = 1230000,
            isVerified = true,
            isFollowing = true,
            isMutualFriend = true,
            avatarColor = NeonPink,
            initials = "VZ",
            avatarDrawableRes = R.drawable.img_reel_street_food_1796546215144
        ),
        Creator(
            id = "cr_surya",
            handle = "@gully_strikers",
            displayName = "Surya Yadav",
            city = "Nagpur",
            category = "Cricket",
            followersCount = 415000,
            isVerified = false,
            isFollowing = false,
            isMutualFriend = false,
            avatarColor = TricolorGreen,
            initials = "SY",
            avatarDrawableRes = R.drawable.img_reel_cricket_night_1796546216356
        ),
        Creator(
            id = "cr_meera",
            handle = "@meera_laughs",
            displayName = "Meera Nair",
            city = "Kochi",
            category = "Comedy",
            followersCount = 674000,
            isVerified = true,
            isFollowing = false,
            isMutualFriend = false,
            avatarColor = NeonCyan,
            initials = "MN"
        )
    )

    val initialReels = listOf(
        VideoReel(
            id = "reel_01",
            creatorId = "cr_kabir",
            creatorHandle = "@kabir_steps",
            creatorName = "Kabir Kapoor",
            creatorInitials = "KK",
            creatorColor = NeonCyan,
            isCreatorVerified = true,
            locationTag = "Bandra West, Mumbai",
            caption = "Midnight monsoon groove on Linking Road! Neon reflections hit different after the rain.",
            hashtags = listOf("#MumbaiRains", "#DesiGroove", "#TikTokIndia"),
            category = "Dance",
            audioTrack = "Monsoon Neon Mix • DJ Tejas",
            coverDrawableRes = R.drawable.img_reel_mumbai_dance_1796546213832,
            videoRawRes = R.raw.reel_mumbai_dance,
            accentColor = NeonCyan,
            secondaryAccent = NeonPink,
            durationSeconds = 18,
            viewsLabel = "1.4M",
            likesCount = 128400,
            commentsCount = 3420,
            sharesCount = 9180,
            isLiked = false,
            isSaved = false,
            isFollowingCreator = true,
            isFollowingFeed = true,
            isFriendReel = true,
            comments = listOf(
                CommentItem("c1", "@priya_dances", "PD", NeonPink, "That footwork on wet asphalt is unreal!", "12m", 412),
                CommentItem("c2", "@mumbai_vibe", "MV", TricolorSaffron, "Bandra nights + neon energy = pure magic", "28m", 189),
                CommentItem("c3", "@arjun_beats", "AB", NeonCyan, "Need the full track ID please bro!", "1h", 74)
            )
        ),
        VideoReel(
            id = "reel_02",
            creatorId = "cr_ananya",
            creatorHandle = "@ananya_trails",
            creatorName = "Ananya Rathore",
            creatorInitials = "AR",
            creatorColor = TricolorSaffron,
            isCreatorVerified = true,
            locationTag = "Hawa Mahal, Jaipur",
            caption = "Golden hour in the Pink City hits like cinema. Wait till the sandstone glows saffron.",
            hashtags = listOf("#JaipurDiaries", "#IncredibleIndia", "#TravelIndia"),
            category = "Travel India",
            audioTrack = "Kesariya Sunset Lofi • Acoustic India",
            coverDrawableRes = R.drawable.img_reel_jaipur_palace_1796546213425,
            videoRawRes = R.raw.reel_jaipur_palace,
            accentColor = TricolorSaffron,
            secondaryAccent = NeonCyan,
            durationSeconds = 22,
            viewsLabel = "892K",
            likesCount = 86300,
            commentsCount = 1840,
            sharesCount = 6420,
            isLiked = true,
            isSaved = true,
            isFollowingCreator = false,
            isFollowingFeed = false,
            isFriendReel = true,
            comments = listOf(
                CommentItem("c4", "@travel_with_dev", "TD", TricolorGreen, "Adding Jaipur to my winter itinerary!", "5m", 215),
                CommentItem("c5", "@riya_clicks", "RC", NeonPink, "The color grading on those dupattas is stunning.", "41m", 98)
            )
        ),
        VideoReel(
            id = "reel_03",
            creatorId = "cr_chacha",
            creatorHandle = "@chandni_chaat",
            creatorName = "Vikram Zaika",
            creatorInitials = "VZ",
            creatorColor = NeonPink,
            isCreatorVerified = true,
            locationTag = "Chandni Chowk, Delhi",
            caption = "Kulhad masala chai + crispy golgappe at 11 PM in Old Delhi. Rate this combo out of 10!",
            hashtags = listOf("#DelhiStreetFood", "#ChaiLovers", "#DesiFoodie"),
            category = "Street Food",
            audioTrack = "Sizzling Street Symphony • Old Delhi",
            coverDrawableRes = R.drawable.img_reel_street_food_1796546215144,
            videoRawRes = R.raw.reel_street_food,
            accentColor = NeonPink,
            secondaryAccent = TricolorSaffron,
            durationSeconds = 15,
            viewsLabel = "2.1M",
            likesCount = 241900,
            commentsCount = 5910,
            sharesCount = 18200,
            isLiked = false,
            isSaved = false,
            isFollowingCreator = true,
            isFollowingFeed = true,
            isFriendReel = true,
            comments = listOf(
                CommentItem("c6", "@foodie_kiran", "FK", TricolorSaffron, "100/10! Nothing beats kulhad wali chai.", "8m", 630),
                CommentItem("c7", "@delhi_diaries", "DD", NeonCyan, "That brass kettle pour is pure ASMR", "34m", 312)
            )
        ),
        VideoReel(
            id = "reel_04",
            creatorId = "cr_surya",
            creatorHandle = "@gully_strikers",
            creatorName = "Surya Yadav",
            creatorInitials = "SY",
            creatorColor = TricolorGreen,
            isCreatorVerified = false,
            locationTag = "Dharampeth, Nagpur",
            caption = "Last ball, 6 needed, floodlights on! Gully cricket under neon skies never sleeps.",
            hashtags = listOf("#GullyCricket", "#BharatSports", "#LastBallSix"),
            category = "Cricket",
            audioTrack = "Stadium Roar Anthem • Desi Bass",
            coverDrawableRes = R.drawable.img_reel_cricket_night_1796546216356,
            videoRawRes = R.raw.reel_cricket_night,
            accentColor = TricolorGreen,
            secondaryAccent = NeonCyan,
            durationSeconds = 14,
            viewsLabel = "640K",
            likesCount = 54900,
            commentsCount = 1120,
            sharesCount = 3940,
            isLiked = false,
            isSaved = false,
            isFollowingCreator = false,
            isFollowingFeed = false,
            isFriendReel = false,
            comments = listOf(
                CommentItem("c8", "@cricket_hub", "CH", NeonCyan, "Helicopter shot vibes in the gully!", "19m", 145)
            )
        ),
        VideoReel(
            id = "reel_05",
            creatorId = "current_user_01",
            creatorHandle = "@creator_india",
            creatorName = "Sample Creator",
            creatorInitials = "SC",
            creatorColor = NeonCyan,
            isCreatorVerified = false,
            locationTag = "Marine Drive, Mumbai",
            caption = "Testing neon night transitions along Queen's Necklace. Which preset should I drop next?",
            hashtags = listOf("#CreatorLife", "#MarineDrive", "#TechAndAI"),
            category = "Tech & AI",
            audioTrack = "Cyber Tabla Beat • Creator Studio",
            coverDrawableRes = R.drawable.img_reel_mumbai_dance_1796546213832,
            videoRawRes = R.raw.reel_mumbai_dance,
            accentColor = NeonCyan,
            secondaryAccent = TricolorSaffron,
            durationSeconds = 16,
            viewsLabel = "94K",
            likesCount = 11200,
            commentsCount = 285,
            sharesCount = 610,
            isLiked = true,
            isSaved = false,
            isFollowingCreator = false,
            isFollowingFeed = true,
            isFriendReel = false,
            comments = listOf(
                CommentItem("c9", "@meera_laughs", "MN", NeonPink, "Preset 2 looks super cinematic!", "2h", 42)
            )
        ),
        VideoReel(
            id = "reel_06",
            creatorId = "current_user_01",
            creatorHandle = "@creator_india",
            creatorName = "Sample Creator",
            creatorInitials = "SC",
            creatorColor = NeonCyan,
            isCreatorVerified = false,
            locationTag = "Amer Fort, Jaipur",
            caption = "30-second heritage hyperlapse from sunrise at Amer Fort. Shot handheld!",
            hashtags = listOf("#HeritageIndia", "#TravelIndia", "#Comedy"),
            category = "Comedy",
            audioTrack = "Folk Flute Remix • Bharat Sound",
            coverDrawableRes = R.drawable.img_reel_jaipur_palace_1796546213425,
            videoRawRes = R.raw.reel_jaipur_palace,
            accentColor = TricolorSaffron,
            secondaryAccent = NeonPink,
            durationSeconds = 20,
            viewsLabel = "158K",
            likesCount = 19400,
            commentsCount = 410,
            sharesCount = 1230,
            isLiked = false,
            isSaved = true,
            isFollowingCreator = false,
            isFollowingFeed = true,
            isFriendReel = false,
            comments = emptyList()
        )
    )

    val initialNotifications = listOf(
        NotificationItem(
            id = "n1",
            type = NotificationType.LIKE,
            actorHandle = "@kabir_steps",
            actorInitials = "KK",
            actorColor = NeonCyan,
            message = "liked your Marine Drive neon transition reel",
            timeLabel = "4m",
            isUnread = true,
            relatedReelId = "reel_05"
        ),
        NotificationItem(
            id = "n2",
            type = NotificationType.COMMENT,
            actorHandle = "@meera_laughs",
            actorInitials = "MN",
            actorColor = NeonPink,
            message = "commented: \"Preset 2 looks super cinematic!\"",
            timeLabel = "18m",
            isUnread = true,
            relatedReelId = "reel_05"
        ),
        NotificationItem(
            id = "n3",
            type = NotificationType.FOLLOW,
            actorHandle = "@ananya_trails",
            actorInitials = "AR",
            actorColor = TricolorSaffron,
            message = "started following you",
            timeLabel = "1h",
            isUnread = true
        ),
        NotificationItem(
            id = "n4",
            type = NotificationType.MENTION,
            actorHandle = "@chandni_chaat",
            actorInitials = "VZ",
            actorColor = TricolorGreen,
            message = "mentioned you in #DesiFoodie collab challenge",
            timeLabel = "3h",
            isUnread = false,
            relatedReelId = "reel_03"
        ),
        NotificationItem(
            id = "n5",
            type = NotificationType.LIKE,
            actorHandle = "@gully_strikers",
            actorInitials = "SY",
            actorColor = NeonCyan,
            message = "liked your Amer Fort hyperlapse reel",
            timeLabel = "1d",
            isUnread = false,
            relatedReelId = "reel_06"
        )
    )

    val initialChatThreads = listOf(
        ChatThread(
            id = "chat_01",
            creatorHandle = "@kabir_steps",
            creatorName = "Kabir Kapoor",
            creatorInitials = "KK",
            creatorColor = NeonCyan,
            isOnline = true,
            unreadCount = 2,
            lastMessagePreview = "Let's shoot that Bandra rain dance collab tonight!",
            lastTimeLabel = "2m",
            messages = listOf(
                ChatMessage("m1", "cr_kabir", "Hey! Loved your Marine Drive color grade.", "10:14 PM", false),
                ChatMessage("m2", "me", "Thanks Kabir! Your monsoon groove reel blew up!", "10:16 PM", true),
                ChatMessage("m3", "cr_kabir", "Let's shoot that Bandra rain dance collab tonight!", "10:18 PM", false)
            )
        ),
        ChatThread(
            id = "chat_02",
            creatorHandle = "@ananya_trails",
            creatorName = "Ananya Rathore",
            creatorInitials = "AR",
            creatorColor = TricolorSaffron,
            isOnline = true,
            unreadCount = 1,
            lastMessagePreview = "Sending you the Hawa Mahal sunrise spot pin",
            lastTimeLabel = "45m",
            messages = listOf(
                ChatMessage("m4", "cr_ananya", "Are you visiting Jaipur next weekend?", "9:10 PM", false),
                ChatMessage("m5", "cr_ananya", "Sending you the Hawa Mahal sunrise spot pin", "9:12 PM", false)
            )
        ),
        ChatThread(
            id = "chat_03",
            creatorHandle = "@chandni_chaat",
            creatorName = "Vikram Zaika",
            creatorInitials = "VZ",
            creatorColor = NeonPink,
            isOnline = false,
            unreadCount = 0,
            lastMessagePreview = "Chai spot near Jama Masjid opens at 6 AM sharp",
            lastTimeLabel = "3h",
            messages = listOf(
                ChatMessage("m6", "me", "Where did you shoot that brass kettle chai pour?", "6:30 PM", true),
                ChatMessage("m7", "cr_chacha", "Chai spot near Jama Masjid opens at 6 AM sharp", "6:45 PM", false)
            )
        )
    )
}
