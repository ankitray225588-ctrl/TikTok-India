package com.example.ui.screens.home

import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.pager.PagerSnapDistance
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.R
import com.example.model.Creator
import com.example.model.FeedTab
import com.example.model.VideoReel
import com.example.ui.components.CommentsBottomSheet
import com.example.ui.components.CreatorAvatarBadge
import com.example.ui.components.IndiaTricolorBadgePill
import com.example.ui.components.ReelMediaPlayerSurface
import com.example.ui.components.ShareBottomSheet
import com.example.ui.components.TricolorAccentBar
import com.example.ui.components.formatCompactCount
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonPink
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TricolorGreen
import com.example.ui.theme.TricolorSaffron
import com.example.ui.theme.TricolorWhite
import kotlinx.coroutines.delay

@Composable
fun HomeFeedScreen(
    reels: List<VideoReel>,
    creators: List<Creator>,
    selectedTab: FeedTab,
    focusedReelId: String?,
    isScreenActive: Boolean = true,
    isSoundEnabled: Boolean = true,
    onToggleSound: () -> Unit = {},
    onEnableSound: () -> Unit = {},
    onSelectTab: (FeedTab) -> Unit,
    onClearFocusedReel: () -> Unit,
    onToggleLike: (String, Boolean) -> Unit,
    onToggleSave: (String) -> Unit,
    onToggleFollow: (String) -> Unit,
    onAddComment: (String, String) -> Unit,
    onToggleCommentLike: (String, String) -> Unit,
    onShareReel: (String, String) -> Unit,
    onDuetReel: (VideoReel) -> Unit,
    onMessageFriend: (Creator) -> Unit,
    onSearchClick: () -> Unit,
    onHashtagClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val displayedReels = remember(reels, selectedTab) {
        when (selectedTab) {
            FeedTab.FOR_YOU -> reels
            FeedTab.FOLLOWING -> reels.filter { it.isFollowingCreator || it.isFollowingFeed }
            FeedTab.FRIENDS -> reels.filter { it.isFriendReel || it.isFollowingCreator }
        }
    }

    val mutualFriends = remember(creators) {
        creators.filter { it.isMutualFriend || it.isFollowing }
    }

    var activeCommentReelId by remember { mutableStateOf<String?>(null) }
    var activeShareReelId by remember { mutableStateOf<String?>(null) }
    var soundActivationTrigger by remember { mutableIntStateOf(0) }

    // Pause active playback if app goes to background
    val lifecycleOwner = LocalLifecycleOwner.current
    var isAppResumed by remember { mutableStateOf(true) }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> isAppResumed = true
                Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> isAppResumed = false
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val isPlaybackAllowed = isScreenActive && isAppResumed

    val handleToggleSound: () -> Unit = {
        if (!isSoundEnabled) {
            soundActivationTrigger++
        }
        onToggleSound()
    }

    val handleEnableSound: () -> Unit = {
        soundActivationTrigger++
        onEnableSound()
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBlack)
    ) {
        if (displayedReels.isEmpty()) {
            EmptyFeedState(
                tab = selectedTab,
                onSwitchToForYou = { onSelectTab(FeedTab.FOR_YOU) },
                modifier = Modifier.align(Alignment.Center)
            )
        } else {
            key(selectedTab) {
                val pagerState = rememberPagerState(
                    initialPage = 0,
                    pageCount = { displayedReels.size }
                )

                LaunchedEffect(focusedReelId, displayedReels) {
                    if (focusedReelId != null) {
                        val idx = displayedReels.indexOfFirst { it.id == focusedReelId }
                        if (idx >= 0) {
                            pagerState.scrollToPage(idx)
                        }
                        onClearFocusedReel()
                    }
                }

                VerticalPager(
                    state = pagerState,
                    beyondViewportPageCount = 1,
                    flingBehavior = PagerDefaults.flingBehavior(
                        state = pagerState,
                        pagerSnapDistance = PagerSnapDistance.atMost(1)
                    ),
                    key = { idx -> displayedReels[idx].id },
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("home_vertical_pager")
                ) { page ->
                    val reel = displayedReels[page]
                    val isCurrentPage = pagerState.currentPage == page && isPlaybackAllowed
                    val creatorAvatar = creators.find { it.id == reel.creatorId }?.avatarDrawableRes
                    VideoReelPage(
                        reel = reel,
                        creatorAvatarDrawable = creatorAvatar,
                        isActive = isCurrentPage,
                        isSoundEnabled = isSoundEnabled,
                        soundActivationTrigger = soundActivationTrigger,
                        onToggleSound = handleToggleSound,
                        onEnableSound = handleEnableSound,
                        onToggleLike = { forceLike -> onToggleLike(reel.id, forceLike) },
                        onToggleSave = { onToggleSave(reel.id) },
                        onToggleFollow = { onToggleFollow(reel.creatorId) },
                        onOpenComments = { activeCommentReelId = reel.id },
                        onOpenShare = { activeShareReelId = reel.id },
                        onHashtagClick = onHashtagClick
                    )
                }
            }
        }

        // Top Overlay Tabs: Friends | Following | For You + Search + Prominent Sound ON/OFF Control
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(top = 6.dp)
        ) {
            FeedTopOverlayBar(
                selectedTab = selectedTab,
                onSelectTab = onSelectTab,
                onSearchClick = onSearchClick,
                modifier = Modifier.padding(horizontal = 12.dp)
            )

            AnimatedVisibility(visible = selectedTab == FeedTab.FRIENDS && mutualFriends.isNotEmpty()) {
                FriendsQuickStrip(
                    friends = mutualFriends,
                    onMessageFriend = onMessageFriend,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }

            if (displayedReels.isNotEmpty()) {
                SoundStatusPillButton(
                    isSoundEnabled = isSoundEnabled,
                    onClick = handleToggleSound,
                    modifier = Modifier
                        .align(Alignment.End)
                        .padding(top = 8.dp, end = 12.dp)
                        .testTag("sound_toggle_button")
                )
            }
        }
    }

    val commentReel = reels.find { it.id == activeCommentReelId }
    if (commentReel != null) {
        CommentsBottomSheet(
            reel = commentReel,
            onDismiss = { activeCommentReelId = null },
            onAddComment = { text -> onAddComment(commentReel.id, text) },
            onToggleCommentLike = { commentId -> onToggleCommentLike(commentReel.id, commentId) }
        )
    }

    val shareReel = reels.find { it.id == activeShareReelId }
    if (shareReel != null) {
        ShareBottomSheet(
            reel = shareReel,
            onDismiss = { activeShareReelId = null },
            onShareChannel = { channel -> onShareReel(shareReel.id, channel) },
            onDuetClick = { onDuetReel(shareReel) }
        )
    }
}

