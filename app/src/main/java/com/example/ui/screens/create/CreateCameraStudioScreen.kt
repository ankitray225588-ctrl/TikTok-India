package com.example.ui.screens.create

import android.Manifest
import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.CamcorderProfile
import android.media.MediaCodecList
import android.media.MediaFormat
import android.media.MediaRecorder
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.provider.Settings
import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.video.FallbackStrategy
import androidx.camera.video.FileOutputOptions
import androidx.camera.video.Quality
import androidx.camera.video.QualitySelector
import androidx.camera.video.Recorder
import androidx.camera.video.Recording
import androidx.camera.video.VideoCapture
import androidx.camera.video.VideoRecordEvent
import androidx.camera.view.PreviewView
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Cameraswitch
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FlashOff
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.R
import com.example.model.CreateDraft
import com.example.ui.components.TricolorAccentBar
import com.example.ui.theme.ErrorRose
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonPink
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TricolorGreen
import com.example.ui.theme.TricolorSaffron
import com.example.ui.theme.TricolorWhite
import java.io.File
import java.util.concurrent.TimeUnit

private const val TAG = "CreateCameraStudio"

@Composable
fun CreateCameraStudioScreen(
    draft: CreateDraft,
    onUpdateFilter: (String) -> Unit,
    onOpenMusicSheet: () -> Unit,
    onUpdateSpeed: (String) -> Unit,
    onUpdateTimer: (Int) -> Unit,
    onUpdateRecordedSeconds: (Int) -> Unit,
    onVideoRecorded: (String, Int) -> Unit,
    onPickedMediaUri: (String?) -> Unit,
    onNextToEdit: () -> Unit,
    onCloseToHome: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var hasAudioPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var permissionDeniedOnce by remember { mutableStateOf(false) }

    val permissionsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        val camGranted = results[Manifest.permission.CAMERA]
            ?: (ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED)
        val micGranted = results[Manifest.permission.RECORD_AUDIO]
            ?: (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                PackageManager.PERMISSION_GRANTED)
        hasCameraPermission = camGranted
        hasAudioPermission = micGranted
        if (!camGranted) {
            permissionDeniedOnce = true
        }
    }

    LaunchedEffect(Unit) {
        if (!hasCameraPermission || !hasAudioPermission) {
            permissionsLauncher.launch(
                arrayOf(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO)
            )
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
                hasCameraPermission = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.CAMERA
                ) == PackageManager.PERMISSION_GRANTED
                hasAudioPermission = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.RECORD_AUDIO
                ) == PackageManager.PERMISSION_GRANTED
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    // Zero-permission Android Photo Picker for Video selection
    val mediaPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onPickedMediaUri(uri.toString())
        }
    }

    var isRecording by remember { mutableStateOf(false) }
    var useFrontCamera by remember { mutableStateOf(false) }
    var flashEnabled by remember { mutableStateOf(false) }
    var hasFlashUnit by remember { mutableStateOf(false) }
    var cameraAvailable by remember { mutableStateOf(true) }
    var cameraErrorMessage by remember { mutableStateOf<String?>(null) }

    var videoCaptureRef by remember { mutableStateOf<VideoCapture<Recorder>?>(null) }
    var boundCameraRef by remember { mutableStateOf<Camera?>(null) }
    var activeRecording by remember { mutableStateOf<Recording?>(null) }

    val systemVideoCaptureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val capturedUri = result.data?.data
            if (capturedUri != null) {
                onPickedMediaUri(capturedUri.toString())
            } else {
                cameraErrorMessage = "No video returned from camera app. Try Gallery to select a video."
            }
        }
    }

    val filters = remember { listOf("Original", "Mumbai Neon", "Jaipur Gold", "Tricolor Pop") }
    val speeds = remember { listOf("0.5x", "1x", "2x") }
    val timers = remember { listOf(15, 30, 60) }

    // Apply live torch/flash state when supported
    LaunchedEffect(flashEnabled, boundCameraRef, hasFlashUnit) {
        val cam = boundCameraRef
        if (cam != null && hasFlashUnit) {
            runCatching { cam.cameraControl.enableTorch(flashEnabled) }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            runCatching { activeRecording?.stop() }
            runCatching {
                if (hasFlashUnit) boundCameraRef?.cameraControl?.enableTorch(false)
            }
        }
    }

    @SuppressLint("MissingPermission")
    fun startRealRecording() {
        val vc = videoCaptureRef
        if (!hasCameraPermission) {
            permissionsLauncher.launch(
                arrayOf(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO)
            )
            return
        }
        if (vc == null) {
            // Fallback to Android's system video capture intent when CameraX VideoCapture
            // has no hardware/codec encoder profiles on this device/emulator
            val captureIntent = Intent(MediaStore.ACTION_VIDEO_CAPTURE).apply {
                putExtra(MediaStore.EXTRA_DURATION_LIMIT, draft.timerSeconds)
            }
            if (captureIntent.resolveActivity(context.packageManager) != null) {
                runCatching { systemVideoCaptureLauncher.launch(captureIntent) }
                    .onFailure {
                        cameraErrorMessage = "Unable to open video recorder. Pick an existing video from Gallery."
                    }
            } else {
                cameraErrorMessage = "Video encoder unavailable on this camera. Pick a video from Gallery."
            }
            return
        }
        if (!cameraAvailable) {
            cameraErrorMessage = "Camera hardware unavailable on this device. Use Gallery to upload a video."
            return
        }

        cameraErrorMessage = null
        val recDir = File(context.cacheDir, "recorded_reels").apply { if (!exists()) mkdirs() }
        val outFile = File(recDir, "reel_${System.currentTimeMillis()}.mp4")
        val outputOptions = FileOutputOptions.Builder(outFile).build()

        val micGranted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        hasAudioPermission = micGranted

        try {
            val pending = vc.output
                .prepareRecording(context, outputOptions)
                .apply {
                    if (micGranted) {
                        withAudioEnabled()
                    }
                }

            var stopRequested = false
            onUpdateRecordedSeconds(0)

            activeRecording = pending.start(ContextCompat.getMainExecutor(context)) { event ->
                when (event) {
                    is VideoRecordEvent.Start -> {
                        isRecording = true
                    }
                    is VideoRecordEvent.Status -> {
                        val elapsedSec = TimeUnit.NANOSECONDS
                            .toSeconds(event.recordingStats.recordedDurationNanos)
                            .toInt()
                            .coerceAtLeast(0)
                        onUpdateRecordedSeconds(elapsedSec)
                        if (elapsedSec >= draft.timerSeconds && !stopRequested) {
                            stopRequested = true
                            activeRecording?.stop()
                        }
                    }
                    is VideoRecordEvent.Finalize -> {
                        isRecording = false
                        activeRecording = null
                        if (flashEnabled && hasFlashUnit) {
                            flashEnabled = false
                        }
                        if (event.hasError()) {
                            Log.e(TAG, "Video recording failed error=${event.error}", event.cause)
                            runCatching { outFile.delete() }
                            cameraErrorMessage = "Recording failed (code ${event.error}). Please retry."
                        } else if (outFile.exists() && outFile.length() > 0L) {
                            val sec = TimeUnit.NANOSECONDS
                                .toSeconds(event.recordingStats.recordedDurationNanos)
                                .toInt()
                                .coerceAtLeast(1)
                            onVideoRecorded(outFile.absolutePath, sec)
                        } else {
                            cameraErrorMessage = "Recording saved empty file. Please try again."
                        }
                    }
                }
            }
        } catch (t: Throwable) {
            Log.e(TAG, "Unable to start CameraX recording", t)
            isRecording = false
            activeRecording = null
            cameraErrorMessage = t.localizedMessage ?: "Failed to start video recording"
        }
    }

    fun stopRealRecording() {
        runCatching { activeRecording?.stop() }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBlack)
    ) {
        // Real CameraX Preview + VideoCapture surface
        if (hasCameraPermission && cameraAvailable) {
            CameraVideoRecorderSurface(
                lifecycleOwner = lifecycleOwner,
                useFrontCamera = useFrontCamera,
                onCameraBound = { camera, videoCapture, flashSupported ->
                    boundCameraRef = camera
                    videoCaptureRef = videoCapture
                    hasFlashUnit = flashSupported
                    if (!flashSupported) flashEnabled = false
                    cameraAvailable = true
                    cameraErrorMessage = null
                },
                onCameraUnavailable = { errMsg ->
                    cameraAvailable = false
                    cameraErrorMessage = errMsg
                },
                modifier = Modifier.fillMaxSize()
            )
        } else {
            // Permission or camera-unavailable backdrop
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(ObsidianElevated, ObsidianBlack, ObsidianBlack)
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(horizontal = 32.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Videocam,
                        contentDescription = null,
                        tint = NeonCyan,
                        modifier = Modifier.size(56.dp)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = if (!hasCameraPermission) "Camera & Microphone Access Needed"
                        else "Camera Preview Unavailable",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = TextPrimary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = cameraErrorMessage
                            ?: if (permissionDeniedOnce && !hasCameraPermission) {
                                "Camera access was denied. Enable Camera & Microphone in App Settings to use the live viewfinder, or upload a video from Gallery."
                            } else {
                                "Grant camera and microphone permissions to record real videos with audio, or upload an existing video from Gallery."
                            },
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        if (!hasCameraPermission) {
                            Button(
                                onClick = {
                                    permissionsLauncher.launch(
                                        arrayOf(
                                            Manifest.permission.CAMERA,
                                            Manifest.permission.RECORD_AUDIO
                                        )
                                    )
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = NeonCyan,
                                    contentColor = ObsidianBlack
                                ),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.testTag("create_enable_camera_button")
                            ) {
                                Text("Grant Access", fontWeight = FontWeight.Bold)
                            }
                            if (permissionDeniedOnce) {
                                Button(
                                    onClick = {
                                        val settingsIntent = Intent(
                                            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                            Uri.fromParts("package", context.packageName, null)
                                        )
                                        runCatching { context.startActivity(settingsIntent) }
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = ObsidianElevated,
                                        contentColor = TricolorWhite
                                    ),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.testTag("create_open_settings_button")
                                ) {
                                    Text("Settings", fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                        Button(
                            onClick = {
                                mediaPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                                )
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = NeonPink,
                                contentColor = TricolorWhite
                            ),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Text("Pick Video", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // Visual filter tint overlay
        val filterTint = when (draft.filterName) {
            "Mumbai Neon" -> NeonCyan.copy(alpha = 0.16f)
            "Jaipur Gold" -> TricolorSaffron.copy(alpha = 0.18f)
            "Tricolor Pop" -> TricolorGreen.copy(alpha = 0.14f)
            else -> Color.Transparent
        }
        if (filterTint != Color.Transparent) {
            Box(modifier = Modifier.fillMaxSize().background(filterTint))
        }

        // Edge readability gradient scrim
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colorStops = arrayOf(
                            0.0f to ObsidianBlack.copy(alpha = 0.72f),
                            0.22f to Color.Transparent,
                            0.65f to Color.Transparent,
                            1.0f to ObsidianBlack.copy(alpha = 0.88f)
                        )
                    )
                )
        )

        // Top Overlay: Recording Progress Bar + Close + Music Selector + Live Timer
        val progressRatio = (draft.recordedSeconds.toFloat() / draft.timerSeconds.coerceAtLeast(1)).coerceIn(0f, 1f)
        val animatedProgress by animateFloatAsState(targetValue = progressRatio, label = "rec_progress")

        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            // Live Recording Progress Track
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(5.dp)
                    .clip(RoundedCornerShape(50))
                    .background(TricolorWhite.copy(alpha = 0.22f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(animatedProgress)
                        .fillMaxHeight()
                        .background(
                            Brush.horizontalGradient(
                                listOf(TricolorSaffron, NeonCyan, NeonPink, TricolorGreen)
                            )
                        )
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(
                    onClick = {
                        if (isRecording) stopRealRecording()
                        onCloseToHome()
                    },
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(ObsidianBlack.copy(alpha = 0.58f))
                        .testTag("create_close_button")
                ) {
                    Icon(Icons.Filled.Close, contentDescription = "Back to Home", tint = TricolorWhite)
                }

                // Music Picker Chip
                Row(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .padding(horizontal = 8.dp)
                        .defaultMinSize(minHeight = 44.dp)
                        .clip(RoundedCornerShape(50))
                        .background(ObsidianBlack.copy(alpha = 0.72f))
                        .border(1.dp, NeonCyan.copy(alpha = 0.5f), RoundedCornerShape(50))
                        .clickable(enabled = !isRecording, onClick = onOpenMusicSheet)
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                        .testTag("create_sound_pill"),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Filled.MusicNote, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = draft.selectedSound.substringBefore(" •"),
                        style = MaterialTheme.typography.labelMedium,
                        color = TricolorWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Live Timer Badge
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(if (isRecording) NeonPink else ObsidianBlack.copy(alpha = 0.65f))
                        .border(
                            width = 1.dp,
                            color = if (isRecording) TricolorWhite.copy(alpha = 0.5f) else ObsidianBorder,
                            shape = RoundedCornerShape(50)
                        )
                        .padding(horizontal = 12.dp, vertical = 7.dp)
                        .testTag("create_timer_badge")
                ) {
                    Text(
                        text = String.format("00:%02d / %ds", draft.recordedSeconds, draft.timerSeconds),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = TricolorWhite
                    )
                }
            }

            // Mic Permission Warning Banner if Camera granted but Mic denied
            if (hasCameraPermission && !hasAudioPermission) {
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(ObsidianBlack.copy(alpha = 0.78f))
                        .border(1.dp, TricolorSaffron.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                        .clickable {
                            permissionsLauncher.launch(arrayOf(Manifest.permission.RECORD_AUDIO))
                        }
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Filled.MicOff, contentDescription = null, tint = TricolorSaffron, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Microphone off. Tap to enable audio recording.",
                            style = MaterialTheme.typography.labelSmall,
                            color = TricolorWhite
                        )
                    }
                    Text(
                        text = "Allow Mic",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = NeonCyan
                    )
                }
            }

            if (cameraErrorMessage != null && hasCameraPermission && cameraAvailable) {
                Spacer(modifier = Modifier.height(8.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(ErrorRose.copy(alpha = 0.22f))
                        .border(1.dp, ErrorRose.copy(alpha = 0.6f), RoundedCornerShape(12.dp))
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = cameraErrorMessage ?: "",
                        style = MaterialTheme.typography.bodySmall,
                        color = TricolorWhite
                    )
                }
            }
        }

        // Right Studio Controls Rail
        Column(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            StudioToolButton(
                icon = Icons.Filled.Cameraswitch,
                label = if (useFrontCamera) "Front" else "Rear",
                enabled = !isRecording && hasCameraPermission,
                onClick = { useFrontCamera = !useFrontCamera },
                modifier = Modifier.testTag("create_flip_camera_button")
            )
            StudioToolButton(
                icon = if (flashEnabled) Icons.Filled.FlashOn else Icons.Filled.FlashOff,
                label = when {
                    !hasFlashUnit -> "No Flash"
                    flashEnabled -> "Flash On"
                    else -> "Flash"
                },
                tint = if (flashEnabled) TricolorSaffron else if (hasFlashUnit) TricolorWhite else TextSecondary,
                enabled = hasCameraPermission && hasFlashUnit,
                onClick = { flashEnabled = !flashEnabled },
                modifier = Modifier.testTag("create_flash_button")
            )
            StudioToolButton(
                icon = if (hasAudioPermission) Icons.Filled.Mic else Icons.Filled.MicOff,
                label = if (hasAudioPermission) "Mic On" else "Mic Off",
                tint = if (hasAudioPermission) NeonCyan else TricolorSaffron,
                enabled = !isRecording,
                onClick = {
                    permissionsLauncher.launch(arrayOf(Manifest.permission.RECORD_AUDIO))
                }
            )
            StudioToolButton(
                icon = Icons.Filled.Speed,
                label = draft.speedLabel,
                tint = NeonCyan,
                enabled = !isRecording,
                onClick = {
                    val next = (speeds.indexOf(draft.speedLabel) + 1) % speeds.size
                    onUpdateSpeed(speeds[next])
                }
            )
            StudioToolButton(
                icon = Icons.Filled.AutoAwesome,
                label = draft.filterName.substringBefore(" "),
                tint = TricolorSaffron,
                onClick = {
                    val next = (filters.indexOf(draft.filterName) + 1) % filters.size
                    onUpdateFilter(filters[next])
                }
            )
        }

        // Bottom Studio Deck: 15s/30s/60s Mode Selector + Gallery + Record Shutter + Next
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(bottom = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // 15s / 30s / 60s Mode Selector
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(ObsidianBlack.copy(alpha = 0.72f))
                    .border(1.dp, ObsidianBorder, RoundedCornerShape(50))
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                timers.forEach { sec ->
                    val selected = draft.timerSeconds == sec
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(if (selected) NeonCyan else Color.Transparent)
                            .clickable(enabled = !isRecording) { onUpdateTimer(sec) }
                            .padding(horizontal = 14.dp, vertical = 6.dp)
                            .testTag("create_mode_${sec}s")
                    ) {
                        Text(
                            text = "${sec}s",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = if (selected) ObsidianBlack else TricolorWhite
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // Gallery Video Picker (Zero-Permission Android Photo Picker)
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .defaultMinSize(minWidth = 56.dp, minHeight = 56.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(enabled = !isRecording) {
                            mediaPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                            )
                        }
                        .padding(6.dp)
                        .testTag("create_gallery_button")
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(ObsidianElevated.copy(alpha = 0.9f))
                            .border(1.dp, TricolorWhite.copy(alpha = 0.4f), RoundedCornerShape(14.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Filled.PhotoLibrary, contentDescription = "Pick Video from Gallery", tint = TricolorWhite)
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = stringResource(R.string.create_gallery),
                        style = MaterialTheme.typography.labelSmall,
                        color = TricolorWhite
                    )
                }

                // Main Neon Record / Stop Shutter
                Box(
                    modifier = Modifier
                        .size(84.dp)
                        .clickable {
                            if (isRecording) stopRealRecording() else startRealRecording()
                        }
                        .testTag("create_record_button"),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(
                        progress = { animatedProgress },
                        modifier = Modifier.size(84.dp),
                        color = NeonCyan,
                        trackColor = TricolorWhite.copy(alpha = 0.28f),
                        strokeWidth = 4.dp
                    )
                    Box(
                        modifier = Modifier
                            .size(if (isRecording) 34.dp else 64.dp)
                            .clip(if (isRecording) RoundedCornerShape(10.dp) else CircleShape)
                            .background(NeonPink)
                    )
                }

                // Next Button (enabled when a real video clip is recorded or picked)
                val hasClip = draft.activeVideoUriString != null
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .defaultMinSize(minWidth = 56.dp, minHeight = 56.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(enabled = hasClip && !isRecording) { onNextToEdit() }
                        .padding(6.dp)
                        .testTag("create_next_preview_button")
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(
                                if (hasClip) NeonCyan else ObsidianElevated.copy(alpha = 0.45f)
                            )
                            .border(
                                1.dp,
                                if (hasClip) NeonCyan else ObsidianBorder,
                                CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = "Next to Edit Video",
                            tint = if (hasClip) ObsidianBlack else TextSecondary
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = stringResource(R.string.create_next),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = if (hasClip) NeonCyan else TextSecondary
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
            TricolorAccentBar(modifier = Modifier.width(72.dp), height = 2.dp)
        }
    }
}

@Composable
private fun StudioToolButton(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = TricolorWhite,
    enabled: Boolean = true
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(ObsidianBlack.copy(alpha = if (enabled) 0.58f else 0.3f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (enabled) tint else tint.copy(alpha = 0.45f),
                modifier = Modifier.size(22.dp)
            )
        }
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (enabled) TricolorWhite else TextSecondary
        )
    }
}

@Composable
private fun CameraVideoRecorderSurface(
    lifecycleOwner: androidx.lifecycle.LifecycleOwner,
    useFrontCamera: Boolean,
    onCameraBound: (Camera, VideoCapture<Recorder>?, Boolean) -> Unit,
    onCameraUnavailable: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    // Use COMPATIBLE (TextureView) instead of PERFORMANCE (SurfaceView) to prevent
    // green/black YUV overlay corruption inside Jetpack Compose on Android emulators & overlays.
    val previewView = remember(context) {
        PreviewView(context).apply {
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
            scaleType = PreviewView.ScaleType.FILL_CENTER
        }
    }
    var cameraProviderRef by remember { mutableStateOf<ProcessCameraProvider?>(null) }
    var isStreaming by remember { mutableStateOf(false) }
    var isBound by remember { mutableStateOf(false) }

    DisposableEffect(previewView, lifecycleOwner) {
        val observer = androidx.lifecycle.Observer<PreviewView.StreamState> { streamState ->
            isStreaming = streamState == PreviewView.StreamState.STREAMING
        }
        previewView.previewStreamState.observe(lifecycleOwner, observer)
        onDispose {
            previewView.previewStreamState.removeObserver(observer)
            runCatching { cameraProviderRef?.unbindAll() }
        }
    }

    LaunchedEffect(useFrontCamera, lifecycleOwner) {
        isStreaming = false
        isBound = false
        val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
        cameraProviderFuture.addListener(
            {
                try {
                    val cameraProvider = cameraProviderFuture.get()
                    cameraProviderRef = cameraProvider
                    val selector = if (useFrontCamera) {
                        CameraSelector.DEFAULT_FRONT_CAMERA
                    } else {
                        CameraSelector.DEFAULT_BACK_CAMERA
                    }
                    if (!cameraProvider.hasCamera(selector)) {
                        onCameraUnavailable(
                            if (useFrontCamera) "Front camera not available on this device."
                            else "Rear camera not available on this device."
                        )
                        return@addListener
                    }

                    val preview = Preview.Builder().build().also {
                        it.surfaceProvider = previewView.surfaceProvider
                    }

                    val hasVideoProfiles = !isAndroidEmulator() &&
                        hasVideoEncoderProfilesForLens(context, useFrontCamera)
                    if (hasVideoProfiles) {
                        val recorder = Recorder.Builder()
                            .setQualitySelector(
                                QualitySelector.from(
                                    Quality.HD,
                                    FallbackStrategy.lowerQualityOrHigherThan(Quality.SD)
                                )
                            )
                            .build()
                        val videoCapture = VideoCapture.withOutput(recorder)

                        try {
                            cameraProvider.unbindAll()
                            val camera = cameraProvider.bindToLifecycle(
                                lifecycleOwner,
                                selector,
                                preview,
                                videoCapture
                            )
                            isBound = true
                            onCameraBound(camera, videoCapture, camera.cameraInfo.hasFlashUnit())
                            return@addListener
                        } catch (bindError: Throwable) {
                            Log.w(TAG, "Preview+VideoCapture bind failed; falling back to Preview only", bindError)
                        }
                    }

                    cameraProvider.unbindAll()
                    val previewOnlyCamera = cameraProvider.bindToLifecycle(
                        lifecycleOwner,
                        selector,
                        preview
                    )
                    isBound = true
                    onCameraBound(previewOnlyCamera, null, previewOnlyCamera.cameraInfo.hasFlashUnit())
                } catch (t: Throwable) {
                    Log.e(TAG, "CameraX bind failed", t)
                    onCameraUnavailable("Unable to initialize camera: ${t.localizedMessage ?: "unknown error"}")
                }
            },
            ContextCompat.getMainExecutor(context)
        )
    }

    Box(modifier = modifier) {
        AndroidView(
            factory = { previewView },
            modifier = Modifier
                .fillMaxSize()
                .testTag("camera_preview_view")
        )
        if (!isBound && !isStreaming) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(ObsidianBlack.copy(alpha = 0.65f)),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(
                    color = NeonCyan,
                    strokeWidth = 3.dp,
                    modifier = Modifier.size(36.dp)
                )
            }
        }
    }
}

