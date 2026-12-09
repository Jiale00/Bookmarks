package com.example.bookmarks.domain.sync

import javax.inject.Inject
import javax.inject.Singleton

/**
 * 双向合并引擎，纯 Kotlin，无 Android 依赖，可 JVM 单测。
 *
 * 规则（严格对应需求 5.2）：
 * - 仅本地有 → 保留；未删除的标记 localDirty=true 待推送
 * - 仅远端有 → 写入本地（localDirty=false）
 * - 两边都有 → 比较 updatedAt，取较新的一条整记录覆盖；
 *   updatedAt 相同但内容不同 → deviceId 字典序大者胜（确定性）
 * - 墓碑优先：若一方 deletedAt 非空且 deletion 时间更新 → 视为已删除；
 *   若删除方更旧 → 以较新的修改为准（复活）
 */
@Singleton
class MergeEngine @Inject constructor() {

    fun merge(local: SyncPayload, remote: SyncPayload): MergeResult {
        val bookmarks = mergeCollection(
            local = local.bookmarks.associateBy { it.id },
            remote = remote.bookmarks.associateBy { it.id },
        ) { l, r -> bookmarksDiffer(l, r) }

        val folders = mergeCollection(
            local = local.folders.associateBy { it.id },
            remote = remote.folders.associateBy { it.id },
        ) { l, r -> foldersDiffer(l, r) }

        val tags = mergeCollection(
            local = local.tags.associateBy { it.id },
            remote = remote.tags.associateBy { it.id },
        ) { l, r -> tagsDiffer(l, r) }

        val hasLocalDirty = (bookmarks + folders + tags).any { dirtyOf(it) }

        // 需要 PUT 的条件：合并结果 ≠ 远端集合，或本地仍有 dirty
        val differsFromRemote =
            collectionsDiffer(bookmarks, remote.bookmarks) { a, b -> bookmarksDiffer(a, b) } ||
                collectionsDiffer(folders, remote.folders) { a, b -> foldersDiffer(a, b) } ||
                collectionsDiffer(tags, remote.tags) { a, b -> tagsDiffer(a, b) }

        return MergeResult(
            bookmarks = bookmarks,
            folders = folders,
            tags = tags,
            changedVsRemote = differsFromRemote || hasLocalDirty,
            hasLocalDirty = hasLocalDirty,
        )
    }

    private fun <T : Any> mergeCollection(
        local: Map<String, T>,
        remote: Map<String, T>,
        differ: (T, T) -> Boolean,
    ): List<T> {
        val result = mutableMapOf<String, T>()
        (local.keys + remote.keys).forEach { id ->
            val l = local[id]
            val r = remote[id]
            result[id] = when {
                l == null && r != null -> r
                r == null && l != null -> markDirtyIfAlive(l)
                l != null && r != null -> resolveConflict(l, r, differ)
                else -> error("unreachable")
            }
        }
        return result.values.sortedBy { idOf(it) }
    }

    private fun <T : Any> resolveConflict(local: T, remote: T, differ: (T, T) -> Boolean): T {
        val lDeleted = deletedAtOf(local) != null
        val rDeleted = deletedAtOf(remote) != null

        if (lDeleted != rDeleted) {
            val tombstone = if (lDeleted) local else remote
            val live = if (lDeleted) remote else local
            val tombstoneTime = deletedAtOf(tombstone) ?: updatedAtOf(tombstone)
            val liveTime = updatedAtOf(live)
            val winner = if (tombstoneTime >= liveTime) tombstone else live
            // 冲突裁决出的本地记录保留其原有 dirty 状态，不强制打脏
            return winner
        }

        val lUpdated = updatedAtOf(local)
        val rUpdated = updatedAtOf(remote)
        val winner = when {
            lUpdated > rUpdated -> local
            rUpdated > lUpdated -> remote
            // 时间相同：内容相同则任选（保持本地），内容不同按 deviceId 字典序大者胜
            !differ(local, remote) -> local
            deviceIdOf(local) >= deviceIdOf(remote) -> local
            else -> remote
        }
        return winner
    }

    private fun <T : Any> collectionsDiffer(
        merged: List<T>,
        original: List<T>,
        differ: (T, T) -> Boolean,
    ): Boolean {
        val a = merged.associateBy { idOf(it) }
        val b = original.associateBy { idOf(it) }
        if (a.keys != b.keys) return true
        return a.keys.any { key -> differ(a.getValue(key), b.getValue(key)) }
    }

    // ---- 统一访问器 ----
    private fun idOf(v: Any): String = when (v) {
        is SyncBookmark -> v.id
        is SyncFolder -> v.id
        is SyncTag -> v.id
        else -> error("unknown sync entity")
    }

    private fun updatedAtOf(v: Any): Long = when (v) {
        is SyncBookmark -> v.updatedAt
        is SyncFolder -> v.updatedAt
        is SyncTag -> v.updatedAt
        else -> error("unknown sync entity")
    }

    private fun deletedAtOf(v: Any): Long? = when (v) {
        is SyncBookmark -> v.deletedAt
        is SyncFolder -> v.deletedAt
        is SyncTag -> v.deletedAt
        else -> error("unknown sync entity")
    }

    private fun deviceIdOf(v: Any): String = when (v) {
        is SyncBookmark -> v.deviceId
        is SyncFolder -> v.deviceId
        is SyncTag -> "" // Tag 无 deviceId，确定性裁决用空串
        else -> error("unknown sync entity")
    }

    private fun dirtyOf(v: Any): Boolean = when (v) {
        is SyncBookmark -> v.localDirty
        is SyncFolder -> v.localDirty
        is SyncTag -> v.localDirty
        else -> error("unknown sync entity")
    }

    private fun <T : Any> markDirtyIfAlive(v: T): T = when {
        dirtyOf(v) -> v
        deletedAtOf(v) != null -> v
        else -> markDirty(v)
    }

    private fun <T : Any> markDirty(v: T): T = when (v) {
        is SyncBookmark -> v.copy(localDirty = true) as T
        is SyncFolder -> v.copy(localDirty = true) as T
        is SyncTag -> v.copy(localDirty = true) as T
        else -> error("unknown sync entity")
    }

    private fun bookmarksDiffer(a: SyncBookmark, b: SyncBookmark): Boolean =
        a.title != b.title || a.url != b.url || a.note != b.note ||
            a.folderId != b.folderId || a.isFavorite != b.isFavorite ||
            a.createdAt != b.createdAt || a.updatedAt != b.updatedAt ||
            a.deletedAt != b.deletedAt || a.deviceId != b.deviceId || a.tagIds != b.tagIds

    private fun foldersDiffer(a: SyncFolder, b: SyncFolder): Boolean =
        a.name != b.name || a.parentId != b.parentId ||
            a.createdAt != b.createdAt || a.updatedAt != b.updatedAt ||
            a.deletedAt != b.deletedAt || a.deviceId != b.deviceId

    private fun tagsDiffer(a: SyncTag, b: SyncTag): Boolean =
        a.name != b.name || a.updatedAt != b.updatedAt || a.deletedAt != b.deletedAt
}
