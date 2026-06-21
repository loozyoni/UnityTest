package com.example.news.ui.data.ipc

/**
 * Thrown by [ArticleServiceConnection] when binding to the backend's
 * `ArticleService` cannot succeed.
 *
 * Caught inside [com.example.news.ui.data.repository.ArticleClientRepository]
 * and translated into [com.example.news.ui.domain.model.ArticleResult.Error].
 */
class ServiceUnavailableException(message: String, cause: Throwable? = null) :
    Exception(message, cause)
