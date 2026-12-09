package com.example.bookmarks.di

import com.example.bookmarks.domain.repository.SyncRepository
import com.example.bookmarks.domain.repository.ImportExportRepository
import com.example.bookmarks.domain.repository.SyncTrigger
import com.example.bookmarks.data.repository.SyncRepositoryImpl
import com.example.bookmarks.data.repository.ImportExportRepositoryImpl
import com.example.bookmarks.worker.SyncScheduler
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import kotlinx.serialization.json.Json
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object SerializationModule {
    @Provides
    @Singleton
    fun provideJson(): Json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        prettyPrint = false
    }
}

@Module
@InstallIn(SingletonComponent::class)
abstract class SyncModule {
    @Binds
    @Singleton
    abstract fun bindSyncRepository(impl: SyncRepositoryImpl): SyncRepository

    @Binds
    @Singleton
    abstract fun bindImportExportRepository(impl: ImportExportRepositoryImpl): ImportExportRepository

    @Binds
    @Singleton
    abstract fun bindSyncTrigger(impl: SyncScheduler): SyncTrigger
}
