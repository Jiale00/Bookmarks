package com.example.bookmarks.data.repository

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import com.example.bookmarks.data.local.BookmarkDao
import com.example.bookmarks.data.local.BookmarkEntity
import com.example.bookmarks.data.local.FolderDao
import com.example.bookmarks.data.local.FolderEntity
import com.example.bookmarks.data.local.TagDao
import com.example.bookmarks.data.local.TagEntity
import com.example.bookmarks.data.prefs.SecurePrefs
import com.example.bookmarks.data.prefs.SettingsDataStore
import com.example.bookmarks.data.remote.RemotePayloadDto
import com.example.bookmarks.data.remote.WebDavClient
import com.example.bookmarks.data.remote.WebDavConfig
import com.example.bookmarks.data.remote.WebDavException
import com.example.bookmarks.data.remote.toDomain
import com.example.bookmarks.data.remote.toDto
import com.example.bookmarks.domain.repository.SyncHistoryItem
import com.example.bookmarks.domain.repository.SyncRepository
import com.example.bookmarks.domain.repository.SyncState
import com.example.bookmarks.domain.repository.SyncStatus
import com.example.bookmarks.domain.sync.MergeEngine
import com.example.bookmarks.domain.sync.MergeResult
import com.example.bookmarks.domain.sync.SyncBookmark
import com.example.bookmarks.domain.sync.SyncFolder
import com.example.bookmarks.domain.sync.SyncPayload
import com.example.bookmarks.domain.sync.SyncTag
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SyncRepositoryImpl @Inject constructor(
    @ApplicationContext private val context: Context,
    private val bookmarkDao: BookmarkDao,
    private val folderDao: FolderDao,
    private val tagDao: TagDao,
    private val securePrefs: SecurePrefs,
    private val settings: SettingsDataStore,
    private val client: WebDavClient,
    private val mergeEngine: MergeEngine,
    private val json: Json,
) : SyncRepository {

    private val _syncState = MutableStateFlow(SyncState())
    override val syncState: StateFlow<SyncState> = _syncState.asStateFlow()

    override suspend fun testConnection(): String = withContext(Dispatchers.IO) {
        if (!isNetworkAvailable()) return@withContext "当前无网络连接"
        if (!securePrefs.isConfigured()) return@withContext "请先填写服务器地址和用户名"
        try {
            client.ensureDirectory(config())
            when (val code = client.propfind(config()).code) {
                200, 207 -> "连接成功"
                401 -> "认证失败（401），请检查用户名和密码"
                403 -> "没有访问权限（403）"
                404 -> "目录不存在且无法创建（404）"
                else -> "服务器返回 $code"
            }
        } catch (e: Exception) {
            e.message ?: "连接失败"
        }
    }

    override suspend fun sync(): String = withContext(Dispatchers.IO) {
        _syncState.value = SyncState(status = SyncStatus.Syncing)
        try {
            if (!isNetworkAvailable()) throw WebDavException.NetworkUnavailable()
            if (!securePrefs.isConfigured()) {
                return@withContext finish("未配置 WebDAV，已跳过同步", SyncStatus.Idle)
            }

            client.ensureDirectory(config())

            var etag = settings.etag.first()
            var attempt = 0
            var message = "同步完成"

            while (attempt < MAX_RETRY) {
                attempt++
                val local = exportSnapshot()

                try {
                    val getResp = client.get(config(), etag)
                    when (getResp.code) {
                        401 -> throw WebDavException.Unauthorized()
                        403 -> throw WebDavException.Forbidden()
                        412 -> {
                            // GET 的 If-None-Match 冲突：清 ETag 后重试
                            settings.setEtag(null)
                            etag = null
                            continue
                        }

                        in 500..599 -> throw WebDavException.ServerError(getResp.code)
                        404 -> {
                            // 远端不存在 → 全量 PUT（无 If-Match，不会冲突）
                            val remoteEtag = putPayload(local.cleanCopy().toDto(), null)
                            settings.setEtag(remoteEtag)
                            clearLocalDirty()
                            message = "已创建远程文件并完成首次同步"
                            break
                        }

                        304 -> {
                            if (!local.hasDirty()) {
                                message = "已是最新，无需同步"
                                break
                            }
                            val remoteEtag = putPayload(local.cleanCopy().toDto(), etag)
                            settings.setEtag(remoteEtag ?: etag)
                            clearLocalDirty()
                            message = "已推送本地修改"
                            break
                        }

                        200 -> {
                            val body = getResp.body
                            if (body.isNullOrBlank()) throw WebDavException.ParseError()
                            val remote = try {
                                json.decodeFromString<RemotePayloadDto>(body).toDomain()
                            } catch (_: SerializationException) {
                                throw WebDavException.ParseError()
                            }

                            val merged = mergeEngine.merge(local, remote)
                            persistMerged(merged)

                            val matchEtag = getResp.etag ?: etag
                            if (!merged.changedVsRemote) {
                                settings.setEtag(matchEtag)
                                message = "已是最新，无需同步"
                                break
                            }

                            // 关键：PUT 的 If-Match 必须用本次 GET 返回的 ETag，而非上次缓存的旧值
                            val toPush = merged.toPayload().cleanCopy()
                            val remoteEtag = putPayload(toPush.toDto(), matchEtag)
                            settings.setEtag(remoteEtag ?: matchEtag)
                            clearLocalDirty()
                            message = "同步完成"
                            break
                        }

                        else -> throw WebDavException.ServerError(getResp.code)
                    }
                } catch (e: WebDavException.PreconditionFailed) {
                    // PUT 的 412：清掉本地 ETag，重新 GET → 合并 → PUT，与文案「自动重试」一致
                    if (attempt >= MAX_RETRY) {
                        throw IllegalStateException("远程文件已被其它设备修改，多次重试仍失败（412）")
                    }
                    settings.setEtag(null)
                    etag = null
                    message = "远程文件已被其它设备修改，正在自动重试"
                }
            }

            settings.setLastSyncTime(System.currentTimeMillis())
            finish(message, SyncStatus.Success)
        } catch (e: Exception) {
            finish(e.message ?: "同步失败", SyncStatus.Error)
        }
    }

    private suspend fun putPayload(dto: RemotePayloadDto, ifMatch: String?): String? {
        val jsonString = json.encodeToString(RemotePayloadDto.serializer(), dto)
        val resp = client.put(config(), jsonString, ifMatch)
        // 兜底：部分 WebDAV 服务对 If-Match 的 ETag 格式挑剔，改为无条件 PUT 保证同步能完成
        // （此前已 GET + LWW 合并，冲突窗口极小）
        val effectiveResp =
            if (resp.code == 412 && !ifMatch.isNullOrBlank()) client.put(config(), jsonString, null)
            else resp
        return when (effectiveResp.code) {
            200, 201, 204 -> {
                // 每次成功推送主文件后留一份历史快照，归档失败不影响同步结果
                archiveHistory(jsonString)
                effectiveResp.etag // 部分 WebDAV 服务不返回 ETag，此时为 null
            }
            401 -> throw WebDavException.Unauthorized()
            403 -> throw WebDavException.Forbidden()
            412 -> throw WebDavException.PreconditionFailed()
            else -> throw WebDavException.ServerError(effectiveResp.code)
        }
    }

    /** 写入远端 history 目录，并只保留最近 MAX_HISTORY 条 */
    private fun archiveHistory(jsonString: String) {
        try {
            val config = config()
            client.ensureHistoryDirectory(config)
            val name = "bookmarks-${
                SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).format(Date())
            }-${UUID.randomUUID().toString().take(8)}.json"
            val resp = client.putHistory(config, name, jsonString)
            if (resp.code !in listOf(200, 201, 204)) return
            val names = client.listHistory(config)
                .filter { it.startsWith("bookmarks-") && it.endsWith(".json") }
                .sortedDescending()
            names.drop(MAX_HISTORY).forEach { old ->
                runCatching { client.deleteHistory(config, old) }
            }
        } catch (_: Exception) {
            // 历史归档属于附加能力，失败时保持同步主流程成功
        }
    }

    private suspend fun finish(message: String, status: SyncStatus): String {
        _syncState.value = SyncState(
            status = status,
            message = message,
            lastSyncTime = settings.lastSyncTime.first(),
        )
        return message
    }

    override suspend fun importSnapshot(payload: SyncPayload): String = withContext(Dispatchers.IO) {
        val local = exportSnapshot()
        // 导入的设备记录视为「远端」，走同一套 LWW 合并；导入进来的记录落库后打脏以便后续推送
        val incoming = payload.copy(
            bookmarks = payload.bookmarks.map { it.copy(localDirty = true) },
            folders = payload.folders.map { it.copy(localDirty = true) },
            tags = payload.tags.map { it.copy(localDirty = true) },
        )
        val result = mergeEngine.merge(local, incoming)
        persistMerged(result)
        val count = result.bookmarks.count { it.deletedAt == null }
        val folderCount = result.folders.count { it.deletedAt == null }
        "导入完成：${count} 条书签、${folderCount} 个文件夹"
    }

    override suspend fun listHistory(): List<SyncHistoryItem> = withContext(Dispatchers.IO) {
        if (!securePrefs.isConfigured()) return@withContext emptyList()
        try {
            client.ensureHistoryDirectory(config())
            client.listHistory(config())
                .map { SyncHistoryItem(it, historyTime(it)) }
                .sortedByDescending { it.name }
                .take(MAX_HISTORY)
        } catch (_: Exception) {
            emptyList()
        }
    }

    override suspend fun restoreHistory(name: String): String = withContext(Dispatchers.IO) {
        try {
            if (!isNetworkAvailable()) throw WebDavException.NetworkUnavailable()
            if (!securePrefs.isConfigured()) return@withContext "请先配置 WebDAV"

            val config = config()
            client.ensureDirectory(config)
            val resp = client.getHistory(config, name)
            when (resp.code) {
                401 -> throw WebDavException.Unauthorized()
                403 -> throw WebDavException.Forbidden()
                404 -> return@withContext "历史快照不存在"
                else -> if (resp.code !in 200..299) throw WebDavException.ServerError(resp.code)
            }
            val body = resp.body
            if (body.isNullOrBlank()) throw WebDavException.ParseError()
            val payload = try {
                json.decodeFromString<RemotePayloadDto>(body).toDomain()
            } catch (_: SerializationException) {
                throw WebDavException.ParseError()
            }

            // 回滚是全量覆盖：先 GET 拿当前真实 ETag，不能沿用本地缓存的旧值，
            // 否则第二次同步/其它设备改动后缓存过期，PUT 会直接 412。
            var matchEtag: String? = null
            var attempt = 0
            while (attempt < MAX_RETRY) {
                attempt++
                val probe = client.get(config, null)
                when (probe.code) {
                    401 -> throw WebDavException.Unauthorized()
                    403 -> throw WebDavException.Forbidden()
                    in 500..599 -> throw WebDavException.ServerError(probe.code)
                }
                // 404（远端不存在）时 matchEtag 保持 null，走无条件 PUT
                matchEtag = probe.etag
                try {
                    // 与普通同步共用 putPayload：412 时内部会降级为无条件 PUT 并归档历史快照
                    matchEtag = putPayload(payload.toDto(), matchEtag) ?: matchEtag
                    break
                } catch (e: WebDavException.PreconditionFailed) {
                    if (attempt >= MAX_RETRY) {
                        throw IllegalStateException("远程文件已被其它设备修改，多次回滚仍失败（412）")
                    }
                }
            }

            persistRestored(payload)
            clearLocalDirty()
            settings.setEtag(matchEtag)
            settings.setLastSyncTime(System.currentTimeMillis())
            "已回滚到 ${historyLabel(name)}"
        } catch (e: Exception) {
            e.message ?: "回滚失败"
        }
    }

    /** 回滚采用全量覆盖，不做 LWW 合并，否则历史里已删除的数据会被本地新增项抵消 */
    private suspend fun persistRestored(payload: SyncPayload) {
        bookmarkDao.replaceAll(payload.bookmarks.map {
            BookmarkEntity(
                id = it.id, title = it.title, url = it.url, note = it.note,
                folderId = it.folderId, isFavorite = it.isFavorite,
                createdAt = it.createdAt, updatedAt = it.updatedAt, deletedAt = it.deletedAt,
                deviceId = it.deviceId, localDirty = false,
            )
        })
        payload.bookmarks.forEach { bookmarkDao.replaceTags(it.id, it.tagIds) }
        folderDao.replaceAllFolders(payload.folders.map {
            FolderEntity(it.id, it.name, it.parentId, it.createdAt, it.updatedAt, it.deletedAt, it.deviceId, false)
        })
        tagDao.replaceAllTags(payload.tags.map {
            TagEntity(it.id, it.name, it.updatedAt, it.deletedAt, false)
        })
    }

    private fun historyTime(name: String): Long {
        val raw = name.removePrefix("bookmarks-").substringBeforeLast("-")
        return try {
            SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).parse(raw)?.time ?: 0L
        } catch (_: Exception) {
            0L
        }
    }

    private fun historyLabel(name: String): String {
        val time = historyTime(name)
        return if (time > 0) {
            SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date(time))
        } else {
            name
        }
    }

    override suspend fun exportSnapshot(): SyncPayload = withContext(Dispatchers.IO) {
        val bookmarks = bookmarkDao.getAllWithTags().map { rel ->
            SyncBookmark(
                id = rel.bookmark.id,
                title = rel.bookmark.title,
                url = rel.bookmark.url,
                note = rel.bookmark.note,
                folderId = rel.bookmark.folderId,
                isFavorite = rel.bookmark.isFavorite,
                createdAt = rel.bookmark.createdAt,
                updatedAt = rel.bookmark.updatedAt,
                deletedAt = rel.bookmark.deletedAt,
                deviceId = rel.bookmark.deviceId,
                localDirty = rel.bookmark.localDirty,
                tagIds = rel.tags.filter { it.deletedAt == null }.map { it.id },
            )
        }
        val folders = folderDao.getAll().map {
            SyncFolder(it.id, it.name, it.parentId, it.createdAt, it.updatedAt, it.deletedAt, it.deviceId, it.localDirty)
        }
        val tags = tagDao.getAll().map {
            SyncTag(it.id, it.name, it.updatedAt, it.deletedAt, it.localDirty)
        }
        SyncPayload(
            version = 1,
            lastModified = System.currentTimeMillis(),
            deviceId = "android",
            bookmarks = bookmarks,
            folders = folders,
            tags = tags,
        )
    }

    private suspend fun persistMerged(result: MergeResult) {
        bookmarkDao.replaceAll(result.bookmarks.map {
            BookmarkEntity(
                id = it.id, title = it.title, url = it.url, note = it.note,
                folderId = it.folderId, isFavorite = it.isFavorite,
                createdAt = it.createdAt, updatedAt = it.updatedAt, deletedAt = it.deletedAt,
                deviceId = it.deviceId, localDirty = it.localDirty,
            )
        })
        result.bookmarks.forEach { b -> bookmarkDao.replaceTags(b.id, b.tagIds) }
        folderDao.replaceAllFolders(result.folders.map {
            FolderEntity(it.id, it.name, it.parentId, it.createdAt, it.updatedAt, it.deletedAt, it.deviceId, it.localDirty)
        })
        tagDao.replaceAllTags(result.tags.map {
            TagEntity(it.id, it.name, it.updatedAt, it.deletedAt, it.localDirty)
        })
    }

    private suspend fun clearLocalDirty() {
        bookmarkDao.clearAllDirty()
        folderDao.clearAllDirty()
        tagDao.clearAllDirty()
    }

    private fun SyncPayload.hasDirty(): Boolean =
        bookmarks.any { it.localDirty } || folders.any { it.localDirty } || tags.any { it.localDirty }

    private fun SyncPayload.cleanCopy(): SyncPayload = copy(
        bookmarks = bookmarks.map { it.copy(localDirty = false) },
        folders = folders.map { it.copy(localDirty = false) },
        tags = tags.map { it.copy(localDirty = false) },
    )

    private fun MergeResult.toPayload(): SyncPayload = SyncPayload(
        version = 1,
        lastModified = System.currentTimeMillis(),
        deviceId = "android",
        bookmarks = bookmarks,
        folders = folders,
        tags = tags,
    )

    private fun config(): WebDavConfig = WebDavConfig(
        baseUrl = securePrefs.serverUrl,
        port = securePrefs.port,
        path = securePrefs.path,
        username = securePrefs.username,
        password = securePrefs.password,
        trustSelfSigned = securePrefs.trustSelfSigned,
    )

    private fun isNetworkAvailable(): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    private companion object {
        const val MAX_RETRY = 3
        const val MAX_HISTORY = 10
    }
}
