package com.chandramawas.jeda.di

import com.chandramawas.jeda.domain.fuzzy.MamdaniFuzzyEngine
import com.chandramawas.jeda.domain.session.CrossAppSessionTracker
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object FuzzyModule {

    @Provides
    @Singleton
    fun provideMamdaniFuzzyEngine(): MamdaniFuzzyEngine = MamdaniFuzzyEngine()

    @Provides
    @Singleton
    fun provideCrossAppSessionTracker(): CrossAppSessionTracker = CrossAppSessionTracker()
}
