package com.ls.entertainment.puzzleidol.data.catalog

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import com.ls.entertainment.puzzleidol.data.model.localized

private fun picture(id: String, url: String = "https://x/$id.png") =
    """{"id":"$id","title":"$id","story":"","imageUrl":"$url"}"""

private fun collection(id: String, title: String, vararg pictures: String) =
    """{"id":"$id","title":"$title","coverUrl":"https://x/c.png","unlockPrice":0,"pictures":[${pictures.joinToString(",")}]}"""

private fun catalog(vararg collections: String) =
    """{"version":1,"collections":[${collections.joinToString(",")}]}"""

class CatalogParserTest {
    @Test
    fun brokenJson_returnsNull() = assertNull(parseCatalog("{oops", false))

    @Test
    fun dropsInvalidPictures() {
        val json = catalog(
            collection(
                "c", "C",
                picture("p1"),
                picture("p2", "http://x/p2.png"),
                """{"id":"p3","title":"p3"}""",
                """{"title":"p4","imageUrl":"https://x/p4.png"}""",
            )
        )
        assertEquals(listOf("p1"), parseCatalog(json, false)!!.collections.single().pictures.map { it.id })
    }

    @Test
    fun assetUrl_onlyWhenAllowed() {
        val json = catalog(collection("c", "C", picture("p", "file:///android_asset/images/p.png")))
        assertNull(parseCatalog(json, false))
        assertNotNull(parseCatalog(json, true))
    }

    @Test
    fun duplicateCollectionIds_keepFirst() {
        val json = catalog(collection("c", "Đầu tiên", picture("a")), collection("c", "Sau", picture("b")))
        assertEquals(listOf("Đầu tiên"), parseCatalog(json, false)!!.collections.map { it.title })
    }

    @Test
    fun duplicatePictureIds_acrossCatalog_keepFirst() {
        val json = catalog(
            collection("c1", "1", picture("a")),
            collection("c2", "2", picture("a"), picture("b")),
        )
        assertEquals(
            listOf(listOf("a"), listOf("b")),
            parseCatalog(json, false)!!.collections.map { c -> c.pictures.map { it.id } },
        )
    }

    @Test
    fun nothingUsable_returnsNull() {
        assertNull(parseCatalog(catalog(), false))
        assertNull(parseCatalog(catalog(collection("", "no id", picture("a"))), false))
        assertNull(parseCatalog(catalog(collection("c", "empty")), false))
    }

    @Test
    fun unknownFields_ignored() {
        val json = catalog(collection("c", "C", picture("a"))).replaceFirst("{", """{"extra":true,""")
        assertNotNull(parseCatalog(json, false))
    }

    @Test
    fun nullOrNumberInOneItem_doesNotDiscardTheCatalog() {
        val json = catalog(
            collection(
                "c", "C",
                picture("good"),
                """{"id":"nullUrl","imageUrl":null}""",
                """{"id":"nullStory","story":null,"imageUrl":"https://x/s.png"}""",
                """{"id":7,"imageUrl":"https://x/7.png"}""",
            )
        )
        assertEquals(
            listOf("good", "nullStory", "7"),
            parseCatalog(json, false)!!.collections.single().pictures.map { it.id },
        )
    }

    @Test
    fun thumbUrl_isOptionalAndValidated() {
        val json = catalog(
            collection(
                "c", "C",
                picture("plain"),
                """{"id":"small","imageUrl":"https://x/big.png","thumbUrl":"https://x/small.png"}""",
                """{"id":"bad","imageUrl":"https://x/big.png","thumbUrl":"http://x/small.png"}""",
            )
        )
        assertEquals(
            listOf("https://x/plain.png", "https://x/small.png", "https://x/big.png"),
            parseCatalog(json, false)!!.collections.single().pictures.map { it.thumbUrl },
        )
    }

    @Test
    fun invalidCover_usesFirstPicture() {
        val json = catalog(collection("c", "C", picture("a"))).replace("https://x/c.png", "")
        assertEquals("https://x/a.png", parseCatalog(json, false)!!.collections.single().coverUrl)
    }

    @Test
    fun defaultAsset_parses() {
        val assets = File("src/main/assets")
        val parsed = parseCatalog(File(assets, "catalog_default.json").readText(), true)!!
        assertEquals(
            listOf("aodai", "street", "cafe", "nature", "flowers"),
            parsed.collections.map { it.id },
        )
        assertEquals(listOf(0, 0, 0, 300, 500), parsed.collections.map { it.unlockPrice })
        assertEquals(List(5) { 10 }, parsed.collections.map { it.pictures.size })
        val bundled = parsed.collections.map { c -> c.pictures.count { it.imageUrl.startsWith("file:") } }
        assertEquals(listOf(3, 3, 3, 1, 1), bundled)
        val urls = parsed.collections.flatMap { c ->
            c.pictures.flatMap { listOf(it.imageUrl, it.thumbUrl) } + c.coverUrl
        }
        urls.filter { it.startsWith("file:") }
            .forEach { assertTrue(it, File(assets, it.removePrefix("file:///android_asset/")).isFile) }
    }

    @Test
    fun englishTitles_areShownToEveryoneButVietnamesePlayers() {
        val json = """{"collections":[{"id":"c","title":"Áo dài","titleEn":"Ao dai","pictures":[
            {"id":"a","title":"Nắng chiều","titleEn":"Evening sun","story":"Cũ","storyEn":"Old","imageUrl":"https://x/a.png"},
            {"id":"b","title":"Chỉ có Việt","imageUrl":"https://x/b.png"}]}]}"""
        val catalog = parseCatalog(json, false)!!

        val english = catalog.localized("de").collections.single()
        assertEquals("Ao dai", english.title)
        assertEquals(listOf("Evening sun", "Chỉ có Việt"), english.pictures.map { it.title })
        assertEquals("Old", english.pictures.first().story)

        assertEquals("Áo dài", catalog.localized("vi").collections.single().title)
        assertEquals("Nắng chiều", catalog.localized("vi").collections.single().pictures.first().title)
    }
}
