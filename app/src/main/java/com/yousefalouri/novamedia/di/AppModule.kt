package com.yousefalouri.novamedia.di

import android.content.Context
import androidx.room.Room
import com.yousefalouri.novamedia.data.MediaStateDao
import com.yousefalouri.novamedia.data.CustomListDao
import com.yousefalouri.novamedia.data.CatalogCacheDao
import com.yousefalouri.novamedia.data.CatalogRepository
import com.yousefalouri.novamedia.data.NovaDatabase
import com.yousefalouri.novamedia.data.MIGRATION_1_2
import com.yousefalouri.novamedia.data.MIGRATION_2_3
import com.yousefalouri.novamedia.data.RecentSearchDao
import com.yousefalouri.novamedia.data.SourceDao
import com.yousefalouri.novamedia.data.TmdbCatalogRepository
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {
    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): NovaDatabase =
        Room.databaseBuilder(context, NovaDatabase::class.java, "nova-media.db")
            .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
            .build()

    @Provides fun provideMediaStateDao(database: NovaDatabase): MediaStateDao = database.mediaStateDao()
    @Provides fun provideSourceDao(database: NovaDatabase): SourceDao = database.sourceDao()
    @Provides fun provideCustomListDao(database: NovaDatabase): CustomListDao = database.customListDao()
    @Provides fun provideRecentSearchDao(database: NovaDatabase): RecentSearchDao = database.recentSearchDao()
    @Provides fun provideCatalogCacheDao(database: NovaDatabase): CatalogCacheDao = database.catalogCacheDao()
    @Provides @Singleton
    fun provideCatalogRepository(repository: TmdbCatalogRepository): CatalogRepository = repository
}