private fun isAndroidEmulator(): Boolean {
    val fingerprint = Build.FINGERPRINT.lowercase()
    val model = Build.MODEL.lowercase()
    val product = Build.PRODUCT.lowercase()
    val hardware = Build.HARDWARE.lowercase()
    val brand = Build.BRAND.lowercase()
    val device = Build.DEVICE.lowercase()
    return fingerprint.startsWith("generic") ||
        fingerprint.startsWith("unknown") ||
        fingerprint.contains("emulator") ||
        model.contains("google_sdk") ||
        model.contains("emulator") ||
        model.contains("android sdk built for") ||
        hardware.contains("goldfish") ||
        hardware.contains("ranchu") ||
        hardware.contains("cutf") ||
        product.contains("sdk") ||
        product.contains("emulator") ||
        product.contains("simulator") ||
        device.contains("vsoc") ||
        (brand.startsWith("generic") && device.startsWith("generic"))
}

private fun hasVideoEncoderProfilesForLens(context: Context, useFrontCamera: Boolean): Boolean {
    return try {
        val manager = context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager ?: return false
        val targetFacing = if (useFrontCamera) {
            CameraCharacteristics.LENS_FACING_FRONT
        } else {
            CameraCharacteristics.LENS_FACING_BACK
        }
        val matchingIds = manager.cameraIdList.filter { id ->
            val chars = manager.getCameraCharacteristics(id)
            chars.get(CameraCharacteristics.LENS_FACING) == targetFacing
        }.ifEmpty { manager.cameraIdList.toList() }

        // Only check standard CameraX Quality-mapped profiles (SD/HD/FHD/UHD).
        // QUALITY_HIGH / QUALITY_LOW are omitted because emulators often define QCIF/CIF
        // fallback profiles that CameraX CapabilitiesByQuality ignores and logs errors for.
        val cameraXQualities = intArrayOf(
            CamcorderProfile.QUALITY_720P,
            CamcorderProfile.QUALITY_480P,
            CamcorderProfile.QUALITY_1080P,
            CamcorderProfile.QUALITY_2160P
        )

        val encoderInfos = MediaCodecList(MediaCodecList.REGULAR_CODECS).codecInfos
            .filter { it.isEncoder }

        fun isSizeSupportedByCodec(mime: String, width: Int, height: Int): Boolean {
            if (width <= 0 || height <= 0) return false
            return encoderInfos.any { info ->
                runCatching {
                    if (!info.supportedTypes.any { it.equals(mime, ignoreCase = true) }) {
                        false
                    } else {
                        info.getCapabilitiesForType(mime)
                            ?.videoCapabilities
                            ?.isSizeSupported(width, height) == true
                    }
                }.getOrDefault(false)
            }
        }

        matchingIds.any { camId ->
            val chars = manager.getCameraCharacteristics(camId)
            val streamMap = chars.get(CameraCharacteristics.SCALER_STREAM_CONFIGURATION_MAP)
                ?: return@any false
            val recorderSizes = streamMap.getOutputSizes(MediaRecorder::class.java)
                ?.map { it.width to it.height }
                ?.toSet()
                ?: return@any false
            if (recorderSizes.isEmpty()) return@any false

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val validApi31 = cameraXQualities.any { q ->
                    runCatching {
                        val all = CamcorderProfile.getAll(camId, q) ?: return@runCatching false
                        all.videoProfiles.any { vp ->
                            (vp.width to vp.height) in recorderSizes &&
                                isSizeSupportedByCodec(vp.mediaType, vp.width, vp.height)
                        }
                    }.getOrDefault(false)
                }
                if (validApi31) return@any true
            }

            val numericId = camId.toIntOrNull() ?: return@any false
            cameraXQualities.any { q ->
                @Suppress("DEPRECATION")
                runCatching {
                    if (!CamcorderProfile.hasProfile(numericId, q)) return@runCatching false
                    val profile = CamcorderProfile.get(numericId, q) ?: return@runCatching false
                    val mime = when (profile.videoCodec) {
                        MediaRecorder.VideoEncoder.HEVC -> MediaFormat.MIMETYPE_VIDEO_HEVC
                        MediaRecorder.VideoEncoder.VP8 -> MediaFormat.MIMETYPE_VIDEO_VP8
                        else -> MediaFormat.MIMETYPE_VIDEO_AVC
                    }
                    (profile.videoFrameWidth to profile.videoFrameHeight) in recorderSizes &&
                        isSizeSupportedByCodec(mime, profile.videoFrameWidth, profile.videoFrameHeight)
                }.getOrDefault(false)
            }
        }
    } catch (t: Throwable) {
        Log.w(TAG, "Unable to inspect video encoder profiles", t)
        false
    }
}
