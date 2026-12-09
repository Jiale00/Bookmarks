package com.example.bookmarks.domain.repository

import com.example.bookmarks.domain.model.Bookmark
import com.example.bookmarks.domain.model.BookmarkWithTags
import kotlinx.coroutines.flow.Flow

/**
 * 书签仓储接口，定义在 domain 层，实现在 data 层（依赖倒置）。
 */
interface BookmarkRepository {

    fun observeBookmarks(): Flow<List<Bookmark>>

    fun observeBookmarksWithTags(): Flow<List<BookmarkWithTags>>

    suspend fun getById(id: String): Bookmark?

    /** @return true 表示同 URL 已存在（用于去重提示） */
    suspend fun existsByUrl(url: String): Boolean

    /** 去重检测时排除正在编辑的条目自身 */
    suspend fun existsByUrlExcluding(url: String, excludingId: String?): Boolean

    /** 新增或整条更新，自动维护 updatedAt / deviceId / localDirty */
    suspend fun save(bookmark: Bookmark)

    /** 软删除（写入墓碑） */
    suspend fun softDelete(id: String)

    suspend fun clearDirtyFlag(id: String)

    /** 读取某个书签已关联的标签 ID（编辑页回填） */
    suspend fun getTagIdsOf(bookmarkId: String): List<String>

    /** 替换某个书签的标签集合（事务：先清后插） */
    suspend fun replaceTags(bookmarkId: String, tagIds: List<String>)

    /** 把书签移入文件夹；folderId = null 表示移到未分类 */
    suspend fun moveToFolder(bookmarkId: String, folderId: String?)
}
