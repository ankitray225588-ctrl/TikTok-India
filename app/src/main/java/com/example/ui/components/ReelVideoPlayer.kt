package com.example.ui.components

import android.content.Context
import android.graphics.Matrix
import android.graphics.SurfaceTexture
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.net.Uri
import android.os.Build
import android.util.Log
import android.view.Surface
import android.view.TextureView
import androidx.annotation.DrawableRes
import androidx.annotation.RawRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import coil.compose.AsyncImage
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonPink
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.TricolorWhite
import kotlinx.coroutines.delay

private const val TAG = "ReelVideoPlayer"

enum class AudioFocusState {
    IDLE,
    GRANTED,
    DUCKED,
    PAUSED_TRANSIENT,
    LOST
}

/**
 * Coordinates Android AudioManager focus for a single active video player.
 */
class AudioFocusController(
    context: Context,
    private val onFocusStateChanged: (AudioFocusState) -> Unit
) {
    private val audioManager = context.applicationContext.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private var focusRequest: AudioFocusRequest? = null
    private var hasFocus = false

    private val focusChangeListener = AudioManager.OnAudioFocusChangeListener { focusChange ->
        when (focusChange) {
            AudioManager.AUDIOFOCUS_GAIN -> {
                hasFocus = true
                onFocusStateChanged(AudioFocusState.GRANTED)
            }
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK -> {
                onFocusStateChanged(AudioFocusState.DUCKED)
            }
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> {
                hasFocus = false
                onFocusStateChanged(AudioFocusState.PAUSED_TRANSIENT)
            }
            AudioManager.AUDIOFOCUS_LOSS -> {
                hasFocus = false
                abandonFocus()
                onFocusStateChanged(AudioFocusState.LOST)
            }
        }
    }

    fun requestFocus(): Boolean {
        return try {
            val result = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val request = focusRequest ?: AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MOVIE)
                            .build()
                    )
                    .setAcceptsDelayedFocusGain(true)
                    .setOnAudioFocusChangeListener(focusChangeListener)
                    .build()
                    .also { focusRequest = it }
                audioManager.requestAudioFocus(request)
            } else {
                @Suppress("DEPRECATION")
                audioManager.requestAudioFocus(
                    focusChangeListener,
                    AudioManager.STREAM_MUSIC,
                    AudioManager.AUDIOFOCUS_GAIN
                )
            }
            val granted = result == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
            hasFocus = granted
            onFocusStateChanged(if (granted) AudioFocusState.GRANTED else AudioFocusState.LOST)
            granted
        } catch (t: Throwable) {
            Log.w(TAG, "Audio focus request failed", t)
            hasFocus = false
            onFocusStateChanged(AudioFocusState.LOST)
            false
        }
    }

    fun abandonFocus() {
        if (!hasFocus && focusRequest == null) return
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                focusRequest?.let { audioManager.abandonAudioFocusRequest(it) }
            } else {
                @Suppress("DEPRECATION")
                audioManager.abandonAudioFocus(focusChangeListener)
            }
        } catch (t: Throwable) {
            Log.w(TAG, "Abandon audio focus failed", t)
        } finally {
            hasFocus = false
        }
    }
}

/**
 * Real Android TextureView + MediaPlayer video & audio playback surface.
 * Guarantees only the active video plays audio and pauses immediately on swipe/background.
 */
