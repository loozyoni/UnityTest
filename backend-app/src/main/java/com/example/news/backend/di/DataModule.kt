package com.example.news.backend.di

import android.content.Context
import com.example.news.backend.data.ArticleJsonSource
import com.example.news.backend.data.ArticleRepository
import com.example.news.backend.data.AssetArticleJsonSource
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DataModule {

    @Provides
    @Singleton
    fun provideArticleJsonSource(
        @ApplicationContext context: Context,
    ): ArticleJsonSource = AssetArticleJsonSource(context)

    @Provides
    @Singleton
    fun provideArticleRepository(
        source: ArticleJsonSource,
    ): ArticleRepository = ArticleRepository(source)
}
