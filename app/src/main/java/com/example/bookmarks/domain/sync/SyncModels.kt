package com.example.bookmarks.domain.sync

/**
 * 同步用的纯数据模型（与 Room Entity / Gson JSON 解耦）。
 * 输入输出全部为数据类，便于 MergeEngine 单元测试。
 */

data class SyncBookmark(
    val id: String,
    val title: String,
    val url: String,
    val note: String = "",
    val folderId: String? = null,
    val isFavorite: Boolean = false,
    val createdAt: Long,
    val updatedAt: Long,
    val deletedAt: Long? = null,
    val deviceId: String,
    val localDirty: Boolean = false,
    val tagIds: List<String> = emptyList(),
)

data class SyncFolder(
    val id: String,
    val name: String,
    val parentId: String? = null,
    val createdAt: Long,
    val updatedAt: Long,
    val deletedAt: Long? = null,
    val deviceId: String,
    val localDirty: Boolean = false,
)

data class SyncTag(
    val id: String,
    val name: String,
    val updatedAt: Long,
    val deletedAt: Long? = null,
    val localDirty: Boolean = false,
)

/** 远端 bookmarks.json 的完整结构 */
data class SyncPayload(
    val version: Int = 1,
    val lastModified: Long = 0L,
    val deviceId: String = "",
    val bookmarks: List<SyncBookmark> = emptyList(),
    val folders: List<SyncFolder> = emptyList(),
    val tags: List<SyncTag> = emptyList(),
)

/** 合并结果：三类实体各自合并后的集合 + 是否需要推送远端 */
data class MergeResult(
    val bookmarks: List<SyncBookmark>,
    val folders: List<SyncFolder>,
    val tags: List<SyncTag>,
    /** 合并结果与远端存在差异，或本地仍有 dirty，需要 PUT */
    val changedVsRemote: Boolean,
    /** 是否仍存在本地脏数据（推送成功后由调用方清除） */
    val hasLocalDirty: Boolean,
)
