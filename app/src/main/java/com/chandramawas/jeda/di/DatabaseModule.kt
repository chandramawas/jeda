package com.chandramawas.jeda.di

import android.content.Context
import androidx.room.Room
import com.chandramawas.jeda.data.local.JedaDatabase
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideJedaDatabase(
        @ApplicationContext context: Context,
    ): JedaDatabase = Room.databaseBuilder(
        context,
        JedaDatabase::class.java,
        JedaDatabase.DATABASE_NAME,
    ).build()
}
