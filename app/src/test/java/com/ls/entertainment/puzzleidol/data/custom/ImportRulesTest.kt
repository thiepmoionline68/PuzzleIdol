package com.ls.entertainment.puzzleidol.data.custom

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ImportRulesTest {
    @Test
    fun address_getsHttps_whenNoSchemeIsTyped() {
        assertEquals("https://pexels.com/a?q=1", pageUrl("  pexels.com/a?q=1 "))
        assertEquals("https://x.vn/", pageUrl("https://x.vn/"))
    }

    @Test
    fun address_keepsVietnameseAndSpaces() {
        assertEquals("https://x.vn/tim%20kiem/c%C3%B4", pageUrl("x.vn/tim kiem/cô"))
    }

    @Test
    fun pastedAddress_alreadyEncoded_isNotEncodedTwice() {
        val pasted = "https://vi.wikipedia.org/wiki/%C3%81o_d%C3%A0i?q=a%20b&x=1#top"
        assertEquals(pasted, pageUrl(pasted))
    }

    @Test
    fun scriptResult_dropsFormatsTheImporterCannotUse() {
        val json = """["https://x/a.svg","https://x/b.GIF?w=1","https://x/c.png?f=a.svg"]"""
        assertEquals(listOf("https://x/c.png?f=a.svg"), pictureUrls(json))
    }

    @Test
    fun address_rejectsAnythingButAnHttpsSite() {
        listOf("", "   ", "http://x.vn", "file:///sdcard/a", "javascript:alert(1)", "hello", "https://")
            .forEach { assertNull(it, pageUrl(it)) }
    }

    @Test
    fun scriptResult_keepsDistinctHttpsAddresses() {
        val json = """["https://x/a.jpg","http://x/b.jpg","data:image/png;base64,AA","https://x/a.jpg","https://x/c"]"""
        assertEquals(listOf("https://x/a.jpg", "https://x/c"), pictureUrls(json))
    }

    @Test
    fun scriptResult_garbageIsNothing() {
        listOf("null", "", "{}", "[1,", "\"a\"").forEach { assertEquals(emptyList<String>(), pictureUrls(it)) }
    }

    @Test
    fun scriptResult_isCapped() {
        val json = (1..150).joinToString(",", "[", "]") { "\"https://x/$it\"" }
        assertEquals(MAX_FOUND, pictureUrls(json).size)
    }
}
