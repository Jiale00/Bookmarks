package com.example.bookmarks.data.repository

import com.example.bookmarks.data.remote.RemotePayloadDto
import com.example.bookmarks.data.remote.toDomain
import com.example.bookmarks.data.remote.toDto
import com.example.bookmarks.domain.repository.ImportExportRepository
import com.example.bookmarks.domain.repository.SyncRepository
import com.example.bookmarks.domain.sync.SyncBookmark
import com.example.bookmarks.domain.sync.SyncFolder
import com.example.bookmarks.domain.sync.SyncPayload
import com.example.bookmarks.domain.sync.SyncTag
import com.example.bookmarks.util.HtmlBookmarkParser
import com.example.bookmarks.util.HtmlBookmarkWriter
import com.example.bookmarks.util.UrlValidator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ImportExportRepositoryImpl @Inject constructor(
    private val syncRepository: SyncRepository,
    private val json: Json,
) : ImportExportRepository {

    override suspend fun exportJson(): String = withContext(Dispatchers.IO) {
        json.encodeToString(RemotePayloadDto.serializer(), syncRepository.exportSnapshot().toDto())
    }

    override suspend fun importJson(raw: String): String = withContext(Dispatchers.IO) {
        val payload = try {
            json.decodeFromString(RemotePayloadDto.serializer(), raw).toDomain()
        } catch (e: SerializationException) {
            throw IllegalArgumentException("JSON 格式不正确，无法解析")
        } catch (e: IllegalArgumentException) {
            throw IllegalArgumentException("JSON 内容不完整，缺少必要字段")
        }
        if (payload.bookmarks.isEmpty() && payload.folders.isEmpty() && payload.tags.isEmpty()) {
            throw IllegalArgumentException("文件中没有可导入的数据")
        }
        syncRepository.importSnapshot(payload)
    }

    override suspend fun exportHtml(): String = withContext(Dispatchers.IO) {
        val snapshot = syncRepository.exportSnapshot()
        HtmlBookmarkWriter.export(snapshot.bookmarks, snapshot.folders)
    }

    override suspend fun importHtml(html: String): String = withContext(Dispatchers.IO) {
        val parsed = HtmlBookmarkParser.parse(html)
        if (parsed.items.isEmpty()) {
            throw IllegalArgumentException("未在该 HTML 中找到书签")
        }

        val now = System.currentTimeMillis()
        val deviceId = "import-${UUID.randomUUID()}"

        // 路径 -> folderId：复用已存在的同名同级文件夹，否则新建
        val folderIdByPath = mutableMapOf<List<String>, String>()
        val existing = syncRepository.exportSnapshot().folders.filter { it.deletedAt == null }
        fun findExisting(name: String, parentId: String?): SyncFolder? =
            existing.firstOrNull { it.name == name && it.parentId == parentId }

        parsed.folderPaths.forEach { path ->
            var parentId: String? = null
            val built = mutableListOf<String>()
            path.forEach { name ->
                built.add(name)
                val key = built.toList()
                if (folderIdByPath.containsKey(key)) {
                    parentId = folderIdByPath[key]
                } else {
                    val found = findExisting(name, parentId)
                    val id = found?.id ?: UUID.randomUUID().toString()
                    if (found == null) {
                        // 新建文件夹通过合并落库，这里仅构造快照
                        folderIdByPath[key] = id
                    } else {
                        folderIdByPath[key] = id
                    }
                    parentId = id
                }
            }
        }

        val newFolders = folderIdByPath.map { (path, id) ->
            val name = path.last()
            val parentId = if (path.size >= 2) folderIdByPath[path.dropLast(1)] else null
            SyncFolder(
                id = id,
                name = name,
                parentId = parentId,
                createdAt = now,
                updatedAt = now,
                deviceId = deviceId,
                localDirty = true,
            )
        }

        val newBookmarks = parsed.items.mapNotNull { item ->
            val url = UrlValidator.normalize(item.url) ?: return@mapNotNull null
            val folderId = if (item.folderPath.isEmpty()) null else folderIdByPath[item.folderPath]
            val time = item.addDate?.let { it * 1000L } ?: now
            SyncBookmark(
                id = UUID.randomUUID().toString(),
                title = item.title,
                url = url,
                folderId = folderId,
                createdAt = time,
                updatedAt = time,
                deviceId = deviceId,
                localDirty = true,
            )
        }

        val payload = SyncPayload(
            bookmarks = newBookmarks,
            folders = newFolders,
            tags = emptyList(),
        )
        val result = syncRepository.importSnapshot(payload)
        "$result（从 HTML 解析 ${parsed.items.size} 条）"
    }
}
