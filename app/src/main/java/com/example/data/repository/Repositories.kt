package com.example.data.repository

import com.example.model.ChatThread
import com.example.model.Creator
import com.example.model.NotificationItem
import com.example.model.UserProfile
import com.example.model.VideoReel

/**
 * Clean repository contracts designed so Firebase Authentication,
 * Cloud Firestore, and Firebase Cloud Storage implementations can
 * be swapped in without changing Compose UI screens or ViewModel logic.
 */

interface AuthRepository {
    // TODO: Connect FirebaseAuth.getInstance() for Phone OTP, Email/Password, and CredentialManager Google Sign-In
    suspend fun signInWithPhonePrototype(phoneDigits: String): Result<UserProfile>
    suspend fun signInWithEmailPrototype(email: String, password: String): Result<UserProfile>
    suspend fun signInWithGooglePrototype(): Result<UserProfile>
    suspend fun createAccountPrototype(
        fullName: String,
        handle: String,
        contact: String
    ): Result<UserProfile>
    suspend fun sendPasswordResetPrototype(contactOrEmail: String): Result<String>
    suspend fun continueAsGuestPrototype(): UserProfile
}

interface FeedRepository {
    // TODO: Connect FirebaseFirestore ("reels" collection) and FirebaseStorage ("reels/{userId}/{reelId}.mp4")
    fun getInitialReels(): List<VideoReel>
    fun getPopularCreators(): List<Creator>
    fun getExploreCategories(): List<String>
}

interface MessagingRepository {
    // TODO: Connect FirebaseFirestore ("users/{uid}/notifications" and "chats/{threadId}/messages")
    fun getInitialNotifications(): List<NotificationItem>
    fun getInitialChatThreads(): List<ChatThread>
}

interface ProfileRepository {
    // TODO: Connect FirebaseFirestore ("users/{uid}") and FirebaseStorage ("avatars/{uid}.jpg")
    fun getDefaultProfile(): UserProfile
}
