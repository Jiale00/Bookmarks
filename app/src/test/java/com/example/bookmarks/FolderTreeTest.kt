package com.example.bookmarks

import com.example.bookmarks.domain.model.Folder
import com.example.bookmarks.ui.folder.buildFolderTree
import org.junit.Assert.assertEquals
import org.junit.Test

class FolderTreeTest {

    private fun folder(id: String, name: String, parentId: String? = null) = Folder(
        id = id,
        name = name,
        parentId = parentId,
        createdAt = 0,
        updatedAt = 0,
        deviceId = "dev",
    )

    @Test
    fun `builds nested tree in preorder with depth`() {
        val folders = listOf(
            folder("1", "根A"),
            folder("2", "子A1", "1"),
            folder("3", "孙A1", "2"),
            folder("4", "根B"),
        )
        val tree = buildFolderTree(folders)
        assertEquals(
            listOf("根A" to 0, "子A1" to 1, "孙A1" to 2, "根B" to 0),
            tree.map { it.folder.name to it.depth },
        )
    }

    @Test
    fun `cycle and missing parent fall back to root without duplication`() {
        val folders = listOf(
            folder("1", "A", "2"),
            folder("2", "B", "1"), // 1<->2 成环
        )
        val tree = buildFolderTree(folders)
        assertEquals(2, tree.size)
        assertEquals(setOf("A", "B"), tree.map { it.folder.name }.toSet())
    }
}