@Composable
fun ReelMediaPlayerSurface(
    reelId: String,
    @RawRes videoRawRes: Int?,
    localMediaUri: String?,
    videoUrl: String? = null,
    @DrawableRes coverDrawableRes: Int?,
    accentColor: Color,
    secondaryAccent: Color,
    isActive: Boolean,
    isPlaying: Boolean,
    isSoundEnabled: Boolean,
    soundActivationTrigger: Int,
    seekRequest: Pair<Long, Int>?,
    onProgressUpdate: (positionMs: Int, durationMs: Int) -> Unit,
    onNeedsUserSoundInteraction: (Boolean) -> Unit,
    onPlaybackError: (String?) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    val isLocalVideo = remember(localMediaUri) {
        if (localMediaUri == null) false
        else {
            val uri = Uri.parse(localMediaUri)
            val mime = runCatching { context.contentResolver.getType(uri) }.getOrNull()
            mime?.startsWith("video") == true ||
                localMediaUri.contains("video", ignoreCase = true) ||
                localMediaUri.endsWith(".mp4", ignoreCase = true)
        }
    }

    val resolvedVideoUri: Uri? = remember(videoRawRes, localMediaUri, videoUrl, isLocalVideo) {
        when {
            !videoUrl.isNullOrBlank() -> Uri.parse(videoUrl)
            isLocalVideo && localMediaUri != null -> Uri.parse(localMediaUri)
            localMediaUri == null && videoRawRes != null ->
                Uri.parse("android.resource://${context.packageName}/$videoRawRes")
            else -> null
        }
    }

    if (resolvedVideoUri == null) {
        // Photo upload or fallback static cover
        StaticReelArtwork(
            localMediaUri = localMediaUri,
            coverDrawableRes = coverDrawableRes,
            accentColor = accentColor,
            secondaryAccent = secondaryAccent,
            modifier = modifier
        )
        return
    }

    val latestIsActive by rememberUpdatedState(isActive)
    val latestIsPlaying by rememberUpdatedState(isPlaying)

    var mediaPlayer by remember(reelId, resolvedVideoUri) { mutableStateOf<MediaPlayer?>(null) }
    var activeSurface by remember(reelId, resolvedVideoUri) { mutableStateOf<Surface?>(null) }
    var textureViewRef by remember(reelId, resolvedVideoUri) { mutableStateOf<TextureView?>(null) }

    var isPrepared by remember(reelId, resolvedVideoUri) { mutableStateOf(false) }
    var isFirstFrameRendered by remember(reelId, resolvedVideoUri) { mutableStateOf(false) }
    var durationMs by remember(reelId, resolvedVideoUri) { mutableIntStateOf(1) }
    var videoWidth by remember(reelId, resolvedVideoUri) { mutableIntStateOf(0) }
    var videoHeight by remember(reelId, resolvedVideoUri) { mutableIntStateOf(0) }
    var playbackErrorMessage by remember(reelId, resolvedVideoUri) { mutableStateOf<String?>(null) }
    var retryCounter by remember(reelId, resolvedVideoUri) { mutableIntStateOf(0) }
    var audioFocusState by remember(reelId) { mutableStateOf(AudioFocusState.IDLE) }

    val audioFocusController = remember(reelId) {
        AudioFocusController(context) { nextFocusState ->
            audioFocusState = nextFocusState
        }
    }

    var lastHandledActivationTrigger by remember(reelId) { mutableIntStateOf(soundActivationTrigger) }

    // Helper to prepare a MediaPlayer onto the current surface
    fun releaseCurrentPlayer() {
        val current = mediaPlayer
        mediaPlayer = null
        isPrepared = false
        isFirstFrameRendered = false
        if (current != null) {
            runCatching {
                current.setVolume(0f, 0f)
                if (current.isPlaying) current.stop()
            }
            runCatching { current.reset() }
            runCatching { current.release() }
        }
    }

    fun preparePlayer(surface: Surface) {
        releaseCurrentPlayer()
        playbackErrorMessage = null
        onPlaybackError(null)

        val mp = MediaPlayer()
        try {
            mp.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MOVIE)
                    .build()
            )
            mp.setSurface(surface)
            mp.setDataSource(context, resolvedVideoUri)
            mp.isLooping = true
            mp.setVolume(0f, 0f)

            mp.setOnVideoSizeChangedListener { _, w, h ->
                videoWidth = w
                videoHeight = h
                textureViewRef?.let { tv ->
                    applyCenterCropMatrix(tv, w, h)
                }
            }

            mp.setOnInfoListener { _, what, _ ->
                if (what == MediaPlayer.MEDIA_INFO_VIDEO_RENDERING_START) {
                    isFirstFrameRendered = true
                }
                false
            }

            mp.setOnPreparedListener { preparedMp ->
                isPrepared = true
                durationMs = preparedMp.duration.coerceAtLeast(1)
                videoWidth = preparedMp.videoWidth
                videoHeight = preparedMp.videoHeight
                textureViewRef?.let { tv ->
                    applyCenterCropMatrix(tv, preparedMp.videoWidth, preparedMp.videoHeight)
                }
                if (!latestIsActive || !latestIsPlaying) {
                    preparedMp.setVolume(0f, 0f)
                }
            }

            mp.setOnErrorListener { _, what, extra ->
                Log.e(TAG, "MediaPlayer error reel=$reelId what=$what extra=$extra")
                isPrepared = false
                val msg = "Audio/video playback unavailable (code $what)"
                playbackErrorMessage = msg
                onPlaybackError(msg)
                audioFocusController.abandonFocus()
                true
            }

            mediaPlayer = mp
            mp.prepareAsync()
        } catch (t: Throwable) {
            Log.e(TAG, "Failed to initialize MediaPlayer for $resolvedVideoUri", t)
            runCatching { mp.release() }
            mediaPlayer = null
            isPrepared = false
            val msg = "Could not load video track"
            playbackErrorMessage = msg
            onPlaybackError(msg)
            audioFocusController.abandonFocus()
        }
    }

    // Re-prepare if user clicks Retry
    LaunchedEffect(retryCounter) {
        if (retryCounter > 0) {
            val surface = activeSurface
            if (surface != null && surface.isValid) {
                preparePlayer(surface)
            }
        }
    }

    // Enforce single-active-video audio & immediate pause on scroll away or pause tap
    LaunchedEffect(
        isActive,
        isPlaying,
        isSoundEnabled,
        isPrepared,
        soundActivationTrigger,
        audioFocusState
    ) {
        val mp = mediaPlayer
        if (!isActive || !isPlaying) {
            runCatching {
                mp?.setVolume(0f, 0f)
                if (mp != null && isPrepared && mp.isPlaying) {
                    mp.pause()
                }
            }
            audioFocusController.abandonFocus()
            if (!isActive) {
                audioFocusState = AudioFocusState.IDLE
                onNeedsUserSoundInteraction(false)
            }
            return@LaunchedEffect
        }

        if (mp != null && isPrepared) {
            if (isSoundEnabled) {
                val userTriggeredSound = soundActivationTrigger != lastHandledActivationTrigger
                lastHandledActivationTrigger = soundActivationTrigger

                val granted = when {
                    audioFocusState == AudioFocusState.GRANTED ||
                        audioFocusState == AudioFocusState.DUCKED -> true
                    audioFocusState == AudioFocusState.IDLE || userTriggeredSound ->
                        audioFocusController.requestFocus()
                    else -> false
                }

                if (granted) {
                    val volume = if (audioFocusState == AudioFocusState.DUCKED) 0.25f else 1f
                    runCatching { mp.setVolume(volume, volume) }
                    onNeedsUserSoundInteraction(false)
                } else {
                    runCatching { mp.setVolume(0f, 0f) }
                    onNeedsUserSoundInteraction(true)
                }
            } else {
                lastHandledActivationTrigger = soundActivationTrigger
                runCatching { mp.setVolume(0f, 0f) }
                audioFocusController.abandonFocus()
                audioFocusState = AudioFocusState.IDLE
                onNeedsUserSoundInteraction(false)
            }

            runCatching {
                if (!mp.isPlaying) {
                    mp.start()
                    isFirstFrameRendered = true
                }
            }.onFailure { err ->
                Log.w(TAG, "Start failed for reel=$reelId", err)
            }
        }
    }

    // Handle seek requests from scrubber
    LaunchedEffect(seekRequest, isPrepared) {
        val req = seekRequest
        val mp = mediaPlayer
        if (req != null && mp != null && isPrepared) {
            runCatching {
                val targetMs = req.second.coerceIn(0, durationMs)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    mp.seekTo(targetMs.toLong(), MediaPlayer.SEEK_CLOSEST)
                } else {
                    mp.seekTo(targetMs)
                }
                onProgressUpdate(targetMs, durationMs)
            }
        }
    }

    // Sync real playback position & duration
    LaunchedEffect(isActive, isPlaying, isPrepared) {
        while (isActive && isPlaying && isPrepared) {
            val mp = mediaPlayer
            if (mp != null) {
                runCatching {
                    val pos = mp.currentPosition.coerceAtLeast(0)
                    val dur = mp.duration.coerceAtLeast(1)
                    durationMs = dur
                    onProgressUpdate(pos, dur)
                }
            }
            delay(150)
        }
    }

    DisposableEffect(reelId, resolvedVideoUri) {
        onDispose {
            audioFocusController.abandonFocus()
            releaseCurrentPlayer()
            activeSurface?.release()
            activeSurface = null
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        // Cover frame underneath prevents black flash before the first decoded frame
        StaticReelArtwork(
            localMediaUri = null,
            coverDrawableRes = coverDrawableRes,
            accentColor = accentColor,
            secondaryAccent = secondaryAccent,
            modifier = Modifier.fillMaxSize()
        )

        AndroidView(
            factory = { ctx ->
                TextureView(ctx).apply {
                    isOpaque = false
                    surfaceTextureListener = object : TextureView.SurfaceTextureListener {
                        override fun onSurfaceTextureAvailable(
                            surfaceTexture: SurfaceTexture,
                            width: Int,
                            height: Int
                        ) {
                            textureViewRef = this@apply
                            val surface = Surface(surfaceTexture)
                            activeSurface = surface
                            preparePlayer(surface)
                            if (videoWidth > 0 && videoHeight > 0) {
                                applyCenterCropMatrix(this@apply, videoWidth, videoHeight)
                            }
                        }

                        override fun onSurfaceTextureSizeChanged(
                            surfaceTexture: SurfaceTexture,
                            width: Int,
                            height: Int
                        ) {
                            if (videoWidth > 0 && videoHeight > 0) {
                                applyCenterCropMatrix(this@apply, videoWidth, videoHeight)
                            }
                        }

                        override fun onSurfaceTextureDestroyed(surfaceTexture: SurfaceTexture): Boolean {
                            audioFocusController.abandonFocus()
                            releaseCurrentPlayer()
                            activeSurface?.release()
                            activeSurface = null
                            return true
                        }

                        override fun onSurfaceTextureUpdated(surfaceTexture: SurfaceTexture) {
                            if (!isFirstFrameRendered) {
                                isFirstFrameRendered = true
                            }
                        }
                    }
                }
            },
            update = { tv ->
                textureViewRef = tv
                if (videoWidth > 0 && videoHeight > 0) {
                    applyCenterCropMatrix(tv, videoWidth, videoHeight)
                }
            },
            modifier = Modifier
                .fillMaxSize()
                .testTag("reel_texture_view_$reelId")
        )

        if (playbackErrorMessage != null) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier
                    .align(Alignment.Center)
                    .clip(RoundedCornerShape(50))
                    .background(ObsidianBlack.copy(alpha = 0.82f))
                    .border(1.dp, NeonPink.copy(alpha = 0.7f), RoundedCornerShape(50))
                    .clickable { retryCounter++ }
                    .padding(horizontal = 16.dp, vertical = 10.dp)
                    .testTag("reel_retry_playback_$reelId")
            ) {
                Icon(
                    imageVector = Icons.Filled.Refresh,
                    contentDescription = "Retry video playback",
                    tint = NeonCyan,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Playback error • Tap to retry",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = TricolorWhite
                )
            }
        }
    }
}

