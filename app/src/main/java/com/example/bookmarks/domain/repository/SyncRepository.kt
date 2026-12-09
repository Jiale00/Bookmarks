package com.example.bookmarks.domain.repository

import com.example.bookmarks.domain.sync.SyncPayload
import kotlinx.coroutines.flow.StateFlow

enum class SyncStatus { Idle, Syncing, Success, Error }

data class SyncState(
    val status: SyncStatus = SyncStatus.Idle,
    val message: String? = null,
    val lastSyncTime: Long = 0L,
)

/** WebDAV 远端保存的一次同步快照（文件名即唯一 ID） */
data class SyncHistoryItem(
    val name: String,
    val createdAt: Long = 0L,
)

interface SyncRepository {
    val syncState: StateFlow<SyncState>

    /** 手动/自动同步入口，返回结果文案 */
    suspend fun sync(): String

    /** 测试连接，返回错误文案或成功提示 */
    suspend fun testConnection(): String

    /** 组装本地全量快照（供导出使用） */
    suspend fun exportSnapshot(): SyncPayload

    /** 用外部快照（JSON 导入）与本地数据做 LWW 合并并落库，返回提示文案 */
    suspend fun importSnapshot(payload: SyncPayload): String

    /** 列出 WebDAV 远端历史快照（最多 10 条，最新在前） */
    suspend fun listHistory(): List<SyncHistoryItem>

    /** 回滚到指定历史快照：覆盖本地并推送到 WebDAV 主文件 */
    suspend fun restoreHistory(name: String): String
}
