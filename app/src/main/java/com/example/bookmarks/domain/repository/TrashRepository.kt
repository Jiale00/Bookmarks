package com.example.bookmarks.domain.repository

import com.example.bookmarks.domain.model.TrashedBookmark
import kotlinx.coroutines.flow.Flow

/** 书签回收站：删除进入回收站，可恢复或彻底删除 */
interface TrashRepository {

    fun observeTrash(): Flow<List<TrashedBookmark>>

    /** 把书签移入回收站（原记录写同步墓碑，其它设备同步后也会删除） */
    suspend fun moveToTrash(id: String)

    /** 恢复到书签列表，并标记为脏数据等待同步 */
    suspend fun restore(id: String)

    /** 从回收站彻底删除 */
    suspend fun permanentlyDelete(id: String)

    /** 清空回收站 */
    suspend fun clear()
}
