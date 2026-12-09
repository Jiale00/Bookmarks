package com.example.bookmarks.di

import com.example.bookmarks.data.repository.BookmarkRepositoryImpl
import com.example.bookmarks.data.repository.FolderRepositoryImpl
import com.example.bookmarks.data.repository.TagRepositoryImpl
import com.example.bookmarks.data.repository.TrashRepositoryImpl
import com.example.bookmarks.domain.repository.BookmarkRepository
import com.example.bookmarks.domain.repository.FolderRepository
import com.example.bookmarks.domain.repository.TagRepository
import com.example.bookmarks.domain.repository.TrashRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds
    @Singleton
    abstract fun bindBookmarkRepository(impl: BookmarkRepositoryImpl): BookmarkRepository

    @Binds
    @Singleton
    abstract fun bindFolderRepository(impl: FolderRepositoryImpl): FolderRepository

    @Binds
    @Singleton
    abstract fun bindTagRepository(impl: TagRepositoryImpl): TagRepository

    @Binds
    @Singleton
    abstract fun bindTrashRepository(impl: TrashRepositoryImpl): TrashRepository
}
