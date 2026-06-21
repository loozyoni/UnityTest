package com.example.news.backend.di

import com.example.news.backend.domain.ArticleFilterEngine
import com.example.news.backend.domain.FilterEngine
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DomainModule {

    @Provides
    @Singleton
    fun provideArticleFilterEngine(): ArticleFilterEngine = FilterEngine
}
