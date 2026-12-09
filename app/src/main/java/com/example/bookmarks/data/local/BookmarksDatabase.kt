package com.example.bookmarks.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters

@Database(
    entities = [
        BookmarkEntity::class,
        FolderEntity::class,
        TagEntity::class,
        BookmarkTagCrossRef::class,
        TrashEntity::class,
    ],
    version = 2,
    exportSchema = true,
)
@TypeConverters(Converters::class)
abstract class BookmarksDatabase : RoomDatabase() {
    abstract fun bookmarkDao(): BookmarkDao
    abstract fun folderDao(): FolderDao
    abstract fun tagDao(): TagDao
    abstract fun trashDao(): TrashDao
}
