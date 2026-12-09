package com.example.bookmarks.domain.repository

/** 数据写操作后请求一次 debounce 同步；由 worker 层实现，避免 data 层直接依赖 WorkManager。 */
interface SyncTrigger {
    fun onDataChanged()
}
