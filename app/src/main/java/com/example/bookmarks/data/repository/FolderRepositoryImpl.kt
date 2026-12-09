package com.example.bookmarks.data.repository

import com.example.bookmarks.data.local.FolderDao
import com.example.bookmarks.data.local.FolderEntity
import com.example.bookmarks.domain.model.Folder
import com.example.bookmarks.domain.repository.FolderRepository
import com.example.bookmarks.domain.repository.SyncTrigger
import com.example.bookmarks.util.DeviceIdProvider
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class FolderRepositoryImpl @Inject constructor(
    private val folderDao: FolderDao,
    private val deviceIdProvider: DeviceIdProvider,
    private val syncTrigger: SyncTrigger,
) : FolderRepository {

    override fun observeFolders(): Flow<List<Folder>> =
        folderDao.observeFolders().map { list -> list.map { it.toDomain() } }

    override suspend fun getById(id: String): Folder? = folderDao.getById(id)?.toDomain()

    override suspend fun save(folder: Folder) {
        val now = System.currentTimeMillis()
        folderDao.insert(
            FolderEntity(
                id = folder.id,
                name = folder.name,
                parentId = folder.parentId,
                createdAt = folder.createdAt,
                updatedAt = now,
                deletedAt = folder.deletedAt,
                deviceId = deviceIdProvider.deviceId,
                localDirty = true,
            ),
        )
        syncTrigger.onDataChanged()
    }

    override suspend fun softDeleteWithBookmarks(id: String) {
        val now = System.currentTimeMillis()
        val newParentId = folderDao.getById(id)?.parentId
        folderDao.softDeleteWithBookmarks(
            id = id,
            newParentId = newParentId,
            deletedAt = now,
            updatedAt = now,
        )
        syncTrigger.onDataChanged()
    }

    private fun FolderEntity.toDomain() = Folder(
        id = id,
        name = name,
        parentId = parentId,
        createdAt = createdAt,
        updatedAt = updatedAt,
        deletedAt = deletedAt,
        deviceId = deviceId,
        localDirty = localDirty,
    )
}
