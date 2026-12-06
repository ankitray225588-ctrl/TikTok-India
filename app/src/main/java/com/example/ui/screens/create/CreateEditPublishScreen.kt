package com.example.ui.screens.create

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Tag
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RangeSlider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.firebase.GoogleSignInButton
import com.example.model.CreateDraft
import com.example.model.UploadProgressState
import com.example.ui.components.ReelMediaPlayerSurface
import com.example.ui.components.TricolorAccentBar
import com.example.ui.theme.ErrorRose
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonPink
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceVariant
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TricolorGreen
import com.example.ui.theme.TricolorSaffron
import com.example.ui.theme.TricolorWhite
import com.google.firebase.auth.FirebaseUser
import java.io.File

@Composable
fun CreateEditVideoScreen(
    draft: CreateDraft,
    coverFramePaths: List<String>,
    onBackToCamera: () -> Unit,
    onReplaceVideoUri: (String) -> Unit,
    onRemoveVideo: () -> Unit,
    onOpenMusicSheet: () -> Unit,
    onUpdateFilter: (String) -> Unit,
    onUpdateTrimRange: (Long, Long) -> Unit,
    onSelectCoverFrame: (Int, Long) -> Unit,
    onPickCustomCoverUri: (String) -> Unit,
    onNextToPublish: () -> Unit,
    modifier: Modifier = Modifier
) {
    val replaceVideoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) onReplaceVideoUri(uri.toString())
    }
    val customCoverLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) onPickCustomCoverUri(uri.toString())
    }

    var isPlaying by remember { mutableStateOf(true) }
    var isSoundOn by remember { mutableStateOf(true) }
    var soundTrigger by remember { mutableIntStateOf(0) }
    var currentPosMs by remember { mutableIntStateOf(0) }
    var seekRequest by remember { mutableStateOf<Pair<Long, Int>?>(null) }
    var seekSeq by remember { mutableIntStateOf(0) }

    val filters = remember { listOf("Original", "Mumbai Neon", "Jaipur Gold", "Tricolor Pop") }
    val activeVideoUri = draft.activeVideoUriString
    val totalDurationMs = draft.mediaDurationMs.coerceAtLeast(1000L)
    val effectiveTrimEnd = if (draft.trimEndMs > draft.trimStartMs) draft.trimEndMs else totalDurationMs

    LaunchedEffect(activeVideoUri, draft.trimStartMs) {
        if (activeVideoUri != null && draft.trimStartMs > 0L) {
            seekSeq++
            seekRequest = seekSeq.toLong() to draft.trimStartMs.toInt()
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBlack)
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onBackToCamera,
                    modifier = Modifier.testTag("create_edit_back_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back to camera", tint = TextPrimary)
                }
                Column {
                    Text(
                        text = "Edit & Trim Video",
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary
                    )
                    TricolorAccentBar(modifier = Modifier.width(64.dp), height = 3.dp)
                }
            }

            Button(
                onClick = onNextToPublish,
                enabled = activeVideoUri != null,
                colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = ObsidianBlack),
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                modifier = Modifier.testTag("create_edit_top_next_button")
            ) {
                Text(stringResource(R.string.create_next), fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.width(4.dp))
                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(16.dp))
            }
        }

        // Video Player Preview Box
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(310.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(ObsidianSurfaceVariant)
                .border(1.5.dp, Brush.linearGradient(listOf(NeonCyan, NeonPink)), RoundedCornerShape(20.dp))
                .clickable { isPlaying = !isPlaying }
        ) {
            if (activeVideoUri != null) {
                val previewCover = draft.customCoverUri ?: coverFramePaths.getOrNull(draft.selectedCoverFrameIndex)
                ReelMediaPlayerSurface(
                    reelId = "draft_editor_preview",
                    videoRawRes = null,
                    localMediaUri = previewCover,
                    videoUrl = activeVideoUri,
                    coverDrawableRes = null,
                    accentColor = NeonCyan,
                    secondaryAccent = NeonPink,
                    isActive = isPlaying,
                    isPlaying = isPlaying,
                    isSoundEnabled = isSoundOn,
                    soundActivationTrigger = soundTrigger,
                    seekRequest = seekRequest,
                    onProgressUpdate = { posMs, _ ->
                        currentPosMs = posMs
                        if (effectiveTrimEnd in 1000L until totalDurationMs && posMs >= effectiveTrimEnd) {
                            seekSeq++
                            seekRequest = seekSeq.toLong() to draft.trimStartMs.toInt()
                        }
                    },
                    onNeedsUserSoundInteraction = {},
                    onPlaybackError = {},
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("No video selected", color = TextSecondary)
                }
            }

            val filterTint = when (draft.filterName) {
                "Mumbai Neon" -> NeonCyan.copy(alpha = 0.14f)
                "Jaipur Gold" -> TricolorSaffron.copy(alpha = 0.16f)
                "Tricolor Pop" -> TricolorGreen.copy(alpha = 0.12f)
                else -> Color.Transparent
            }
            if (filterTint != Color.Transparent) {
                Box(modifier = Modifier.fillMaxSize().background(filterTint))
            }

            // Play / Pause state pill
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(10.dp)
                    .clip(RoundedCornerShape(50))
                    .background(ObsidianBlack.copy(alpha = 0.72f))
                    .padding(horizontal = 10.dp, vertical = 5.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                        contentDescription = if (isPlaying) "Pause preview" else "Play preview",
                        tint = NeonCyan,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = formatMs(currentPosMs.toLong()) + " / " + formatMs(totalDurationMs),
                        style = MaterialTheme.typography.labelSmall,
                        color = TricolorWhite
                    )
                }
            }

            // Sound toggle button
            IconButton(
                onClick = {
                    isSoundOn = !isSoundOn
                    if (isSoundOn) soundTrigger++
                },
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(8.dp)
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(ObsidianBlack.copy(alpha = 0.72f))
                    .testTag("create_edit_sound_toggle")
            ) {
                Icon(
                    imageVector = if (isSoundOn) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                    contentDescription = if (isSoundOn) "Mute preview" else "Unmute preview",
                    tint = if (isSoundOn) NeonCyan else NeonPink,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        // Replace / Remove / Music Action Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = {
                    replaceVideoLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                    )
                },
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.55f)),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = NeonCyan),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp).testTag("create_replace_video_button")
            ) {
                Icon(Icons.Filled.SwapHoriz, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Replace", style = MaterialTheme.typography.labelMedium, maxLines = 1)
            }

            OutlinedButton(
                onClick = onOpenMusicSheet,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, TricolorSaffron.copy(alpha = 0.55f)),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = TricolorSaffron),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                modifier = Modifier.weight(1.2f).defaultMinSize(minHeight = 48.dp).testTag("create_edit_music_button")
            ) {
                Icon(Icons.Filled.MusicNote, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = draft.selectedSound.substringBefore(" •"),
                    style = MaterialTheme.typography.labelMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            OutlinedButton(
                onClick = onRemoveVideo,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, ErrorRose.copy(alpha = 0.6f)),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = ErrorRose),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                modifier = Modifier.weight(0.9f).defaultMinSize(minHeight = 48.dp).testTag("create_remove_video_button")
            ) {
                Icon(Icons.Filled.DeleteOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Remove", style = MaterialTheme.typography.labelMedium, maxLines = 1)
            }
        }

        // Video Trimmer
        if (totalDurationMs > 1500L) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(ObsidianSurface)
                    .border(1.dp, ObsidianBorder, RoundedCornerShape(16.dp))
                    .padding(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.ContentCut, contentDescription = null, tint = NeonPink, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Trim Clip", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                    }
                    Text(
                        text = "${formatMs(draft.trimStartMs)} – ${formatMs(effectiveTrimEnd)} (${((effectiveTrimEnd - draft.trimStartMs) / 1000L).coerceAtLeast(1L)}s)",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = NeonCyan
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                RangeSlider(
                    value = draft.trimStartMs.toFloat().coerceIn(0f, totalDurationMs.toFloat())..
                        effectiveTrimEnd.toFloat().coerceIn(0f, totalDurationMs.toFloat()),
                    onValueChange = { range ->
                        val minWindow = 1000f
                        var newStart = range.start.coerceIn(0f, totalDurationMs.toFloat() - minWindow)
                        var newEnd = range.endInclusive.coerceIn(newStart + minWindow, totalDurationMs.toFloat())
                        onUpdateTrimRange(newStart.toLong(), newEnd.toLong())
                    },
                    valueRange = 0f..totalDurationMs.toFloat(),
                    colors = SliderDefaults.colors(
                        thumbColor = NeonCyan,
                        activeTrackColor = NeonPink,
                        inactiveTrackColor = ObsidianElevated
                    ),
                    modifier = Modifier.testTag("create_trim_slider")
                )
            }
        }

        // Cover Frame Picker
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(ObsidianSurface)
                .border(1.dp, ObsidianBorder, RoundedCornerShape(16.dp))
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Select Video Cover", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(ObsidianElevated)
                        .border(1.dp, NeonCyan.copy(alpha = 0.5f), RoundedCornerShape(50))
                        .clickable {
                            customCoverLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        }
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                        .testTag("create_custom_cover_button"),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Filled.Image, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Custom Cover", style = MaterialTheme.typography.labelSmall, color = NeonCyan)
                }
            }

            if (coverFramePaths.isNotEmpty()) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    itemsIndexed(coverFramePaths) { index, path ->
                        val selected = draft.customCoverUri == null && draft.selectedCoverFrameIndex == index
                        Box(
                            modifier = Modifier
                                .width(64.dp)
                                .aspectRatio(0.72f)
                                .clip(RoundedCornerShape(10.dp))
                                .border(
                                    width = if (selected) 2.5.dp else 1.dp,
                                    color = if (selected) NeonCyan else ObsidianBorder,
                                    shape = RoundedCornerShape(10.dp)
                                )
                                .clickable {
                                    val timeMs = (totalDurationMs * index) / coverFramePaths.size.coerceAtLeast(1)
                                    onSelectCoverFrame(index, timeMs)
                                }
                                .testTag("cover_frame_$index")
                        ) {
                            AsyncImage(
                                model = File(path),
                                contentDescription = "Cover frame ${index + 1}",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                }
            } else {
                Text(
                    text = if (draft.customCoverUri != null) "Custom cover selected." else "Using automatic video thumbnail.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }
        }

        // Visual Filter Chips
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            itemsIndexed(filters) { _, filter ->
                val selected = draft.filterName == filter
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(if (selected) NeonPink else ObsidianSurfaceVariant)
                        .border(1.dp, if (selected) NeonPink else ObsidianBorder, RoundedCornerShape(50))
                        .clickable { onUpdateFilter(filter) }
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = filter,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = TricolorWhite
                    )
                }
            }
        }

        Button(
            onClick = onNextToPublish,
            enabled = activeVideoUri != null,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .testTag("create_edit_next_button"),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = ObsidianBlack)
        ) {
            Text("Next • Add Caption & Publish", fontWeight = FontWeight.Bold)
        }
        Spacer(modifier = Modifier.height(10.dp))
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CreatePublishScreen(
    draft: CreateDraft,
    coverFramePaths: List<String>,
    uploadState: UploadProgressState,
    firebaseUser: FirebaseUser?,
    onBackToEdit: () -> Unit,
    onUpdateCaption: (String) -> Unit,
    onAddHashtag: (String) -> Unit,
    onRemoveHashtag: (String) -> Unit,
    onUpdatePrivacy: (String) -> Unit,
    onToggleComments: (Boolean) -> Unit,
    onToggleDuet: (Boolean) -> Unit,
    onGoogleSignInSuccess: (FirebaseUser) -> Unit,
    onGoogleSignInError: (String) -> Unit,
    onSaveDraft: () -> Unit,
    onPostToCloud: () -> Unit,
    onDismissUploadState: () -> Unit,
    modifier: Modifier = Modifier
) {
    val quickTags = remember { listOf("#TikTokIndia", "#DesiVibes", "#BharatCreators", "#Trending", "#MadeInIndia") }
    val privacyOptions = remember { listOf("Everyone", "Friends", "Only Me") }
    var tagInput by remember { mutableStateOf("") }
    val isUploading = uploadState is UploadProgressState.Preparing || uploadState is UploadProgressState.Uploading

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBlack)
            .statusBarsPadding()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBackToEdit,
                enabled = !isUploading,
                modifier = Modifier.testTag("create_preview_back")
            ) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back to edit", tint = TextPrimary)
            }
            Column {
                Text(
                    text = "Post Reel",
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary
                )
                TricolorAccentBar(modifier = Modifier.width(64.dp), height = 3.dp)
            }
        }

        // Cover Thumbnail + Video Description
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.Top
        ) {
            val coverPath = coverFramePaths.getOrNull(draft.selectedCoverFrameIndex)
            Box(
                modifier = Modifier
                    .width(108.dp)
                    .aspectRatio(0.68f)
                    .clip(RoundedCornerShape(16.dp))
                    .background(ObsidianSurfaceVariant)
                    .border(1.5.dp, Brush.verticalGradient(listOf(NeonCyan, NeonPink)), RoundedCornerShape(16.dp))
            ) {
                when {
                    !draft.customCoverUri.isNullOrBlank() -> {
                        AsyncImage(
                            model = draft.customCoverUri,
                            contentDescription = "Custom video cover",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    !coverPath.isNullOrBlank() -> {
                        AsyncImage(
                            model = File(coverPath),
                            contentDescription = "Selected cover frame",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
                val sec = if (draft.trimEndMs > draft.trimStartMs) {
                    ((draft.trimEndMs - draft.trimStartMs) / 1000L).coerceAtLeast(1L)
                } else {
                    (draft.mediaDurationMs / 1000L).coerceAtLeast(draft.recordedSeconds.toLong().coerceAtLeast(1L))
                }
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .background(ObsidianBlack.copy(alpha = 0.78f))
                        .padding(6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "${draft.filterName} • ${sec}s",
                        style = MaterialTheme.typography.labelSmall,
                        color = NeonCyan
                    )
                }
            }

            OutlinedTextField(
                value = draft.caption,
                onValueChange = onUpdateCaption,
                enabled = !isUploading,
                modifier = Modifier
                    .weight(1f)
                    .height(160.dp)
                    .testTag("create_caption_input"),
                label = { Text("Video Description") },
                placeholder = { Text("Describe your reel...", color = TextMuted) },
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = NeonCyan,
                    unfocusedBorderColor = ObsidianBorder,
                    focusedContainerColor = ObsidianSurfaceVariant,
                    unfocusedContainerColor = ObsidianSurfaceVariant,
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary
                )
            )
        }

        // Hashtag Editor
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Hashtags", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = tagInput,
                    onValueChange = { tagInput = it },
                    enabled = !isUploading,
                    placeholder = { Text("Add tag (e.g. Mumbai)", color = TextMuted) },
                    leadingIcon = { Icon(Icons.Filled.Tag, contentDescription = null, tint = NeonCyan) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f).testTag("create_hashtag_input"),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = NeonCyan,
                        unfocusedBorderColor = ObsidianBorder,
                        focusedContainerColor = ObsidianSurfaceVariant,
                        unfocusedContainerColor = ObsidianSurfaceVariant,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    )
                )
                Button(
                    onClick = {
                        if (tagInput.isNotBlank()) {
                            onAddHashtag(tagInput)
                            tagInput = ""
                        }
                    },
                    enabled = !isUploading && tagInput.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = ObsidianBlack),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.height(52.dp).testTag("create_add_hashtag_button")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = "Add hashtag")
                }
            }

            if (draft.hashtags.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    draft.hashtags.forEach { tag ->
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(NeonCyan.copy(alpha = 0.16f))
                                .border(1.dp, NeonCyan.copy(alpha = 0.6f), RoundedCornerShape(50))
                                .clickable(enabled = !isUploading) { onRemoveHashtag(tag) }
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(tag, style = MaterialTheme.typography.labelMedium, color = NeonCyan)
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(Icons.Filled.Close, contentDescription = "Remove $tag", tint = NeonCyan, modifier = Modifier.size(14.dp))
                        }
                    }
                }
            }

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                itemsIndexed(quickTags) { _, tag ->
                    if (!draft.hashtags.contains(tag)) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(ObsidianSurfaceVariant)
                                .border(1.dp, ObsidianBorder, RoundedCornerShape(50))
                                .clickable(enabled = !isUploading) { onAddHashtag(tag) }
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text("+ $tag", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                        }
                    }
                }
            }
        }

        // Privacy Selector
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Privacy Settings", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                privacyOptions.forEach { option ->
                    val selected = draft.privacy == option
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (selected) NeonCyan else ObsidianSurfaceVariant)
                            .border(1.dp, if (selected) NeonCyan else ObsidianBorder, RoundedCornerShape(12.dp))
                            .clickable(enabled = !isUploading) { onUpdatePrivacy(option) }
                            .padding(horizontal = 14.dp, vertical = 10.dp)
                            .testTag("privacy_$option")
                    ) {
                        Text(
                            text = option,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (selected) ObsidianBlack else TextPrimary
                        )
                    }
                }
            }
        }

        // Interaction Toggles
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(ObsidianSurface)
                .border(1.dp, ObsidianBorder, RoundedCornerShape(16.dp))
                .padding(horizontal = 14.dp, vertical = 8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Allow comments", style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                Switch(
                    checked = draft.allowComments,
                    enabled = !isUploading,
                    onCheckedChange = onToggleComments,
                    colors = SwitchDefaults.colors(checkedThumbColor = ObsidianBlack, checkedTrackColor = NeonCyan)
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Allow Duet & Stitch", style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                Switch(
                    checked = draft.allowDuet,
                    enabled = !isUploading,
                    onCheckedChange = onToggleDuet,
                    colors = SwitchDefaults.colors(checkedThumbColor = ObsidianBlack, checkedTrackColor = NeonPink)
                )
            }
        }

        // Firebase Authentication Status / Inline Google Sign-In Gate
        if (firebaseUser == null) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(TricolorSaffron.copy(alpha = 0.1f))
                    .border(1.dp, TricolorSaffron.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Google Sign-In Required for Cloud Upload",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = TricolorSaffron
                )
                Text(
                    text = "Sign in with Google to upload videos to Firebase Cloud Storage and save metadata to Firestore.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
                GoogleSignInButton(
                    onAuthSuccess = onGoogleSignInSuccess,
                    onAuthError = onGoogleSignInError,
                    label = "Sign in with Google to Publish"
                )
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(SuccessGreen.copy(alpha = 0.12f))
                    .border(1.dp, SuccessGreen.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = SuccessGreen, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Cloud ready: ${firebaseUser.email ?: firebaseUser.displayName ?: "Google Account"}",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // Honest Real-Time Upload Progress / Error / Success Banner
        UploadStatusCard(
            uploadState = uploadState,
            onDismiss = onDismissUploadState
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedButton(
                onClick = onSaveDraft,
                enabled = !isUploading,
                modifier = Modifier
                    .weight(1f)
                    .height(52.dp)
                    .testTag("create_save_draft_button"),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, ObsidianBorder),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = TextPrimary)
            ) {
                Text(stringResource(R.string.create_save_draft))
            }

            Button(
                onClick = onPostToCloud,
                enabled = !isUploading && draft.activeVideoUriString != null,
                modifier = Modifier
                    .weight(1f)
                    .height(52.dp)
                    .testTag("create_post_reel_button"),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = NeonPink,
                    contentColor = TricolorWhite
                )
            ) {
                Icon(Icons.Filled.CloudUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (isUploading) "Uploading..." else stringResource(R.string.create_post_reel),
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun UploadStatusCard(
    uploadState: UploadProgressState,
    onDismiss: () -> Unit
) {
    when (uploadState) {
        UploadProgressState.Idle -> Unit
        is UploadProgressState.Preparing -> {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(ObsidianElevated)
                    .border(1.dp, NeonCyan.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(uploadState.status, style = MaterialTheme.typography.bodySmall, color = NeonCyan)
                LinearProgressIndicator(
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(50)),
                    color = NeonCyan,
                    trackColor = ObsidianSurfaceVariant
                )
            }
        }
        is UploadProgressState.Uploading -> {
            val anim by animateFloatAsState(targetValue = uploadState.progress.coerceIn(0f, 1f), label = "upload_pct")
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(ObsidianElevated)
                    .border(1.dp, NeonCyan.copy(alpha = 0.6f), RoundedCornerShape(14.dp))
                    .padding(14.dp)
                    .testTag("upload_progress_card"),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(uploadState.status, style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                    Text("${(anim * 100).toInt()}%", style = MaterialTheme.typography.labelMedium, color = NeonCyan)
                }
                LinearProgressIndicator(
                    progress = { anim },
                    modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(50)),
                    color = NeonPink,
                    trackColor = ObsidianSurfaceVariant
                )
            }
        }
        is UploadProgressState.Success -> {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(SuccessGreen.copy(alpha = 0.14f))
                    .border(1.dp, SuccessGreen.copy(alpha = 0.6f), RoundedCornerShape(14.dp))
                    .padding(12.dp)
                    .testTag("upload_success_card"),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Filled.CloudDone, contentDescription = null, tint = SuccessGreen)
                Spacer(modifier = Modifier.width(8.dp))
                Text(uploadState.message, style = MaterialTheme.typography.bodySmall, color = TextPrimary, modifier = Modifier.weight(1f))
            }
        }
        is UploadProgressState.Error -> {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(ErrorRose.copy(alpha = 0.14f))
                    .border(1.dp, ErrorRose.copy(alpha = 0.65f), RoundedCornerShape(14.dp))
                    .padding(12.dp)
                    .testTag("upload_error_card"),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Filled.ErrorOutline, contentDescription = null, tint = ErrorRose)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = uploadState.message,
                    style = MaterialTheme.typography.bodySmall,
                    color = TricolorWhite,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Filled.Close, contentDescription = "Dismiss upload error", tint = TextSecondary)
                }
            }
        }
    }
}

private fun formatMs(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val min = totalSec / 60L
    val sec = totalSec % 60L
    return String.format("%02d:%02d", min, sec)
}
