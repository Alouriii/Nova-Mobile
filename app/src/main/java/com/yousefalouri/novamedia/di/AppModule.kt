package com.yousefalouri.novamedia.di

import android.content.Context
import androidx.room.Room
import com.yousefalouri.novamedia.data.MediaStateDao
import com.yousefalouri.novamedia.data.NovaDatabase
import com.yousefalouri.novamedia.data.SourceDao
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
        Room.databaseBuilder(context, NovaDatabase::class.java, "nova-media.db").build()

    @Provides fun provideMediaStateDao(database: NovaDatabase): MediaStateDao = database.mediaStateDao()
    @Provides fun provideSourceDao(database: NovaDatabase): SourceDao = database.sourceDao()
}
