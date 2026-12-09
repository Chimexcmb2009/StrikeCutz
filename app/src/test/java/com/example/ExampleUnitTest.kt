package com.example

import com.example.data.OnlineMediaAndUpdateService
import com.example.data.StrikePolicyConstants
import com.example.data.UserAccount
import com.example.engine.StrikeEffectsBuilder
import com.example.model.AspectRatioPreset
import com.example.model.SpeedPreset
import com.example.model.VideoClipItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {
    @Test
    fun `effective duration scales with speed preset`() {
        val clip = VideoClipItem(
            uriString = "content://test/clip.mp4",
            displayName = "Clutch.mp4",
            sourceDurationMs = 10_000L,
            trimStartMs = 2_000L,
            trimEndMs = 6_000L,
            speedPreset = SpeedPreset.CLUTCH_0_5X,
        )
        assertEquals(8_000L, clip.effectiveDurationMs)
    }

    @Test
    fun `output dimensions match social aspect ratios`() {
        assertEquals(1080 to 1920, StrikeEffectsBuilder.computeOutputDimensions(AspectRatioPreset.PORTRAIT_9_16, 1080))
        assertEquals(3840 to 2160, StrikeEffectsBuilder.computeOutputDimensions(AspectRatioPreset.LANDSCAPE_16_9, 2160))
        assertEquals(1080 to 1350, StrikeEffectsBuilder.computeOutputDimensions(AspectRatioPreset.FEED_4_5, 1080))
    }

    @Test
    fun `github release tag comparison detects newer versions`() {
        assertTrue(OnlineMediaAndUpdateService.isRemoteTagNewer("v1.1.0", "1.0"))
        assertTrue(OnlineMediaAndUpdateService.isRemoteTagNewer("v1.0.1", "1.0"))
        assertFalse(OnlineMediaAndUpdateService.isRemoteTagNewer("v1.0.0", "1.0"))
        assertFalse(OnlineMediaAndUpdateService.isRemoteTagNewer("0.9.5", "1.0"))
    }

    @Test
    fun `owner admin check requires verified owner email`() {
        val account = UserAccount(userId = "u1", email = StrikePolicyConstants.OWNER_EMAIL, role = "USER")
        assertTrue(account.isAdminOrOwner(StrikePolicyConstants.OWNER_EMAIL, authEmailVerified = true))
        assertFalse(account.isAdminOrOwner(StrikePolicyConstants.OWNER_EMAIL, authEmailVerified = false))
        assertFalse(account.isAdminOrOwner("other@example.com", authEmailVerified = true))
        assertEquals(2L * 60L * 60L * 1000L, StrikePolicyConstants.ACTIVE_SESSION_MS)
        assertEquals(10L * 60L * 60L * 1000L, StrikePolicyConstants.COOLDOWN_MS)
    }
}
