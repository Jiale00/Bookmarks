package com.example.bookmarks.di

import android.content.Context
import androidx.room.Room
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.bookmarks.data.local.BookmarkDao
import com.example.bookmarks.data.local.BookmarksDatabase
import com.example.bookmarks.data.local.FolderDao
import com.example.bookmarks.data.local.TagDao
import com.example.bookmarks.data.local.TrashDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    private val MIGRATION_1_2 = object : Migration(1, 2) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `trash` (
                    `id` TEXT NOT NULL,
                    `title` TEXT NOT NULL,
                    `url` TEXT NOT NULL,
                    `note` TEXT NOT NULL,
                    `folderId` TEXT,
                    `isFavorite` INTEGER NOT NULL,
                    `createdAt` INTEGER NOT NULL,
                    `deletedAt` INTEGER NOT NULL,
                    `deviceId` TEXT NOT NULL,
                    `tagIds` TEXT NOT NULL,
                    PRIMARY KEY(`id`)
                )
                """.trimIndent(),
            )
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_trash_deletedAt` ON `trash` (`deletedAt`)")
        }
    }

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): BookmarksDatabase =
        Room.databaseBuilder(
            context,
            BookmarksDatabase::class.java,
            "bookmarks.db",
        )
            .addMigrations(MIGRATION_1_2)
            .build()

    @Provides
    fun provideBookmarkDao(database: BookmarksDatabase): BookmarkDao = database.bookmarkDao()

    @Provides
    fun provideFolderDao(database: BookmarksDatabase): FolderDao = database.folderDao()

    @Provides
    fun provideTagDao(database: BookmarksDatabase): TagDao = database.tagDao()

    @Provides
    fun provideTrashDao(database: BookmarksDatabase): TrashDao = database.trashDao()
}
