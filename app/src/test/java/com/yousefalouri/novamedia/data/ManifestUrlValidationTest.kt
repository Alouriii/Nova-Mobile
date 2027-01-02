package com.yousefalouri.novamedia.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class ManifestUrlValidationTest {
    @Test
    fun acceptsHttpsManifestAndTrimsWhitespace() {
        assertEquals(
            "https://provider.example/manifest.json",
            validateManifestUrl("  https://provider.example/manifest.json  "),
        )
    }

    @Test
    fun rejectsInsecureOrCredentialBearingUrls() {
        assertThrows(IllegalArgumentException::class.java) {
            validateManifestUrl("http://provider.example/manifest.json")
        }
        assertThrows(IllegalArgumentException::class.java) {
            validateManifestUrl("https://user:password@provider.example/manifest.json")
        }
    }

    @Test
    fun rejectsUrlWithoutAValidHost() {
        assertThrows(IllegalArgumentException::class.java) {
            validateManifestUrl("https:///manifest.json")
        }
    }

    @Test
    fun rejectsFragmentsAndUnsupportedSchemes() {
        assertThrows(IllegalArgumentException::class.java) {
            validateManifestUrl("https://provider.example/manifest.json#settings")
        }
        assertThrows(IllegalArgumentException::class.java) {
            validateManifestUrl("file:///data/local/manifest.json")
        }
    }

    @Test
    fun sourceDisplayUrlDoesNotExposePathOrQueryTokens() {
        assertEquals(
            "https://provider.example/",
            safeManifestDisplayUrl("https://provider.example/private/manifest?access_token=hidden"),
        )
    }

    @Test
    fun rejectsOverlongManifestUrl() {
        assertThrows(IllegalArgumentException::class.java) {
            validateManifestUrl("https://provider.example/" + "a".repeat(2_050))
        }
    }

    @Test
    fun preservesExplicitPortWithoutCredentialsInDisplayUrl() {
        assertEquals(
            "https://provider.example:8443/",
            safeManifestDisplayUrl("https://provider.example:8443/private/manifest.json"),
        )
    }
}
