package com.example.bookmarks.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface TagDao {

    @Query("SELECT * FROM tags WHERE deletedAt IS NULL ORDER BY name ASC")
    fun observeTags(): Flow<List<TagEntity>>

    @Query("SELECT * FROM tags WHERE id = :id")
    suspend fun getById(id: String): TagEntity?

    @Query("SELECT * FROM tags WHERE name = :name AND deletedAt IS NULL LIMIT 1")
    suspend fun findByName(name: String): TagEntity?

    @Query("SELECT * FROM tags")
    suspend fun getAll(): List<TagEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(tag: TagEntity)

    @Update
    suspend fun update(tag: TagEntity)

    @Query("UPDATE tags SET deletedAt = :deletedAt, updatedAt = :updatedAt, localDirty = 1 WHERE id = :id")
    suspend fun softDelete(id: String, deletedAt: Long, updatedAt: Long)

    @Query("DELETE FROM bookmark_tag_cross_ref WHERE tagId = :tagId")
    suspend fun unlinkAllByTag(tagId: String)

    @Transaction
    suspend fun softDeleteWithUnlink(id: String, deletedAt: Long, updatedAt: Long) {
        softDelete(id, deletedAt, updatedAt)
        unlinkAllByTag(id)
    }

    @Query("UPDATE tags SET localDirty = 0 WHERE id = :id")
    suspend fun clearDirtyFlag(id: String)

    @Query("DELETE FROM tags")
    suspend fun deleteAll()

    @Transaction
    suspend fun replaceAllTags(tags: List<TagEntity>) {
        deleteAll()
        tags.forEach { insert(it) }
    }

    @Query("UPDATE tags SET localDirty = 0")
    suspend fun clearAllDirty()
}
