package com.yousefalouri.novamedia.data

import java.net.URI

internal fun validateManifestUrl(raw: String): String {
    require(raw.length <= 2_048) { "Manifest URL is too long." }
    val uri = URI(raw.trim()).normalize()
    require(uri.scheme.equals("https", ignoreCase = true)) { "Use an HTTPS manifest URL." }
    require(!uri.host.isNullOrBlank() && uri.userInfo == null) {
        "Manifest URL must have a valid host and no embedded credentials."
    }
    require(uri.fragment == null) { "Manifest URL must not include a fragment." }
    return uri.toASCIIString()
}

internal fun safeManifestDisplayUrl(raw: String): String {
    val uri = URI(raw)
    val port = if (uri.port >= 0) ":${uri.port}" else ""
    return "${uri.scheme}://${uri.host}$port/"
}
