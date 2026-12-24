package com.ls.entertainment.puzzleidol.data.custom

import kotlinx.serialization.json.Json
import java.net.IDN
import java.net.URL
import java.net.URLEncoder

const val MAX_PICTURES = 50
const val MIN_SIDE = 500
const val MAX_SIDE = 1440
const val MAX_BYTES = 10 * 1024 * 1024
const val MAX_NAME = 30
/** Addresses offered for picking; also keeps them small enough for navigation arguments. */
const val MAX_FOUND = 100
private const val MAX_URL = 1000

/** What the player typed or pasted as an https address, or null when it is not one. */
fun pageUrl(input: String): String? {
    val text = input.trim().let { if ("://" in it) it else "https://$it" }
    if (!text.startsWith("https://", ignoreCase = true)) return null
    return try {
        val url = URL(text)
        if ('.' !in url.host || ' ' in url.host) return null
        "https://" + IDN.toASCII(url.authority) + escape(url.file + url.ref?.let { "#$it" }.orEmpty())
    } catch (_: Exception) {
        null
    }
}

// Only what cannot appear in an address: a pasted one is encoded already and must stay as it is.
private fun escape(text: String): String = buildString {
    for (byte in text.toByteArray()) {
        val char = byte.toInt().toChar()
        if (byte in 33..126 && char !in "\"<>\\^`{|}") append(char)
        else append("%%%02X".format(byte.toInt() and 0xFF))
    }
}

private const val SEARCH = "https://www.google.com/search?safe=active&q="

/**
 * Where the address bar goes: the address that was typed (http is upgraded), otherwise a search
 * for the words. Null when nothing was typed.
 */
fun addressFor(input: String): String? {
    val text = input.trim()
    if (text.isEmpty()) return null
    val address = if (text.startsWith("http://", ignoreCase = true)) "https://" + text.substring(7) else text
    // A space means words, unless it follows a scheme: a pasted address may hold one.
    val looksTyped = ' ' in text && "://" !in text
    return pageUrl(address).takeUnless { looksTyped } ?: searchUrl(text)
}

fun searchUrl(words: String): String = SEARCH + URLEncoder.encode(words.trim(), "UTF-8")

fun isSearchPage(url: String): Boolean = url.startsWith("https://www.google.") && "/search" in url

const val DOMAIN_CHARS = 28

/** The domain a page is really on; a long one keeps its end, which is what names the owner. */
fun domainOf(url: String): String {
    val host = try {
        URL(url).host
    } catch (_: Exception) {
        ""
    }.ifEmpty { url }
    return if (host.length <= DOMAIN_CHARS) host else "…" + host.takeLast(DOMAIN_CHARS - 1)
}

/** The result of collect_images.js. It comes from a web page, so nothing in it is trusted. */
fun pictureUrls(scriptResult: String): List<String> = try {
    Json.decodeFromString<List<String>>(scriptResult)
        .filter { it.startsWith("https://") && it.length <= MAX_URL }
        .filterNot { url -> url.substringBefore('?').lowercase().let { it.endsWith(".svg") || it.endsWith(".gif") } }
        .distinct()
        .take(MAX_FOUND)
} catch (_: IllegalArgumentException) {
    emptyList()
}
