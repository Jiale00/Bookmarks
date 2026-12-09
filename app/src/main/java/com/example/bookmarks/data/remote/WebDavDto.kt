package com.example.bookmarks.data.remote

import com.example.bookmarks.domain.sync.SyncBookmark
import com.example.bookmarks.domain.sync.SyncFolder
import com.example.bookmarks.domain.sync.SyncPayload
import com.example.bookmarks.domain.sync.SyncTag
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class RemoteBookmarkDto(
    val id: String,
    val title: String,
    val url: String,
    val note: String = "",
    @SerialName("folderId") val folderId: String? = null,
    val isFavorite: Boolean = false,
    val createdAt: Long,
    val updatedAt: Long,
    val deletedAt: Long? = null,
    val deviceId: String,
    val localDirty: Boolean = false,
    val tagIds: List<String> = emptyList(),
)

@Serializable
data class RemoteFolderDto(
    val id: String,
    val name: String,
    val parentId: String? = null,
    val createdAt: Long,
    val updatedAt: Long,
    val deletedAt: Long? = null,
    val deviceId: String,
    val localDirty: Boolean = false,
)

@Serializable
data class RemoteTagDto(
    val id: String,
    val name: String,
    val updatedAt: Long,
    val deletedAt: Long? = null,
    val localDirty: Boolean = false,
)

@Serializable
data class RemotePayloadDto(
    val version: Int = 1,
    val lastModified: Long = 0L,
    val deviceId: String = "",
    val bookmarks: List<RemoteBookmarkDto> = emptyList(),
    val folders: List<RemoteFolderDto> = emptyList(),
    val tags: List<RemoteTagDto> = emptyList(),
)

fun RemotePayloadDto.toDomain() = SyncPayload(
    version = version,
    lastModified = lastModified,
    deviceId = deviceId,
    bookmarks = bookmarks.map {
        SyncBookmark(
            it.id, it.title, it.url, it.note, it.folderId, it.isFavorite,
            it.createdAt, it.updatedAt, it.deletedAt, it.deviceId, it.localDirty, it.tagIds,
        )
    },
    folders = folders.map {
        SyncFolder(
            it.id, it.name, it.parentId, it.createdAt, it.updatedAt,
            it.deletedAt, it.deviceId, it.localDirty,
        )
    },
    tags = tags.map { SyncTag(it.id, it.name, it.updatedAt, it.deletedAt, it.localDirty) },
)

fun SyncPayload.toDto() = RemotePayloadDto(
    version = version,
    lastModified = lastModified,
    deviceId = deviceId,
    bookmarks = bookmarks.map {
        RemoteBookmarkDto(
            it.id, it.title, it.url, it.note, it.folderId, it.isFavorite,
            it.createdAt, it.updatedAt, it.deletedAt, it.deviceId, it.localDirty, it.tagIds,
        )
    },
    folders = folders.map {
        RemoteFolderDto(
            it.id, it.name, it.parentId, it.createdAt, it.updatedAt,
            it.deletedAt, it.deviceId, it.localDirty,
        )
    },
    tags = tags.map { RemoteTagDto(it.id, it.name, it.updatedAt, it.deletedAt, it.localDirty) },
)
