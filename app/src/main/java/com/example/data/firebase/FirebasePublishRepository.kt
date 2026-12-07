package com.example.data.firebase

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.annotation.Keep
import com.example.R
import com.example.media.VideoTrimmer
import com.example.model.CreateDraft
import com.example.model.VideoReel
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonPink
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import com.google.firebase.firestore.snapshots
import com.google.firebase.storage.FirebaseStorage
import com.google.firebase.storage.StorageException
import com.google.firebase.storage.storage
import com.google.firebase.storage.storageMetadata
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

private const val TAG = "FirebasePublishRepo"

@Keep
@IgnoreExtraProperties
data class FirestoreReelDocument(
    @DocumentId val id: String = "",
    val userId: String = "",
    val creatorHandle: String = "@creator_india",
    val creatorName: String = "Bharat Creator",
    val caption: String = "",
    val hashtags: List<String> = emptyList(),
    val audioTrack: String = "Original Audio",
    val filterName: String = "Original",
    val privacy: String = "Everyone",
    val allowComments: Boolean = true,
    val allowDuet: Boolean = true,
    val videoUrl: String = "",
    val storagePath: String = "",
    val coverUrl: String? = null,
    val durationSeconds: Long = 10L,
    val trimStartMs: Long = 0L,
    val trimEndMs: Long = 0L,
    val likesCount: Long = 0L,
    val commentsCount: Long = 0L,
    val sharesCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toVideoReel(locationTag: String = "India"): VideoReel {
        val initials = creatorName
            .split(" ")
            .filter { it.isNotBlank() }
            .take(2)
            .joinToString("") { it.first().uppercase() }
            .ifBlank { "IN" }

        return VideoReel(
            id = id.ifBlank { "reel_${System.currentTimeMillis()}" },
            creatorId = userId,
            creatorHandle = creatorHandle,
            creatorName = creatorName,
            creatorInitials = initials,
            creatorColor = NeonCyan,
            isCreatorVerified = false,
            locationTag = locationTag,
            caption = caption,
            hashtags = hashtags.ifEmpty { listOf("#TikTokIndia") },
            category = "Trending",
            audioTrack = audioTrack,
            coverDrawableRes = null,
            videoRawRes = null,
            localMediaUri = coverUrl,
            videoUrl = videoUrl,
            accentColor = NeonCyan,
            secondaryAccent = NeonPink,
            durationSeconds = durationSeconds.toInt().coerceIn(1, 300),
            viewsLabel = "1",
            likesCount = likesCount.toInt().coerceAtLeast(0),
            commentsCount = commentsCount.toInt().coerceAtLeast(0),
            sharesCount = sharesCount.toInt().coerceAtLeast(0),
            isFollowingFeed = true,
            filterTag = filterName
        )
    }
}

@Keep
@IgnoreExtraProperties
data class FirestoreUserProfileDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val handle: String = "",
    val bio: String = "",
    val city: String = "",
    val avatarUrl: String? = null
)

interface CloudPublishRepository {
    fun observeUserReels(userId: String): Flow<List<FirestoreReelDocument>>
    suspend fun getUserProfile(userId: String): Result<FirestoreUserProfileDoc?>
    suspend fun upsertUserProfile(
        displayName: String,
        handle: String,
        bio: String,
        city: String
    ): Result<Unit>

    suspend fun publishVideoToCloud(
        context: Context,
        draft: CreateDraft,
        sourceVideoUri: Uri,
        coverFilePath: String?,
        creatorHandle: String,
        creatorName: String,
        creatorCity: String,
        onProgress: (Float, String) -> Unit
    ): Result<VideoReel>
}

