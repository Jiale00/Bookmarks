package com.example.bookmarks.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface BookmarkDao {

    @Query("SELECT * FROM bookmarks WHERE deletedAt IS NULL ORDER BY updatedAt DESC")
    fun observeActiveBookmarks(): Flow<List<BookmarkEntity>>

    @Query("SELECT * FROM bookmarks")
    suspend fun getAll(): List<BookmarkEntity>

    @Transaction
    @Query("SELECT * FROM bookmarks")
    suspend fun getAllWithTags(): List<BookmarkWithTagsRelation>

    @Transaction
    @Query("SELECT * FROM bookmarks WHERE deletedAt IS NULL ORDER BY updatedAt DESC")
    fun observeBookmarksWithTags(): Flow<List<BookmarkWithTagsRelation>>

    @Query("SELECT * FROM bookmarks WHERE id = :id")
    suspend fun getById(id: String): BookmarkEntity?

    @Query("SELECT * FROM bookmarks WHERE url = :url AND deletedAt IS NULL LIMIT 1")
    suspend fun findActiveByUrl(url: String): BookmarkEntity?

    @Query(
        "SELECT COUNT(*) FROM bookmarks WHERE url = :url AND deletedAt IS NULL " +
            "AND (:excludingId IS NULL OR id != :excludingId)",
    )
    suspend fun countByUrlExcluding(url: String, excludingId: String?): Int

    @Query("SELECT * FROM bookmarks WHERE deletedAt IS NULL AND folderId IS NULL")
    fun observeUnfiledBookmarks(): Flow<List<BookmarkEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(bookmark: BookmarkEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(bookmarks: List<BookmarkEntity>)

    @Update
    suspend fun update(bookmark: BookmarkEntity)

    @Query("UPDATE bookmarks SET deletedAt = :deletedAt, updatedAt = :updatedAt, localDirty = 1 WHERE id = :id")
    suspend fun softDelete(id: String, deletedAt: Long, updatedAt: Long)

    @Query("UPDATE bookmarks SET localDirty = 0 WHERE id = :id")
    suspend fun clearDirtyFlag(id: String)

    @Query("UPDATE bookmarks SET localDirty = 0")
    suspend fun clearAllDirty()

    @Query("SELECT tagId FROM bookmark_tag_cross_ref WHERE bookmarkId = :bookmarkId")
    suspend fun getTagIdsOf(bookmarkId: String): List<String>

    @Query("DELETE FROM bookmark_tag_cross_ref WHERE bookmarkId = :bookmarkId")
    suspend fun clearTags(bookmarkId: String)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertTagLinks(links: List<BookmarkTagCrossRef>)

    @Transaction
    suspend fun replaceTags(bookmarkId: String, tagIds: List<String>) {
        clearTags(bookmarkId)
        if (tagIds.isNotEmpty()) {
            insertTagLinks(tagIds.map { BookmarkTagCrossRef(bookmarkId, it) })
        }
    }

    @Query("UPDATE bookmarks SET folderId = :folderId, updatedAt = :updatedAt, localDirty = 1 WHERE id = :id")
    suspend fun setFolder(id: String, folderId: String?, updatedAt: Long)

    @Query("DELETE FROM bookmarks WHERE deletedAt IS NOT NULL AND deletedAt < :before")
    suspend fun purgeTombstones(before: Long)

    @Query("SELECT COUNT(*) FROM bookmarks")
    suspend fun count(): Int

    @Query("DELETE FROM bookmarks")
    suspend fun deleteAll()

    @Transaction
    suspend fun replaceAll(bookmarks: List<BookmarkEntity>) {
        deleteAll()
        insertAll(bookmarks)
    }
}
