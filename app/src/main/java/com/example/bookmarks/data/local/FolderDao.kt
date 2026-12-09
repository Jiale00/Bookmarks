package com.example.bookmarks.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface FolderDao {

    @Query("SELECT * FROM folders WHERE deletedAt IS NULL ORDER BY createdAt ASC")
    fun observeFolders(): Flow<List<FolderEntity>>

    @Query("SELECT * FROM folders WHERE id = :id")
    suspend fun getById(id: String): FolderEntity?

    @Query("SELECT * FROM folders")
    suspend fun getAll(): List<FolderEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(folder: FolderEntity)

    @Update
    suspend fun update(folder: FolderEntity)

    @Query("UPDATE folders SET deletedAt = :deletedAt, updatedAt = :updatedAt, localDirty = 1 WHERE id = :id")
    suspend fun softDelete(id: String, deletedAt: Long, updatedAt: Long)

    /** 删除文件夹时，把直属书签移到未分类（folderId = null），并打脏标记 */
    @Query(
        "UPDATE bookmarks SET folderId = NULL, updatedAt = :updatedAt, localDirty = 1 " +
            "WHERE folderId = :folderId AND deletedAt IS NULL",
    )
    suspend fun unfileBookmarksOfFolder(folderId: String, updatedAt: Long)

    /** 把子文件夹提升到被删文件夹的父级，避免出现悬挂节点 */
    @Query(
        "UPDATE folders SET parentId = :newParentId, updatedAt = :updatedAt, localDirty = 1 " +
            "WHERE parentId = :oldParentId AND deletedAt IS NULL",
    )
    suspend fun reparentChildren(oldParentId: String, newParentId: String?, updatedAt: Long)

    @Transaction
    suspend fun softDeleteWithBookmarks(
        id: String,
        newParentId: String?,
        deletedAt: Long,
        updatedAt: Long,
    ) {
        softDelete(id, deletedAt, updatedAt)
        unfileBookmarksOfFolder(id, updatedAt)
        reparentChildren(id, newParentId, updatedAt)
    }

    @Query("UPDATE folders SET localDirty = 0 WHERE id = :id")
    suspend fun clearDirtyFlag(id: String)

    @Query("DELETE FROM folders")
    suspend fun deleteAll()

    @Transaction
    suspend fun replaceAllFolders(folders: List<FolderEntity>) {
        deleteAll()
        folders.forEach { insert(it) }
    }

    @Query("UPDATE folders SET localDirty = 0")
    suspend fun clearAllDirty()
}