@Composable
private fun FeedTopOverlayBar(
    selectedTab: FeedTab,
    onSelectTab: (FeedTab) -> Unit,
    onSearchClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        IndiaTricolorBadgePill(label = "IN")

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            FeedTabItem(
                title = stringResource(R.string.feed_tab_friends),
                selected = selectedTab == FeedTab.FRIENDS,
                onClick = { onSelectTab(FeedTab.FRIENDS) },
                modifier = Modifier.testTag("feed_tab_friends")
            )
            FeedTabItem(
                title = stringResource(R.string.feed_tab_following),
                selected = selectedTab == FeedTab.FOLLOWING,
                onClick = { onSelectTab(FeedTab.FOLLOWING) },
                modifier = Modifier.testTag("feed_tab_following")
            )
            FeedTabItem(
                title = stringResource(R.string.feed_tab_for_you),
                selected = selectedTab == FeedTab.FOR_YOU,
                onClick = { onSelectTab(FeedTab.FOR_YOU) },
                modifier = Modifier.testTag("feed_tab_for_you")
            )
        }

        IconButton(
            onClick = onSearchClick,
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(ObsidianBlack.copy(alpha = 0.55f))
                .testTag("feed_search_button")
        ) {
            Icon(
                imageVector = Icons.Filled.Search,
                contentDescription = "Search Explore",
                tint = TricolorWhite
            )
        }
    }
}

