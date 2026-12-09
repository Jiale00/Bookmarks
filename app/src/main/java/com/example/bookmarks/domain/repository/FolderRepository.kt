package com.example.bookmarks.domain.repository

import com.example.bookmarks.domain.model.Folder
import kotlinx.coroutines.flow.Flow

interface FolderRepository {

    fun observeFolders(): Flow<List<Folder>>

    suspend fun getById(id: String): Folder?

    suspend fun save(folder: Folder)

    /** 软删除文件夹，并把其下书签移到未分类（folderId = null） */
    suspend fun softDeleteWithBookmarks(id: String)
}
