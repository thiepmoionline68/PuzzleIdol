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
    fun addressBar_opensAddresses_andUpgradesHttp() {
        assertEquals("https://x.vn/a", addressFor(" x.vn/a "))
        assertEquals("https://x.vn/a?q=1", addressFor("http://x.vn/a?q=1"))
        assertEquals("https://x.vn/", addressFor("HTTPS://x.vn/"))
    }

    @Test
    fun addressBar_searchesEverythingElse_safely() {
        assertEquals("https://www.google.com/search?safe=active&q=%E1%BA%A3nh+%C3%A1o+d%C3%A0i", addressFor("ảnh áo dài"))
        listOf("meo", "a.b c", "javascript:alert(1)", "file:///sdcard/a.jpg", "intent://x").forEach {
            val url = addressFor(it)!!
            assertEquals(it, true, url.startsWith("https://www.google.com/search?safe=active&q="))
        }
    }

    @Test
    fun addressBar_nothingTyped_isNothing() {
        assertNull(addressFor("   "))
    }

    @Test
    fun closedAddressBar_showsTheRealDomain() {
        assertEquals("x.vn", domainOf("https://x.vn/a/b?q=1"))
        assertEquals("evil.example", domainOf("https://accounts.google.com@evil.example/login"))
        val long = domainOf("https://accounts.google.com.verify-login.security-check.example/")
        assertEquals(true, long.startsWith("…") && long.endsWith("security-check.example"))
        assertEquals(DOMAIN_CHARS, long.length)
        assertEquals("not a url", domainOf("not a url"))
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
