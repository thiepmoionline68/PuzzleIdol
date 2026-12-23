package com.ls.entertainment.puzzleidol.data.custom

import kotlinx.serialization.json.Json
import java.net.URI
import java.net.URL

const val MAX_PICTURES = 30
const val MIN_SIDE = 500
const val MAX_SIDE = 1440
const val MAX_BYTES = 10 * 1024 * 1024
const val MAX_NAME = 30
/** Addresses offered for picking; also keeps them small enough for navigation arguments. */
const val MAX_FOUND = 100
private const val MAX_URL = 1000

/** What the player typed as an https address, or null when it is not one. */
fun pageUrl(input: String): String? {
    val text = input.trim().let { if ("://" in it) it else "https://$it" }
    if (!text.startsWith("https://", ignoreCase = true)) return null
    return try {
        val url = URL(text)
        if ('.' !in url.host || ' ' in url.host) return null
        URI(url.protocol, url.authority, url.path, url.query, url.ref).toASCIIString()
    } catch (_: Exception) {
        null
    }
}

/** The result of collect_images.js. It comes from a web page, so nothing in it is trusted. */
fun pictureUrls(scriptResult: String): List<String> = try {
    Json.decodeFromString<List<String>>(scriptResult)
        .filter { it.startsWith("https://") && it.length <= MAX_URL }
        .distinct()
        .take(MAX_FOUND)
} catch (_: IllegalArgumentException) {
    emptyList()
}
