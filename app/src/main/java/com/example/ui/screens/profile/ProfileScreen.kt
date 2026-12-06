package com.example.ui.screens.profile

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.model.ProfileTab
import com.example.model.UserProfile
import com.example.model.VideoReel
import com.example.ui.components.CreatorAvatarBadge
import com.example.ui.components.IndiaTricolorBadgePill
import com.example.ui.components.TricolorAccentBar
import com.example.ui.components.formatCompactCount
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonPink
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceVariant
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TricolorSaffron
import com.example.ui.theme.TricolorWhite

@Composable
fun ProfileScreen(
    userProfile: UserProfile,
    allReels: List<VideoReel>,
    selectedTab: ProfileTab,
    onSelectTab: (ProfileTab) -> Unit,
    onUpdateProfilePhoto: (String?) -> Unit,
    onUpdateProfile: (String, String, String, String) -> Unit,
    onOpenReel: (String) -> Unit,
    onOpenFriends: () -> Unit,
    onCreateReelClick: () -> Unit,
    onShareProfile: () -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showEditSheet by remember { mutableStateOf(false) }

    val avatarPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onUpdateProfilePhoto(uri.toString())
        }
    }

    val userVideos = remember(allReels, userProfile.id) {
        allReels.filter { it.creatorId == userProfile.id }
    }
    val likedVideos = remember(allReels) {
        allReels.filter { it.isLiked }
    }
    val savedVideos = remember(allReels) {
        allReels.filter { it.isSaved }
    }

    val displayedReels = when (selectedTab) {
        ProfileTab.VIDEOS -> userVideos
        ProfileTab.LIKED -> likedVideos
        ProfileTab.SAVED -> savedVideos
    }

    val initials = remember(userProfile.displayName) {
        userProfile.displayName
            .split(" ")
            .filter { it.isNotBlank() }
            .take(2)
            .joinToString("") { it.first().uppercase() }
            .ifBlank { "SC" }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBlack)
            .statusBarsPadding(),
        contentPadding = PaddingValues(bottom = 24.dp)
    ) {
        // Top Header Bar
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(
                    onClick = onOpenFriends,
                    modifier = Modifier.testTag("profile_friends_button")
                ) {
                    Icon(Icons.Filled.PersonAdd, contentDescription = "Find Friends", tint = NeonCyan)
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = userProfile.handle,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = TextPrimary
                    )
                    if (userProfile.isGuestPreview) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(TricolorSaffron.copy(alpha = 0.2f))
                                .padding(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = "Guest",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = TricolorSaffron
                            )
                        }
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onShareProfile,
                        modifier = Modifier.testTag("profile_share_button")
                    ) {
                        Icon(Icons.Filled.Share, contentDescription = "Share profile", tint = TextPrimary)
                    }
                    IconButton(
                        onClick = onSignOut,
                        modifier = Modifier.testTag("profile_signout_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = "Switch account or sign out", tint = NeonPink)
                    }
                }
            }
        }

        // Profile Photo + Name + Stats + Bio + Actions
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .clickable {
                            avatarPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        }
                        .testTag("profile_avatar_picker")
                ) {
                    CreatorAvatarBadge(
                        initials = initials,
                        accentColor = userProfile.avatarColor,
                        size = 98.dp,
                        showTricolorRing = true,
                        photoUri = userProfile.avatarPhotoUri,
                        avatarDrawableRes = userProfile.avatarDrawableRes
                    )
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(NeonCyan)
                            .border(2.dp, ObsidianBlack, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CameraAlt,
                            contentDescription = "Change profile photo",
                            tint = ObsidianBlack,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = userProfile.displayName,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = TextPrimary
                )

                Spacer(modifier = Modifier.height(6.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IndiaTricolorBadgePill(label = "CREATOR")
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.LocationOn, contentDescription = null, tint = TricolorSaffron, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(userProfile.city, style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Following | Followers | Likes
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(ObsidianSurfaceVariant)
                        .border(1.dp, ObsidianBorder, RoundedCornerShape(18.dp))
                        .padding(vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ProfileStatItem(count = formatCompactCount(userProfile.followingCount), label = stringResource(R.string.profile_following))
                    Box(modifier = Modifier.width(1.dp).height(28.dp).background(ObsidianBorder))
                    ProfileStatItem(count = formatCompactCount(userProfile.followersCount), label = stringResource(R.string.profile_followers))
                    Box(modifier = Modifier.width(1.dp).height(28.dp).background(ObsidianBorder))
                    ProfileStatItem(count = formatCompactCount(userProfile.totalLikesCount), label = stringResource(R.string.profile_likes))
                }

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = userProfile.bio,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedButton(
                        onClick = { showEditSheet = true },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("profile_edit_button"),
                        shape = RoundedCornerShape(14.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, NeonCyan.copy(alpha = 0.65f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = TextPrimary)
                    ) {
                        Icon(Icons.Filled.Edit, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.profile_edit), fontWeight = FontWeight.SemiBold)
                    }

                    Button(
                        onClick = onCreateReelClick,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("profile_create_reel_button"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = NeonPink, contentColor = TricolorWhite)
                    ) {
                        Text("+ New Reel", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Tabs: Videos | Liked | Saved
        item {
            Spacer(modifier = Modifier.height(20.dp))
            Row(modifier = Modifier.fillMaxWidth()) {
                ProfileTabButton(
                    icon = Icons.Filled.GridOn,
                    label = "Videos (${userVideos.size})",
                    selected = selectedTab == ProfileTab.VIDEOS,
                    onClick = { onSelectTab(ProfileTab.VIDEOS) },
                    modifier = Modifier.weight(1f).testTag("profile_tab_videos")
                )
                ProfileTabButton(
                    icon = Icons.Filled.Favorite,
                    label = "Liked (${likedVideos.size})",
                    selected = selectedTab == ProfileTab.LIKED,
                    onClick = { onSelectTab(ProfileTab.LIKED) },
                    modifier = Modifier.weight(1f).testTag("profile_tab_liked")
                )
                ProfileTabButton(
                    icon = Icons.Filled.Bookmark,
                    label = "Saved (${savedVideos.size})",
                    selected = selectedTab == ProfileTab.SAVED,
                    onClick = { onSelectTab(ProfileTab.SAVED) },
                    modifier = Modifier.weight(1f).testTag("profile_tab_saved")
                )
            }
            HorizontalDivider(color = ObsidianBorder)
        }

        // Video Grid
        item {
            if (displayedReels.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(36.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = when (selectedTab) {
                            ProfileTab.VIDEOS -> "No reels posted yet. Tap + New Reel to create one!"
                            ProfileTab.LIKED -> "Reels you like on For You will appear here."
                            ProfileTab.SAVED -> "Bookmark your favorite reels to watch anytime."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextMuted,
                        textAlign = TextAlign.Center
                    )
                }
            } else {
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 2.dp)
                ) {
                    val columns = if (maxWidth >= 600.dp) 4 else 3
                    val rows = displayedReels.chunked(columns)
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        rows.forEach { rowItems ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                rowItems.forEach { reel ->
                                    ProfileGridTile(
                                        reel = reel,
                                        onClick = { onOpenReel(reel.id) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                repeat(columns - rowItems.size) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showEditSheet) {
        EditProfileBottomSheet(
            profile = userProfile,
            onPickPhoto = {
                avatarPickerLauncher.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
            },
            onDismiss = { showEditSheet = false },
            onSave = { name, handle, bio, city ->
                onUpdateProfile(name, handle, bio, city)
                showEditSheet = false
            }
        )
    }
}

@Composable
private fun ProfileStatItem(count: String, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = count,
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            color = TextPrimary
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = TextMuted
        )
    }
}

@Composable
private fun ProfileTabButton(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clickable(onClick = onClick)
            .padding(top = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (selected) NeonCyan else TextMuted,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = if (selected) TextPrimary else TextMuted
            )
        }
        Spacer(modifier = Modifier.height(10.dp))
        if (selected) {
            TricolorAccentBar(modifier = Modifier.fillMaxWidth(0.75f), height = 2.5.dp)
        } else {
            Spacer(modifier = Modifier.height(2.5.dp))
        }
    }
}

@Composable
private fun ProfileGridTile(
    reel: VideoReel,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .aspectRatio(0.72f)
            .background(ObsidianSurfaceVariant)
            .clickable(onClick = onClick)
            .testTag("profile_grid_reel_${reel.id}")
    ) {
        when {
            reel.localMediaUri != null -> {
                AsyncImage(
                    model = reel.localMediaUri,
                    contentDescription = reel.caption,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            reel.coverDrawableRes != null -> {
                Image(
                    painter = painterResource(id = reel.coverDrawableRes),
                    contentDescription = reel.caption,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            else -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    NeonCyan.copy(alpha = 0.42f),
                                    ObsidianBlack,
                                    NeonPink.copy(alpha = 0.42f)
                                )
                            )
                        )
                )
            }
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(listOf(Color.Transparent, ObsidianBlack.copy(alpha = 0.72f)))
                )
        )
        Row(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Filled.PlayArrow,
                contentDescription = null,
                tint = TricolorWhite,
                modifier = Modifier.size(14.dp)
            )
            Spacer(modifier = Modifier.width(2.dp))
            Text(
                text = reel.viewsLabel,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = TricolorWhite
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EditProfileBottomSheet(
    profile: UserProfile,
    onPickPhoto: () -> Unit,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var name by remember { mutableStateOf(profile.displayName) }
    var handle by remember { mutableStateOf(profile.handle) }
    var bio by remember { mutableStateOf(profile.bio) }
    var city by remember { mutableStateOf(profile.city) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = ObsidianSurface,
        contentColor = TextPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Edit Profile",
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary
                )
                OutlinedButton(
                    onClick = onPickPhoto,
                    shape = RoundedCornerShape(12.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, NeonPink.copy(alpha = 0.6f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = NeonPink)
                ) {
                    Icon(Icons.Filled.CameraAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Change Photo", style = MaterialTheme.typography.labelMedium)
                }
            }

            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Display Name") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("edit_profile_name"),
                shape = RoundedCornerShape(14.dp),
                colors = editFieldColors()
            )
            OutlinedTextField(
                value = handle,
                onValueChange = { handle = it },
                label = { Text("Username / Handle") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("edit_profile_handle"),
                shape = RoundedCornerShape(14.dp),
                colors = editFieldColors()
            )
            OutlinedTextField(
                value = city,
                onValueChange = { city = it },
                label = { Text("City / State") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("edit_profile_city"),
                shape = RoundedCornerShape(14.dp),
                colors = editFieldColors()
            )
            OutlinedTextField(
                value = bio,
                onValueChange = { bio = it },
                label = { Text("Bio") },
                maxLines = 3,
                modifier = Modifier.fillMaxWidth().testTag("edit_profile_bio"),
                shape = RoundedCornerShape(14.dp),
                colors = editFieldColors()
            )

            Spacer(modifier = Modifier.height(4.dp))
            Button(
                onClick = { onSave(name, handle, bio, city) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("edit_profile_save_button"),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = ObsidianBlack)
            ) {
                Text("Save Changes", fontWeight = FontWeight.Bold)
            }
            Spacer(modifier = Modifier.height(10.dp))
        }
    }
}

@Composable
private fun editFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = NeonCyan,
    unfocusedBorderColor = ObsidianBorder,
    focusedContainerColor = ObsidianSurfaceVariant,
    unfocusedContainerColor = ObsidianSurfaceVariant,
    focusedTextColor = TextPrimary,
    unfocusedTextColor = TextPrimary
)
