package com.example.bookmarks

import com.example.bookmarks.util.HtmlBookmarkParser
import com.example.bookmarks.util.HtmlBookmarkWriter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HtmlBookmarkParserTest {

    private val sampleHtml = """
        <!DOCTYPE NETSCAPE-Bookmark-file-1>
        <META HTTP-EQUIV="Content-Type" CONTENT="text/html; charset=UTF-8">
        <TITLE>Bookmarks</TITLE>
        <H1>Bookmarks</H1>
        <DL><p>
            <DT><H3>工作</H3>
            <DL><p>
                <DT><A HREF="https://example.com" ADD_DATE="1700000000">Example &amp; Co</A>
                <DT><H3>子目录</H3>
                <DL><p>
                    <DT><A HREF="https://sub.example.org">Sub &lt;Page&gt;</A>
                </DL><p>
            </DL><p>
            <DT><A HREF="http://localhost:8080">本地</A>
        </DL><p>
    """.trimIndent()

    @Test
    fun `parses nested folders and items`() {
        val result = HtmlBookmarkParser.parse(sampleHtml)
        assertEquals(3, result.items.size)

        val example = result.items.first { it.url == "https://example.com" }
        assertEquals("Example & Co", example.title)
        assertEquals(listOf("工作"), example.folderPath)
        assertEquals(1700000000L, example.addDate)

        val sub = result.items.first { it.url == "https://sub.example.org" }
        assertEquals("Sub <Page>", sub.title)
        assertEquals(listOf("工作", "子目录"), sub.folderPath)

        val local = result.items.first { it.url == "http://localhost:8080" }
        assertTrue(local.folderPath.isEmpty())
    }

    @Test
    fun `collects folder paths`() {
        val result = HtmlBookmarkParser.parse(sampleHtml)
        assertTrue(result.folderPaths.any { it == listOf("工作") })
        assertTrue(result.folderPaths.any { it == listOf("工作", "子目录") })
    }

    @Test
    fun `writer output can be parsed back`() {
        val bookmarks = listOf(
            com.example.bookmarks.domain.sync.SyncBookmark(
                id = "1", title = "A & B", url = "https://a.com",
                createdAt = 1L, updatedAt = 1L, deviceId = "d", folderId = "f1",
            ),
            com.example.bookmarks.domain.sync.SyncBookmark(
                id = "2", title = "Root", url = "https://root.com",
                createdAt = 1L, updatedAt = 1L, deviceId = "d",
            ),
        )
        val folders = listOf(
            com.example.bookmarks.domain.sync.SyncFolder(
                id = "f1", name = "我的文件夹", createdAt = 1L, updatedAt = 1L, deviceId = "d",
            ),
        )
        val html = HtmlBookmarkWriter.export(bookmarks, folders)
        val parsed = HtmlBookmarkParser.parse(html)

        assertEquals(2, parsed.items.size)
        val a = parsed.items.first { it.url == "https://a.com" }
        assertEquals("A & B", a.title)
        assertEquals(listOf("我的文件夹"), a.folderPath)
    }
}
