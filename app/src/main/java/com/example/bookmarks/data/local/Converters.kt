package com.example.bookmarks.data.local

import androidx.room.TypeConverter

/**
 * Room 类型转换器。
 * - 时间戳与字符串互转（保留早期 schema 兼容）
 * - 回收站标签 ID 列表与字符串互转
 */
class Converters {
    @TypeConverter
    fun timestampToString(value: Long?): String? = value?.toString()

    @TypeConverter
    fun stringToTimestamp(value: String?): Long? = value?.toLongOrNull()

    @TypeConverter
    fun stringListToString(value: List<String>?): String? =
        value?.joinToString(SEPARATOR)

    @TypeConverter
    fun stringToStringList(value: String?): List<String> =
        if (value.isNullOrBlank()) emptyList() else value.split(SEPARATOR).filter { it.isNotEmpty() }

    private companion object {
        const val SEPARATOR = "\u001F"
    }
}
