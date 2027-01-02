package com.yousefalouri.novamedia.data

import android.test.InstrumentationTestCase
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking

class SecureTokenStoreInstrumentationTest : InstrumentationTestCase() {
    fun testAccessTokenAndPlaybackUrlAreEncryptedAndRestored() = runBlocking {
        val context = instrumentation.targetContext
        val store = SecureTokenStore(context)
        val fixture = "local-fixture-7391"
        val playbackUrl = "https://media.example/video.m3u8?access_token=sample-sensitive-value"

        try {
            store.saveTmdbToken(fixture)
            assertEquals(fixture, store.tmdbToken.first())
            val storedToken = context.settingsStore.data.first()[
                stringPreferencesKey("tmdb_access_token_encrypted")
            ]
            assertNotNull(storedToken)
            assertFalse(storedToken!!.contains(fixture))

            store.savePlaybackUri("episode-1", playbackUrl)
            assertEquals(playbackUrl, store.playbackUri("episode-1"))
        } finally {
            store.saveTmdbToken("")
            store.clearPlaybackUri("episode-1")
        }
    }
}
