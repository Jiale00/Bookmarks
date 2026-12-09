package com.example.bookmarks.domain.repository

/** 导入导出：JSON 全量备份 / Netscape HTML 书签互导 */
interface ImportExportRepository {

    /** 导出完整字段 + 同步元数据的 JSON */
    suspend fun exportJson(): String

    /** 导入 JSON 备份，返回提示文案 */
    suspend fun importJson(json: String): String

    /** 导出浏览器可识别的 Netscape HTML 书签文件 */
    suspend fun exportHtml(): String

    /** 导入浏览器导出的 HTML 书签文件，返回提示文案 */
    suspend fun importHtml(html: String): String
}
