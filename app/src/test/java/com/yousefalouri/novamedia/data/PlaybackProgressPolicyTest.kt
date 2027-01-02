package com.yousefalouri.novamedia.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PlaybackProgressPolicyTest {
    @Test
    fun normalizesNegativeProgress() {
        assertEquals(0, PlaybackProgressPolicy.normalizedPosition(-10))
        assertEquals(0, PlaybackProgressPolicy.normalizedDuration(-20))
    }

    @Test
    fun marksOnlyNearCompletePlaybackAsWatched() {
        assertFalse(PlaybackProgressPolicy.isWatched(89_000, 100_000))
        assertTrue(PlaybackProgressPolicy.isWatched(90_000, 100_000))
        assertFalse(PlaybackProgressPolicy.isWatched(50_000, 0))
    }

    @Test
    fun restartsNearCompleteResumeAndPreservesValidPosition() {
        assertEquals(0, PlaybackProgressPolicy.resumePosition(95_000, 100_000))
        assertEquals(42_000, PlaybackProgressPolicy.resumePosition(42_000, 100_000))
    }
}
