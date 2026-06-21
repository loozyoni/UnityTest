package com.example.news.ui.di

import android.content.Context
import com.example.news.ui.data.ipc.ArticleServiceConnection
import com.example.news.ui.data.repository.ArticleClientRepository
import com.example.news.ui.domain.repository.ArticleRepository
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
    fun provideArticleServiceConnection(
        @ApplicationContext context: Context,
    ): ArticleServiceConnection = ArticleServiceConnection(context)

    @Provides
    @Singleton
    fun provideArticleRepository(
        connection: ArticleServiceConnection,
    ): ArticleRepository = ArticleClientRepository(connection)
}