class FirebasePublishRepository(
    private val db: FirebaseFirestore,
    private val storage: FirebaseStorage = Firebase.storage,
    private val auth: FirebaseAuth = Firebase.auth
) : CloudPublishRepository {

    constructor(context: Context) : this(
        db = FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    override fun observeUserReels(userId: String): Flow<List<FirestoreReelDocument>> = flow {
        val currentUid = auth.currentUser?.uid
        if (userId.isBlank() || currentUid.isNullOrBlank() || currentUid != userId) {
            emit(emptyList())
            return@flow
        }
        val path = "reels"
        db.collection(path)
            .whereEqualTo("userId", userId)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    FirestoreReelDocument::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val exceptionToLog = firestoreError ?: (error as? Exception)
                if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                    handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                }
                throw error
            }
            .collect { emit(it) }
    }

    override suspend fun getUserProfile(userId: String): Result<FirestoreUserProfileDoc?> {
        val currentUid = auth.currentUser?.uid
        if (userId.isBlank() || currentUid.isNullOrBlank() || currentUid != userId) {
            return Result.success(null)
        }
        val docRef = db.collection("users").document(userId)
        return try {
            val snap = docRef.get().await()
            val profile = if (snap.exists()) {
                snap.toObject(FirestoreUserProfileDoc::class.java)
            } else {
                null
            }
            Result.success(profile)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, docRef.path)
            Result.failure(e)
        }
    }

    override suspend fun upsertUserProfile(
        displayName: String,
        handle: String,
        bio: String,
        city: String
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Sign in required"))
        val docRef = db.collection("users").document(uid)
        return try {
            val cleanName = displayName.trim().take(60).ifBlank { "Bharat Creator" }
            val cleanHandle = handle.trim().take(40).ifBlank { "@creator_india" }
            val cleanBio = bio.trim().take(200)
            val cleanCity = city.trim().take(60).ifBlank { "India" }

            val existing = docRef.get().await()
            if (existing.exists()) {
                docRef.update(
                    mapOf(
                        "displayName" to cleanName,
                        "handle" to cleanHandle,
                        "bio" to cleanBio,
                        "city" to cleanCity,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "displayName" to cleanName,
                        "handle" to cleanHandle,
                        "bio" to cleanBio,
                        "city" to cleanCity,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    override suspend fun publishVideoToCloud(
        context: Context,
        draft: CreateDraft,
        sourceVideoUri: Uri,
        coverFilePath: String?,
        creatorHandle: String,
        creatorName: String,
        creatorCity: String,
        onProgress: (Float, String) -> Unit
    ): Result<VideoReel> {
        val currentUser = auth.currentUser
            ?: return Result.failure(
                IllegalStateException("Sign in with Phone OTP or Google first to upload videos to Firebase Cloud Storage and Firestore.")
            )
        val uid = currentUser.uid
        val reelId = "reel_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        val docRef = db.collection("reels").document(reelId)
        var tempTrimmedFile: File? = null

        return try {
            // 1. Optional trim step if user adjusted trim boundaries
            val shouldTrim = draft.mediaDurationMs > 1500L &&
                draft.trimEndMs > draft.trimStartMs + 500L &&
                (draft.trimStartMs > 250L || draft.trimEndMs < draft.mediaDurationMs - 350L)

            val uploadUri: Uri = if (shouldTrim) {
                onProgress(0.05f, "Trimming video clip...")
                val trimmedUri = withContext(Dispatchers.IO) {
                    VideoTrimmer.trimVideoToCache(
                        context = context,
                        sourceUri = sourceVideoUri,
                        startMs = draft.trimStartMs,
                        endMs = draft.trimEndMs
                    )
                }
                if (trimmedUri != null) {
                    tempTrimmedFile = trimmedUri.path?.let { File(it) }
                    trimmedUri
                } else {
                    sourceVideoUri
                }
            } else {
                sourceVideoUri
            }

            // 2. Upload MP4 video to Firebase Cloud Storage
            val storagePath = "reels/$uid/$reelId.mp4"
            val videoRef = storage.reference.child(storagePath)
            val videoMetadata = storageMetadata {
                contentType = "video/mp4"
                setCustomMetadata("creatorUid", uid)
            }

            onProgress(0.08f, "Uploading video to Firebase Cloud Storage...")
            val uploadTask = videoRef.putFile(uploadUri, videoMetadata)
            uploadTask.addOnProgressListener { snapshot ->
                val total = snapshot.totalByteCount.coerceAtLeast(1L)
                val fraction = (snapshot.bytesTransferred.toFloat() / total.toFloat()).coerceIn(0f, 1f)
                val pct = (fraction * 100).toInt()
                onProgress(0.08f + fraction * 0.72f, "Uploading video ($pct%)...")
            }
            uploadTask.await()

            onProgress(0.84f, "Retrieving video stream URL...")
            val videoDownloadUrl = videoRef.downloadUrl.await().toString()

            // 3. Optional cover upload (selected frame or custom cover photo)
            var uploadedCoverUrl: String? = null
            val coverUriToUpload: Uri? = when {
                !draft.customCoverUri.isNullOrBlank() -> Uri.parse(draft.customCoverUri)
                !coverFilePath.isNullOrBlank() && File(coverFilePath).exists() -> Uri.fromFile(File(coverFilePath))
                else -> null
            }
            if (coverUriToUpload != null) {
                onProgress(0.88f, "Uploading cover thumbnail...")
                val coverRef = storage.reference.child("covers/$uid/$reelId.jpg")
                val coverMeta = storageMetadata { contentType = "image/jpeg" }
                runCatching {
                    coverRef.putFile(coverUriToUpload, coverMeta).await()
                    uploadedCoverUrl = coverRef.downloadUrl.await().toString()
                }.onFailure { err ->
                    Log.w(TAG, "Optional cover upload failed; continuing with video metadata", err)
                }
            }

            // 4. Write validated reel metadata to Cloud Firestore
            onProgress(0.94f, "Saving video metadata to Firestore...")
            val effectiveDurationSec = when {
                draft.trimEndMs > draft.trimStartMs ->
                    ((draft.trimEndMs - draft.trimStartMs) / 1000L).coerceIn(1L, 300L)
                draft.mediaDurationMs > 0L ->
                    (draft.mediaDurationMs / 1000L).coerceIn(1L, 300L)
                else -> draft.recordedSeconds.toLong().coerceIn(1L, 300L)
            }

            val cleanCaption = draft.caption.trim()
                .ifBlank { "Shared from TikTok India Studio" }
                .take(500)
            val extractedFromCaption = Regex("#[A-Za-z0-9_]+")
                .findAll(cleanCaption)
                .map { it.value }
                .toList()
            val mergedHashtags = (draft.hashtags + extractedFromCaption)
                .map { tag ->
                    val trimmed = tag.trim()
                    if (trimmed.startsWith("#")) trimmed else "#$trimmed"
                }
                .filter { it.length > 1 }
                .distinct()
                .take(15)
                .ifEmpty { listOf("#TikTokIndia") }

            val cleanHandle = creatorHandle.trim().take(50).let {
                if (it.length >= 2) it else "@creator_india"
            }
            val cleanName = creatorName.trim().take(60).ifBlank { "Bharat Creator" }
            val allowedPrivacy = if (draft.privacy in listOf("Everyone", "Friends", "Only Me")) {
                draft.privacy
            } else {
                "Everyone"
            }

            val payload = buildMap<String, Any> {
                put("userId", uid)
                put("creatorHandle", cleanHandle)
                put("creatorName", cleanName)
                put("caption", cleanCaption)
                put("hashtags", mergedHashtags)
                put("audioTrack", draft.selectedSound.trim().take(120).ifBlank { "Original Audio" })
                put("filterName", draft.filterName.trim().take(40).ifBlank { "Original" })
                put("privacy", allowedPrivacy)
                put("allowComments", draft.allowComments)
                put("allowDuet", draft.allowDuet)
                put("videoUrl", videoDownloadUrl.take(2048))
                put("storagePath", storagePath.take(512))
                if (!uploadedCoverUrl.isNullOrBlank()) {
                    put("coverUrl", uploadedCoverUrl.take(2048))
                }
                put("durationSeconds", effectiveDurationSec)
                put("trimStartMs", draft.trimStartMs.coerceIn(0L, 300000L))
                put(
                    "trimEndMs",
                    draft.trimEndMs.coerceAtLeast(draft.trimStartMs).coerceIn(0L, 300000L)
                )
                put("likesCount", 0L)
                put("commentsCount", 0L)
                put("sharesCount", 0L)
                put("createdAt", FieldValue.serverTimestamp())
                put("updatedAt", FieldValue.serverTimestamp())
            }

            docRef.set(payload).await()
            onProgress(1f, "Uploaded to Cloud Storage & Firestore!")

            val publishedReel = FirestoreReelDocument(
                id = reelId,
                userId = uid,
                creatorHandle = cleanHandle,
                creatorName = cleanName,
                caption = cleanCaption,
                hashtags = mergedHashtags,
                audioTrack = payload["audioTrack"] as String,
                filterName = payload["filterName"] as String,
                privacy = allowedPrivacy,
                allowComments = draft.allowComments,
                allowDuet = draft.allowDuet,
                videoUrl = videoDownloadUrl,
                storagePath = storagePath,
                coverUrl = uploadedCoverUrl,
                durationSeconds = effectiveDurationSec,
                trimStartMs = draft.trimStartMs,
                trimEndMs = draft.trimEndMs
            ).toVideoReel(locationTag = creatorCity)

            Result.success(publishedReel)
        } catch (e: CancellationException) {
            throw e
        } catch (e: StorageException) {
            Log.e(TAG, "Cloud Storage upload failed code=${e.errorCode}", e)
            val friendly = when (e.errorCode) {
                StorageException.ERROR_BUCKET_NOT_FOUND,
                StorageException.ERROR_PROJECT_NOT_FOUND ->
                    "Firebase Cloud Storage bucket is not enabled yet. Enable Cloud Storage in Firebase Console and try again."
                StorageException.ERROR_NOT_AUTHENTICATED,
                StorageException.ERROR_NOT_AUTHORIZED ->
                    "Cloud Storage permission denied. Check Firebase Storage rules or sign in with Google."
                StorageException.ERROR_CANCELED ->
                    "Video upload was cancelled."
                else -> e.localizedMessage ?: "Cloud Storage upload failed (code ${e.errorCode})."
            }
            Result.failure(IllegalStateException(friendly, e))
        } catch (e: FirebaseFirestoreException) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(
                IllegalStateException(
                    "Video uploaded to Storage, but saving metadata to Firestore failed: ${e.localizedMessage}",
                    e
                )
            )
        } catch (e: Exception) {
            Log.e(TAG, "Video upload failed", e)
            Result.failure(
                IllegalStateException(e.localizedMessage ?: "Upload failed. Check your connection and try again.", e)
            )
        } finally {
            runCatching { tempTrimmedFile?.delete() }
        }
    }
}
