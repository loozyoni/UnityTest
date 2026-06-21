package com.example.news.backend.di

import android.content.Context
import com.example.news.backend.ipc.CallerVerifier
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object IpcModule {

    @Provides
    @Singleton
    fun provideCallerVerifier(
        @ApplicationContext context: Context,
    ): CallerVerifier = CallerVerifier(context.packageManager)
}
