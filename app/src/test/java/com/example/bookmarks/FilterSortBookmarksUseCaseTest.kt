package com.example.bookmarks

import com.example.bookmarks.domain.model.Bookmark
import com.example.bookmarks.domain.model.BookmarkFilter
import com.example.bookmarks.domain.model.BookmarkWithTags
import com.example.bookmarks.domain.model.SortOption
import com.example.bookmarks.domain.model.Tag
import com.example.bookmarks.domain.usecase.FilterSortBookmarksUseCase
import org.junit.Assert.assertEquals
import org.junit.Test

class FilterSortBookmarksUseCaseTest {

    private val useCase = FilterSortBookmarksUseCase()

    private fun bookmark(
        id: String,
        title: String,
        created: Long = 0,
        updated: Long = 0,
        favorite: Boolean = false,
        folderId: String? = null,
        note: String = "",
        url: String = "https://example.com/$id",
    ) = Bookmark(
        id = id,
        title = title,
        url = url,
        note = note,
        folderId = folderId,
        isFavorite = favorite,
        createdAt = created,
        updatedAt = updated,
        deviceId = "dev",
    )

    private fun tag(id: String, name: String) = Tag(id, name, updatedAt = 0)

    @Test
    fun `sort by updated desc`() {
        val items = listOf(
            BookmarkWithTags(bookmark("1", "A", updated = 100)),
            BookmarkWithTags(bookmark("2", "B", updated = 300)),
            BookmarkWithTags(bookmark("3", "C", updated = 200)),
        )
        val result = useCase(items, "", BookmarkFilter.All, SortOption.UPDATED_DESC)
        assertEquals(listOf("2", "3", "1"), result.map { it.bookmark.id })
    }

    @Test
    fun `sort by created desc`() {
        val items = listOf(
            BookmarkWithTags(bookmark("1", "A", created = 100)),
            BookmarkWithTags(bookmark("2", "B", created = 300)),
        )
        val result = useCase(items, "", BookmarkFilter.All, SortOption.CREATED_DESC)
        assertEquals(listOf("2", "1"), result.map { it.bookmark.id })
    }

    @Test
    fun `sort by title uses pinyin order for Chinese`() {
        // 拼音: an(安) < bei(北) < zhong(中)
        val items = listOf(
            BookmarkWithTags(bookmark("1", "中国")),
            BookmarkWithTags(bookmark("2", "安防")),
            BookmarkWithTags(bookmark("3", "北京")),
        )
        val result = useCase(items, "", BookmarkFilter.All, SortOption.TITLE_ASC)
        assertEquals(listOf("2", "3", "1"), result.map { it.bookmark.id })
    }

    @Test
    fun `filter favorites`() {
        val items = listOf(
            BookmarkWithTags(bookmark("1", "A", favorite = true)),
            BookmarkWithTags(bookmark("2", "B", favorite = false)),
        )
        val result = useCase(items, "", BookmarkFilter.Favorites, SortOption.UPDATED_DESC)
        assertEquals(listOf("1"), result.map { it.bookmark.id })
    }

    @Test
    fun `filter unfiled`() {
        val items = listOf(
            BookmarkWithTags(bookmark("1", "A", folderId = null)),
            BookmarkWithTags(bookmark("2", "B", folderId = "f1")),
        )
        val result = useCase(items, "", BookmarkFilter.Unfiled, SortOption.UPDATED_DESC)
        assertEquals(listOf("1"), result.map { it.bookmark.id })
    }

    @Test
    fun `filter by folder and tag`() {
        val items = listOf(
            BookmarkWithTags(bookmark("1", "A", folderId = "f1")),
            BookmarkWithTags(bookmark("2", "B", folderId = "f2")),
        )
        assertEquals(
            listOf("1"),
            useCase(items, "", BookmarkFilter.ByFolder("f1"), SortOption.UPDATED_DESC)
                .map { it.bookmark.id },
        )

        val tagItems = listOf(
            BookmarkWithTags(bookmark("1", "A"), listOf(tag("t1", "工作"))),
            BookmarkWithTags(bookmark("2", "B"), listOf(tag("t2", "生活"))),
        )
        assertEquals(
            listOf("1"),
            useCase(tagItems, "", BookmarkFilter.ByTag("t1"), SortOption.UPDATED_DESC)
                .map { it.bookmark.id },
        )
    }

    @Test
    fun `search matches title url note and tag`() {
        val items = listOf(
            BookmarkWithTags(bookmark("1", "Kotlin 官网")),
            BookmarkWithTags(bookmark("2", "B", url = "https://github.com/kotlin")),
            BookmarkWithTags(bookmark("3", "C", note = "kotlin 笔记")),
            BookmarkWithTags(bookmark("4", "D"), listOf(tag("t1", "kotlin"))),
            BookmarkWithTags(bookmark("5", "无关")),
        )
        val result = useCase(items, "KOTLIN", BookmarkFilter.All, SortOption.UPDATED_DESC)
        assertEquals(setOf("1", "2", "3", "4"), result.map { it.bookmark.id }.toSet())
    }
}
