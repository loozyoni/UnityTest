package com.example.news.ui

import android.app.Application
import dagger.hilt.android.HiltAndroidApp

/**
 * Application entry point that bootstraps the Hilt graph.
 *
 * Process-scoped singletons - notably
 * [com.example.news.ui.domain.repository.ArticleRepository] - are created
 * once here and shared across activities and view-models.
 */
@HiltAndroidApp
class NewsUiApplication : Application()
