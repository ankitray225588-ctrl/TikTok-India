package com.example

import com.example.data.repository.PrototypeDataSource
import com.example.model.FeedTab
import com.example.model.MainNavDestination
import com.example.viewmodel.TikTokIndiaViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AudioPlaybackStateTest {

    @Test
    fun allInitialReelsHaveBundledVideoAssetsWithAudio() {
        val reels = PrototypeDataSource.initialReels
        assertTrue("Expected non-empty initial reels", reels.isNotEmpty())
        reels.forEach { reel ->
            assertNotNull("Reel ${reel.id} should have a bundled videoRawRes", reel.videoRawRes)
        }
    }

    @Test
    fun defaultSoundStateIsEnabledAndNotPermanentlyMuted() {
        val viewModel = TikTokIndiaViewModel()
        assertTrue(viewModel.uiState.value.isSoundEnabled)
    }

    @Test
    fun soundPreferencePersistsAcrossFeedTabAndNavChanges() {
        val viewModel = TikTokIndiaViewModel()

        // User disables sound
        viewModel.toggleSoundEnabled()
        assertFalse(viewModel.uiState.value.isSoundEnabled)

        // Switching tabs & destinations must preserve the user's sound preference
        viewModel.selectFeedTab(FeedTab.FOLLOWING)
        viewModel.selectMainNav(MainNavDestination.EXPLORE)
        viewModel.selectMainNav(MainNavDestination.HOME)
        viewModel.selectFeedTab(FeedTab.FOR_YOU)
        assertFalse(viewModel.uiState.value.isSoundEnabled)

        // User re-enables sound
        viewModel.setSoundEnabled(true)
        assertTrue(viewModel.uiState.value.isSoundEnabled)
    }

    @Test
    fun likeSaveCommentShareAndFollowWorkAlongsideSoundControls() {
        val viewModel = TikTokIndiaViewModel()
        val firstReel = viewModel.uiState.value.reels.first()

        viewModel.toggleSoundEnabled()
        viewModel.toggleLikeReel(firstReel.id)
        viewModel.toggleSaveReel(firstReel.id)
        viewModel.addComment(firstReel.id, "Great audio track!")
        viewModel.recordShare(firstReel.id, "Copy Link")
        viewModel.toggleFollowCreator(firstReel.creatorId)

        val updated = viewModel.uiState.value.reels.first { it.id == firstReel.id }
        assertEquals(!firstReel.isLiked, updated.isLiked)
        assertEquals(!firstReel.isSaved, updated.isSaved)
        assertEquals(firstReel.commentsCount + 1, updated.commentsCount)
        assertEquals(firstReel.sharesCount + 1, updated.sharesCount)
        assertEquals(!firstReel.isFollowingCreator, updated.isFollowingCreator)
        assertFalse(viewModel.uiState.value.isSoundEnabled)
    }
}