@Composable
private fun StaticReelArtwork(
    localMediaUri: String?,
    @DrawableRes coverDrawableRes: Int?,
    accentColor: Color,
    secondaryAccent: Color,
    modifier: Modifier = Modifier
) {
    when {
        localMediaUri != null -> {
            AsyncImage(
                model = localMediaUri,
                contentDescription = "Reel visual",
                contentScale = ContentScale.Crop,
                modifier = modifier.fillMaxSize()
            )
        }
        coverDrawableRes != null -> {
            Image(
                painter = painterResource(id = coverDrawableRes),
                contentDescription = "Reel cover",
                contentScale = ContentScale.Crop,
                modifier = modifier.fillMaxSize()
            )
        }
        else -> {
            Box(
                modifier = modifier
                    .fillMaxSize()
                    .background(
                        Brush.linearGradient(
                            listOf(
                                accentColor.copy(alpha = 0.45f),
                                ObsidianBlack,
                                secondaryAccent.copy(alpha = 0.4f)
                            )
                        )
                    )
            )
        }
    }
}

private fun applyCenterCropMatrix(
    textureView: TextureView,
    videoWidth: Int,
    videoHeight: Int
) {
    val viewWidth = textureView.width.toFloat()
    val viewHeight = textureView.height.toFloat()
    if (viewWidth <= 0f || viewHeight <= 0f || videoWidth <= 0 || videoHeight <= 0) return

    val scaleX = viewWidth / videoWidth.toFloat()
    val scaleY = viewHeight / videoHeight.toFloat()
    val maxScale = maxOf(scaleX, scaleY)

    val scaledWidth = maxScale * videoWidth
    val scaledHeight = maxScale * videoHeight

    val matrix = Matrix()
    matrix.setScale(scaledWidth / viewWidth, scaledHeight / viewHeight, viewWidth / 2f, viewHeight / 2f)
    textureView.setTransform(matrix)
}
