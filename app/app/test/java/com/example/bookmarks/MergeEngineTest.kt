package com.example.bookmarks

import com.example.bookmarks.domain.sync.MergeEngine
import com.example.bookmarks.domain.sync.SyncBookmark
import com.example.bookmarks.domain.sync.SyncPayload
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MergeEngineTest {

    private val engine = MergeEngine()

    private fun bookmark(
        id: String,
        title: String,
        updated: Long,
        deleted: Long? = null,
        device: String = "devA",
        dirty: Boolean = false,
    ) = SyncBookmark(
        id = id, title = title, url = "https://$id.com", createdAt = 0,
        updatedAt = updated, deletedAt = deleted, deviceId = device, localDirty = dirty,
    )

    private fun payload(vararg items: SyncBookmark) = SyncPayload(bookmarks = items.toList())

    @Test
    fun `only local item is kept and marked dirty`() {
        val result = engine.merge(payload(bookmark("1", "本地", 100)), payload())
        assertEquals(1, result.bookmarks.size)
        assertEquals("本地", result.bookmarks[0].title)
        assertTrue(result.bookmarks[0].localDirty)
        assertTrue(result.changedVsRemote)
    }

    @Test
    fun `only remote item is written locally`() {
        val result = engine.merge(payload(), payload(bookmark("1", "远端", 100)))
        assertEquals(1, result.bookmarks.size)
        assertEquals("远端", result.bookmarks[0].title)
        assertEquals(false, result.bookmarks[0].localDirty)
    }

    @Test
    fun `newer updatedAt wins`() {
        val local = payload(bookmark("1", "本地新", 200))
        val remote = payload(bookmark("1", "远端旧", 100))
        val result = engine.merge(local, remote)
        assertEquals("本地新", result.bookmarks[0].title)
    }

    @Test
    fun `remote newer wins`() {
        val local = payload(bookmark("1", "本地旧", 100))
        val remote = payload(bookmark("1", "远端新", 200))
        val result = engine.merge(local, remote)
        assertEquals("远端新", result.bookmarks[0].title)
    }

    @Test
    fun `equal updatedAt uses deviceId lexicographic order`() {
        val local = payload(bookmark("1", "设备A", 100, device = "aaa"))
        val remote = payload(bookmark("1", "设备Z", 100, device = "zzz"))
        val result = engine.merge(local, remote)
        assertEquals("设备Z", result.bookmarks[0].title)
    }

    @Test
    fun `equal updatedAt same device keeps local`() {
        val local = payload(bookmark("1", "本地", 100, device = "same"))
        val remote = payload(bookmark("1", "远端", 100, device = "same"))
        val result = engine.merge(local, remote)
        assertEquals("本地", result.bookmarks[0].title)
    }

    @Test
    fun `tombstone newer than edit wins - deletion`() {
        // 本地：已删除（墓碑时间 300，updatedAt 300）
        val local = payload(bookmark("1", "已删", 300, deleted = 300))
        // 远端：未删但修改更早（200）
        val remote = payload(bookmark("1", "远端编辑", 200))
        val result = engine.merge(local, remote)
        assertNotNull(result.bookmarks[0].deletedAt)
    }

    @Test
    fun `tombstone older than edit loses - revival`() {
        // 本地墓碑时间 100，但远端修改 300 → 复活
        val local = payload(bookmark("1", "已删", 100, deleted = 100))
        val remote = payload(bookmark("1", "复活", 300))
        val result = engine.merge(local, remote)
        assertNull(result.bookmarks[0].deletedAt)
        assertEquals("复活", result.bookmarks[0].title)
    }

    @Test
    fun `both deleted keeps newer tombstone`() {
        val local = payload(bookmark("1", "A", 100, deleted = 100))
        val remote = payload(bookmark("1", "B", 200, deleted = 200))
        val result = engine.merge(local, remote)
        assertEquals("B", result.bookmarks[0].title)
    }

    @Test
    fun `identical local and remote needs no push`() {
        val item = bookmark("1", "相同", 100, device = "same")
        val result = engine.merge(payload(item), payload(item))
        assertEquals(false, result.changedVsRemote)
        assertEquals(false, result.hasLocalDirty)
    }
}
