package com.example.ui.screens.create

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.example.media.VideoMediaUtils
import com.example.model.CreateDraft
import com.example.model.CreateFlowStep
import com.example.model.UploadProgressState
import com.google.firebase.auth.FirebaseUser

@Composable
fun CreateScreen(
    draft: CreateDraft,
    flowStep: CreateFlowStep,
    coverFramePaths: List<String>,
    uploadState: UploadProgressState,
    firebaseUser: FirebaseUser?,
    onSetFlowStep: (CreateFlowStep) -> Unit,
    onUpdateFilter: (String) -> Unit,
    onUpdateSound: (String) -> Unit,
    onUpdateSpeed: (String) -> Unit,
    onUpdateTimer: (Int) -> Unit,
    onUpdateRecordedSeconds: (Int) -> Unit,
    onVideoRecorded: (String, Int) -> Unit,
    onPickedMediaUri: (String?) -> Unit,
    onVideoMetadataProbed: (Long, List<String>) -> Unit,
    onUpdateTrimRange: (Long, Long) -> Unit,
    onSelectCoverFrame: (Int, Long) -> Unit,
    onPickCustomCoverUri: (String) -> Unit,
    onRemoveVideo: () -> Unit,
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
    onCloseToHome: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var showMusicSheet by remember { mutableStateOf(false) }

    LaunchedEffect(draft.activeVideoUriString) {
        val uriString = draft.activeVideoUriString ?: return@LaunchedEffect
        val probed = VideoMediaUtils.probeVideoAndExtractCovers(
            context = context,
            uri = Uri.parse(uriString),
            frameCount = 5
        )
        onVideoMetadataProbed(probed.durationMs, probed.coverFramePaths)
    }

    when (flowStep) {
        CreateFlowStep.CAMERA -> {
            CreateCameraStudioScreen(
                draft = draft,
                onUpdateFilter = onUpdateFilter,
                onOpenMusicSheet = { showMusicSheet = true },
                onUpdateSpeed = onUpdateSpeed,
                onUpdateTimer = onUpdateTimer,
                onUpdateRecordedSeconds = onUpdateRecordedSeconds,
                onVideoRecorded = onVideoRecorded,
                onPickedMediaUri = onPickedMediaUri,
                onNextToEdit = { onSetFlowStep(CreateFlowStep.EDIT) },
                onCloseToHome = onCloseToHome,
                modifier = modifier
            )
        }
        CreateFlowStep.EDIT -> {
            BackHandler { onSetFlowStep(CreateFlowStep.CAMERA) }
            CreateEditVideoScreen(
                draft = draft,
                coverFramePaths = coverFramePaths,
                onBackToCamera = { onSetFlowStep(CreateFlowStep.CAMERA) },
                onReplaceVideoUri = { uri -> onPickedMediaUri(uri) },
                onRemoveVideo = onRemoveVideo,
                onOpenMusicSheet = { showMusicSheet = true },
                onUpdateFilter = onUpdateFilter,
                onUpdateTrimRange = onUpdateTrimRange,
                onSelectCoverFrame = onSelectCoverFrame,
                onPickCustomCoverUri = onPickCustomCoverUri,
                onNextToPublish = { onSetFlowStep(CreateFlowStep.PUBLISH) },
                modifier = modifier
            )
        }
        CreateFlowStep.PUBLISH -> {
            BackHandler {
                if (uploadState !is UploadProgressState.Uploading &&
                    uploadState !is UploadProgressState.Preparing
                ) {
                    onSetFlowStep(CreateFlowStep.EDIT)
                }
            }
            CreatePublishScreen(
                draft = draft,
                coverFramePaths = coverFramePaths,
                uploadState = uploadState,
                firebaseUser = firebaseUser,
                onBackToEdit = { onSetFlowStep(CreateFlowStep.EDIT) },
                onUpdateCaption = onUpdateCaption,
                onAddHashtag = onAddHashtag,
                onRemoveHashtag = onRemoveHashtag,
                onUpdatePrivacy = onUpdatePrivacy,
                onToggleComments = onToggleComments,
                onToggleDuet = onToggleDuet,
                onGoogleSignInSuccess = onGoogleSignInSuccess,
                onGoogleSignInError = onGoogleSignInError,
                onSaveDraft = onSaveDraft,
                onPostToCloud = onPostToCloud,
                onDismissUploadState = onDismissUploadState,
                modifier = modifier
            )
        }
    }

    if (showMusicSheet) {
        MusicPickerBottomSheet(
            selectedSound = draft.selectedSound,
            onSelectSound = onUpdateSound,
            onDismiss = { showMusicSheet = false }
        )
    }
}