@Composable
private fun FriendsQuickStrip(
    friends: List<Creator>,
    onMessageFriend: (Creator) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyRow(
        modifier = modifier
            .fillMaxWidth()
            .background(ObsidianBlack.copy(alpha = 0.55f))
            .padding(vertical = 8.dp),
        contentPadding = PaddingValues(horizontal = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(friends, key = { it.id }) { friend ->
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { onMessageFriend(friend) }
                    .padding(horizontal = 4.dp, vertical = 2.dp)
                    .testTag("friend_strip_${friend.id}")
            ) {
                Box {
                    CreatorAvatarBadge(
                        initials = friend.initials,
                        accentColor = friend.avatarColor,
                        size = 48.dp,
                        showTricolorRing = true,
                        avatarDrawableRes = friend.avatarDrawableRes
                    )
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .size(12.dp)
                            .clip(CircleShape)
                            .background(SuccessGreen)
                            .border(2.dp, ObsidianBlack, CircleShape)
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = friend.displayName.substringBefore(" "),
                    style = MaterialTheme.typography.labelSmall,
                    color = TricolorWhite,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun FeedTabItem(
    title: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 8.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall.copy(
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
            ),
            color = if (selected) TricolorWhite else TricolorWhite.copy(alpha = 0.62f)
        )
        Spacer(modifier = Modifier.height(4.dp))
        if (selected) {
            TricolorAccentBar(modifier = Modifier.width(30.dp), height = 3.dp)
        } else {
            Spacer(modifier = Modifier.height(3.dp))
        }
    }
}

@Composable
private fun SoundStatusPillButton(
    isSoundEnabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val label = if (isSoundEnabled) stringResource(R.string.feed_sound_on) else stringResource(R.string.feed_sound_off)
    val accentColor = if (isSoundEnabled) NeonCyan else NeonPink

    Box(
        modifier = modifier
            .defaultMinSize(minHeight = 48.dp)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.CenterEnd
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(ObsidianBlack.copy(alpha = 0.72f))
                .border(1.dp, accentColor.copy(alpha = 0.75f), RoundedCornerShape(50))
                .padding(horizontal = 12.dp, vertical = 7.dp)
        ) {
            Icon(
                imageVector = if (isSoundEnabled) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                contentDescription = label,
                tint = accentColor,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = TricolorWhite
            )
        }
    }
}

@Composable
private fun VideoReelPage(
    reel: VideoReel,
    creatorAvatarDrawable: Int?,
    isActive: Boolean,
    isSoundEnabled: Boolean,
    soundActivationTrigger: Int,
    onToggleSound: () -> Unit,
    onEnableSound: () -> Unit,
    onToggleLike: (Boolean) -> Unit,
    onToggleSave: () -> Unit,
    onToggleFollow: () -> Unit,
    onOpenComments: () -> Unit,
    onOpenShare: () -> Unit,
    onHashtagClick: (String) -> Unit
) {
    val context = LocalContext.current
    var isPlaying by remember(reel.id) { mutableStateOf(isActive) }
    var progress by remember(reel.id) { mutableFloatStateOf(0f) }
    var actualDurationMs by remember(reel.id) { mutableIntStateOf(reel.durationSeconds.coerceAtLeast(1) * 1000) }
    var seekRequest by remember(reel.id) { mutableStateOf<Pair<Long, Int>?>(null) }
    var showDoubleTapHeart by remember { mutableStateOf(false) }
    var needsUserSoundInteraction by remember(reel.id) { mutableStateOf(false) }

    // Automatically play when this video becomes active, and pause immediately when swiped away
    LaunchedEffect(isActive) {
        isPlaying = isActive
    }

    val isLocalVideo = remember(reel.localMediaUri) {
        if (reel.localMediaUri == null) false
        else {
            val uri = Uri.parse(reel.localMediaUri)
            val mime = runCatching { context.contentResolver.getType(uri) }.getOrNull()
            mime?.startsWith("video") == true ||
                reel.localMediaUri.contains("video", ignoreCase = true) ||
                reel.localMediaUri.endsWith(".mp4", ignoreCase = true)
        }
    }
    val hasPlayableVideo = reel.videoRawRes != null || !reel.videoUrl.isNullOrBlank() || isLocalVideo

    // Fallback progress ticker only for image-only uploads without an audio/video stream
    LaunchedEffect(isActive, isPlaying, hasPlayableVideo) {
        if (!hasPlayableVideo) {
            val totalDurationMs = reel.durationSeconds.coerceAtLeast(8) * 1000f
            while (isActive && isPlaying) {
                delay(50)
                progress += 50f / totalDurationMs
                if (progress >= 1f) progress = 0f
            }
        }
    }

    LaunchedEffect(showDoubleTapHeart) {
        if (showDoubleTapHeart) {
            delay(700)
            showDoubleTapHeart = false
        }
    }

    val motionTransition = rememberInfiniteTransition(label = "reel_motion")
    val discRotation by motionTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(5500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "disc_spin"
    )

    val effectivelyPlaying = isActive && isPlaying

    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(reel.id) {
                detectTapGestures(
                    onTap = { isPlaying = !isPlaying },
                    onDoubleTap = {
                        showDoubleTapHeart = true
                        onToggleLike(true)
                    }
                )
            }
            .testTag("reel_page_${reel.id}")
    ) {
        // Real TextureView + MediaPlayer video & audio playback surface
        ReelMediaPlayerSurface(
            reelId = reel.id,
            videoRawRes = reel.videoRawRes,
            localMediaUri = reel.localMediaUri,
            videoUrl = reel.videoUrl,
            coverDrawableRes = reel.coverDrawableRes,
            accentColor = reel.accentColor,
            secondaryAccent = reel.secondaryAccent,
            isActive = isActive,
            isPlaying = isPlaying,
            isSoundEnabled = isSoundEnabled,
            soundActivationTrigger = soundActivationTrigger,
            seekRequest = seekRequest,
            onProgressUpdate = { posMs, durMs ->
                actualDurationMs = durMs.coerceAtLeast(1)
                progress = (posMs.toFloat() / actualDurationMs.toFloat()).coerceIn(0f, 1f)
            },
            onNeedsUserSoundInteraction = { needsInteraction ->
                needsUserSoundInteraction = needsInteraction
            },
            onPlaybackError = { /* Error retry pill is rendered inside ReelMediaPlayerSurface */ },
            modifier = Modifier.fillMaxSize()
        )

        val filterTint = when (reel.filterTag) {
            "Mumbai Neon" -> NeonCyan.copy(alpha = 0.14f)
            "Jaipur Gold" -> TricolorSaffron.copy(alpha = 0.16f)
            "Tricolor Pop" -> TricolorGreen.copy(alpha = 0.12f)
            else -> Color.Transparent
        }
        if (filterTint != Color.Transparent) {
            Box(modifier = Modifier.fillMaxSize().background(filterTint))
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colorStops = arrayOf(
                            0.0f to ObsidianBlack.copy(alpha = 0.70f),
                            0.24f to Color.Transparent,
                            0.58f to Color.Transparent,
                            1.0f to ObsidianBlack.copy(alpha = 0.90f)
                        )
                    )
                )
        )

        // Tap to Enable Sound control shown if audio focus / interaction is required
        AnimatedVisibility(
            visible = isActive && isPlaying && needsUserSoundInteraction,
            enter = fadeIn() + scaleIn(),
            exit = fadeOut() + scaleOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 112.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .clip(RoundedCornerShape(50))
                    .background(ObsidianBlack.copy(alpha = 0.85f))
                    .border(1.5.dp, NeonCyan, RoundedCornerShape(50))
                    .clickable(onClick = onEnableSound)
                    .padding(horizontal = 18.dp, vertical = 10.dp)
                    .testTag("tap_to_enable_sound")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                    contentDescription = stringResource(R.string.feed_tap_enable_sound),
                    tint = NeonCyan,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = stringResource(R.string.feed_tap_enable_sound),
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = TricolorWhite
                )
            }
        }

        // Pause State Indicator
        AnimatedVisibility(
            visible = !isPlaying,
            enter = fadeIn() + scaleIn(),
            exit = fadeOut() + scaleOut(),
            modifier = Modifier.align(Alignment.Center)
        ) {
            Box(
                modifier = Modifier
                    .size(74.dp)
                    .clip(CircleShape)
                    .background(ObsidianBlack.copy(alpha = 0.62f))
                    .border(1.5.dp, NeonCyan.copy(alpha = 0.7f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.PlayArrow,
                    contentDescription = "Paused, tap to play",
                    tint = TricolorWhite,
                    modifier = Modifier.size(40.dp)
                )
            }
        }

        // Double-Tap Neon Heart Burst
        AnimatedVisibility(
            visible = showDoubleTapHeart,
            enter = scaleIn(spring(dampingRatio = 0.45f)) + fadeIn(),
            exit = scaleOut() + fadeOut(),
            modifier = Modifier.align(Alignment.Center)
        ) {
            Icon(
                imageVector = Icons.Filled.Favorite,
                contentDescription = null,
                tint = NeonPink,
                modifier = Modifier.size(104.dp)
            )
        }

        // Right Vertical Action Rail
        Column(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 12.dp, bottom = 26.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Box(
                modifier = Modifier.padding(bottom = 6.dp),
                contentAlignment = Alignment.BottomCenter
            ) {
                CreatorAvatarBadge(
                    initials = reel.creatorInitials,
                    accentColor = reel.creatorColor,
                    size = 50.dp,
                    showTricolorRing = true,
                    avatarDrawableRes = creatorAvatarDrawable
                )
                Box(
                    modifier = Modifier
                        .offset(y = 10.dp)
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(if (reel.isFollowingCreator) NeonCyan else NeonPink)
                        .border(1.5.dp, ObsidianBlack, CircleShape)
                        .clickable(onClick = onToggleFollow)
                        .testTag("reel_follow_badge_${reel.id}"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (reel.isFollowingCreator) Icons.Filled.Check else Icons.Filled.Add,
                        contentDescription = if (reel.isFollowingCreator) "Following" else "Follow",
                        tint = if (reel.isFollowingCreator) ObsidianBlack else TricolorWhite,
                        modifier = Modifier.size(15.dp)
                    )
                }
            }

            val heartScale by animateFloatAsState(
                targetValue = if (reel.isLiked) 1.18f else 1f,
                animationSpec = spring(dampingRatio = 0.4f),
                label = "heart_scale"
            )
            ReelActionButton(
                icon = Icons.Filled.Favorite,
                label = formatCompactCount(reel.likesCount),
                tint = if (reel.isLiked) NeonPink else TricolorWhite,
                iconModifier = Modifier.scale(heartScale),
                onClick = { onToggleLike(false) },
                modifier = Modifier.testTag("reel_like_${reel.id}")
            )

            ReelActionButton(
                icon = Icons.Filled.Sms,
                label = formatCompactCount(reel.commentsCount),
                tint = TricolorWhite,
                onClick = onOpenComments,
                modifier = Modifier.testTag("reel_comment_${reel.id}")
            )

            val saveScale by animateFloatAsState(
                targetValue = if (reel.isSaved) 1.15f else 1f,
                animationSpec = spring(dampingRatio = 0.45f),
                label = "save_scale"
            )
            ReelActionButton(
                icon = Icons.Filled.Bookmark,
                label = if (reel.isSaved) "Saved" else "Save",
                tint = if (reel.isSaved) TricolorSaffron else TricolorWhite,
                iconModifier = Modifier.scale(saveScale),
                onClick = onToggleSave,
                modifier = Modifier.testTag("reel_save_${reel.id}")
            )

            ReelActionButton(
                icon = Icons.Filled.Share,
                label = formatCompactCount(reel.sharesCount),
                tint = TricolorWhite,
                onClick = onOpenShare,
                modifier = Modifier.testTag("reel_share_${reel.id}")
            )

            Box(
                modifier = Modifier
                    .size(44.dp)
                    .rotate(if (effectivelyPlaying) discRotation else 0f)
                    .clip(CircleShape)
                    .background(ObsidianElevated)
                    .border(
                        width = 2.dp,
                        brush = Brush.sweepGradient(listOf(TricolorSaffron, NeonCyan, NeonPink, TricolorGreen, TricolorSaffron)),
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.MusicNote,
                    contentDescription = "Audio disc",
                    tint = TricolorWhite,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        // Bottom-Left Creator, Playback State & Caption Info
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth(0.76f)
                .padding(start = 16.dp, bottom = 26.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = reel.creatorHandle,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = TricolorWhite
                )
                if (reel.isCreatorVerified) {
                    Icon(
                        imageVector = Icons.Rounded.Verified,
                        contentDescription = "Verified",
                        tint = NeonCyan,
                        modifier = Modifier.size(16.dp)
                    )
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(
                            if (reel.isFollowingCreator) ObsidianElevated.copy(alpha = 0.85f)
                            else NeonPink.copy(alpha = 0.9f)
                        )
                        .border(
                            1.dp,
                            if (reel.isFollowingCreator) NeonCyan.copy(alpha = 0.5f) else Color.Transparent,
                            RoundedCornerShape(50)
                        )
                        .clickable(onClick = onToggleFollow)
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                        .testTag("reel_inline_follow_${reel.id}")
                ) {
                    Text(
                        text = if (reel.isFollowingCreator) stringResource(R.string.feed_following)
                        else stringResource(R.string.feed_follow),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = TricolorWhite
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Filled.LocationOn,
                    contentDescription = null,
                    tint = TricolorSaffron,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                val displayTotalSeconds = if (hasPlayableVideo) (actualDurationMs / 1000).coerceAtLeast(1) else reel.durationSeconds
                val elapsed = (progress * displayTotalSeconds).toInt().coerceIn(0, displayTotalSeconds)
                Text(
                    text = "${reel.locationTag} • ${formatTimer(elapsed)} / ${formatTimer(displayTotalSeconds)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = reel.caption,
                style = MaterialTheme.typography.bodyMedium,
                color = TricolorWhite,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(6.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                reel.hashtags.take(3).forEach { tag ->
                    Text(
                        text = tag,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = NeonCyan,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .clickable { onHashtagClick(tag.removePrefix("#")) }
                            .padding(vertical = 2.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .clip(RoundedCornerShape(50))
                        .background(ObsidianBlack.copy(alpha = 0.62f))
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                ) {
                    AnimatedEqualizerBars(isPlaying = effectivelyPlaying && isSoundEnabled)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = reel.audioTrack,
                        style = MaterialTheme.typography.labelSmall,
                        color = TricolorWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Box(
                    modifier = Modifier
                        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                        .clickable(onClick = onToggleSound)
                        .testTag("reel_mute_toggle_${reel.id}"),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(ObsidianBlack.copy(alpha = 0.70f))
                            .border(
                                width = 1.dp,
                                color = if (isSoundEnabled) NeonCyan.copy(alpha = 0.6f) else NeonPink.copy(alpha = 0.6f),
                                shape = CircleShape
                            )
                            .padding(7.dp)
                    ) {
                        Icon(
                            imageVector = if (isSoundEnabled) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                            contentDescription = if (isSoundEnabled) stringResource(R.string.feed_sound_on) else stringResource(R.string.feed_sound_off),
                            tint = if (isSoundEnabled) NeonCyan else NeonPink,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }

        // Interactive Bottom Progress Scrubber
        SeekableNeonProgressBar(
            progress = progress,
            onSeek = { ratio ->
                progress = ratio
                if (hasPlayableVideo) {
                    seekRequest = System.nanoTime() to (ratio * actualDurationMs).toInt()
                }
            },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
        )
    }
}

@Composable
private fun AnimatedEqualizerBars(isPlaying: Boolean) {
    val transition = rememberInfiniteTransition(label = "eq_bars")
    val bar1 by transition.animateFloat(
        initialValue = 0.35f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(tween(420, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "eq1"
    )
    val bar2 by transition.animateFloat(
        initialValue = 0.9f,
        targetValue = 0.3f,
        animationSpec = infiniteRepeatable(tween(340, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "eq2"
    )
    val bar3 by transition.animateFloat(
        initialValue = 0.45f,
        targetValue = 0.95f,
        animationSpec = infiniteRepeatable(tween(500, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "eq3"
    )

    if (!isPlaying) {
        Icon(
            imageVector = Icons.Filled.Pause,
            contentDescription = "Paused",
            tint = TextMuted,
            modifier = Modifier.size(14.dp)
        )
    } else {
        Row(
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.Bottom,
            modifier = Modifier.height(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .width(2.5.dp)
                    .height((12f * bar1).dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(NeonCyan)
            )
            Box(
                modifier = Modifier
                    .width(2.5.dp)
                    .height((12f * bar2).dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(NeonPink)
            )
            Box(
                modifier = Modifier
                    .width(2.5.dp)
                    .height((12f * bar3).dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(TricolorSaffron)
            )
        }
    }
}

@Composable
private fun SeekableNeonProgressBar(
    progress: Float,
    onSeek: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    var barWidthPx by remember { mutableFloatStateOf(1f) }
    val clamped = progress.coerceIn(0f, 1f)

    Box(
        modifier = modifier
            .height(14.dp)
            .onSizeChanged { size -> barWidthPx = size.width.toFloat().coerceAtLeast(1f) }
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    onSeek((offset.x / barWidthPx).coerceIn(0f, 1f))
                }
            }
            .pointerInput(Unit) {
                detectHorizontalDragGestures { change, _ ->
                    change.consume()
                    onSeek((change.position.x / barWidthPx).coerceIn(0f, 1f))
                }
            },
        contentAlignment = Alignment.BottomStart
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(3.dp)
                .background(Color.White.copy(alpha = 0.18f))
        )
        Box(
            modifier = Modifier
                .fillMaxWidth(clamped)
                .height(3.dp)
                .background(Brush.horizontalGradient(listOf(NeonCyan, NeonPink)))
        )
    }
}


private fun formatTimer(totalSeconds: Int): String {
    val mins = totalSeconds / 60
    val secs = totalSeconds % 60
    return String.format("%d:%02d", mins, secs)
}

@Composable
private fun ReelActionButton(
    icon: ImageVector,
    label: String,
    tint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    iconModifier: Modifier = Modifier
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 4.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = tint,
            modifier = iconModifier.size(32.dp)
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
            color = TricolorWhite
        )
    }
}

@Composable
private fun EmptyFeedState(
    tab: FeedTab,
    onSwitchToForYou: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = Icons.Filled.Group,
            contentDescription = null,
            tint = NeonCyan,
            modifier = Modifier.size(44.dp)
        )
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = if (tab == FeedTab.FRIENDS) "No friend reels right now" else "Your Following feed is quiet",
            style = MaterialTheme.typography.titleLarge,
            color = TextPrimary
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "Follow Indian creators on For You or Explore to see their latest reels here.",
            style = MaterialTheme.typography.bodyMedium,
            color = TextMuted
        )
        Spacer(modifier = Modifier.height(16.dp))
        Button(
            onClick = onSwitchToForYou,
            colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = ObsidianBlack),
            shape = RoundedCornerShape(14.dp)
        ) {
            Text("Discover on For You", fontWeight = FontWeight.Bold)
        }
    }
}
