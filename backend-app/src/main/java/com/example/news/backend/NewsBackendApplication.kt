package com.example.news.backend

import android.app.Application
import dagger.hilt.android.HiltAndroidApp

/**
 * Application entry point that bootstraps the Hilt dependency graph.
 *
 * All process-scoped singletons ([com.example.news.backend.data.ArticleRepository],
 * [com.example.news.backend.ipc.CallerVerifier], etc.) are created once here
 * and shared by [com.example.news.backend.ui.MainActivity] and
 * [com.example.news.backend.ipc.ArticleService].
 */
@HiltAndroidApp
class NewsBackendApplication : Application()
