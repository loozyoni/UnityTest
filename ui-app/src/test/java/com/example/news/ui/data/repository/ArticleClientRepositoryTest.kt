package com.example.news.ui.data.repository

import android.os.Binder
import android.os.IBinder
import androidx.test.core.app.ApplicationProvider
import com.example.news.ipc.Article
import com.example.news.ipc.ArticlesResponse
import com.example.news.ipc.ErrorCode
import com.example.news.ipc.FilterCriteria
import com.example.news.ipc.IArticleService
import com.example.news.ipc.IArticlesCallback
import com.example.news.ipc.RgbColor
import com.example.news.ui.data.ipc.ArticleServiceConnection
import com.example.news.ui.data.ipc.ServiceUnavailableException
import com.example.news.ui.domain.model.ArticleResult
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(manifest = Config.NONE)
class ArticleClientRepositoryTest {

    @Test
    fun `success path bridges onResult to ArticleResult Success`() = runTest {
        val articles = listOf(
            Article(
                title = "T",
                description = "D",
                imageUrl = "https://x/y.png",
                rating = 4,
                placeholderColor = RgbColor(1, 2, 3),
            )
        )
        val service = FakeService(
            response = ArticlesResponse(articles = articles, totalCount = 99),
        )
        val repository = ArticleClientRepository(FakeConnection(service))

        val result = repository.getArticles(FilterCriteria())

        assertTrue(result is ArticleResult.Success)
        result as ArticleResult.Success
        assertEquals(99, result.totalCount)
        assertEquals(articles, result.articles)
    }

    @Test
    fun `onError is mapped to ArticleResult Error with the same code`() = runTest {
        val service = FakeService(
            errorCode = ErrorCode.PERMISSION_DENIED,
            errorMessage = "denied",
        )
        val repository = ArticleClientRepository(FakeConnection(service))

        val result = repository.getArticles(FilterCriteria())

        assertTrue(result is ArticleResult.Error)
        result as ArticleResult.Error
        assertEquals(ErrorCode.PERMISSION_DENIED, result.code)
        assertEquals("denied", result.message)
    }

    @Test
    fun `null response from backend becomes UNKNOWN error`() = runTest {
        val service = FakeService(emitNullResponse = true)
        val repository = ArticleClientRepository(FakeConnection(service))

        val result = repository.getArticles(FilterCriteria())

        assertTrue(result is ArticleResult.Error)
        assertEquals(ErrorCode.UNKNOWN, (result as ArticleResult.Error).code)
    }

    @Test
    fun `ServiceUnavailableException maps to CODE_SERVICE_UNAVAILABLE`() = runTest {
        val repository = ArticleClientRepository(
            UnavailableConnection("backend missing"),
        )

        val result = repository.getArticles(FilterCriteria())

        assertTrue(result is ArticleResult.Error)
        result as ArticleResult.Error
        assertEquals(ArticleResult.CODE_SERVICE_UNAVAILABLE, result.code)
        assertEquals("backend missing", result.message)
    }

    @Test
    fun `cancellation of the calling coroutine is observed`() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val service = NeverRespondingService()
        val repository = ArticleClientRepository(FakeConnection(service))

        val scope = CoroutineScope(dispatcher)
        val deferred = scope.async {
            repository.getArticles(FilterCriteria())
        }

        advanceUntilIdle()
        assertTrue(service.callbackInvoked)
        deferred.cancel()
        advanceUntilIdle()
        assertTrue(deferred.isCancelled)
    }

    private class FakeConnection(
        private val service: IArticleService,
    ) : ArticleServiceConnection(ApplicationProvider.getApplicationContext()) {
        override suspend fun acquire(): IArticleService = service
    }

    private class UnavailableConnection(
        private val msg: String,
    ) : ArticleServiceConnection(ApplicationProvider.getApplicationContext()) {
        override suspend fun acquire(): IArticleService =
            throw ServiceUnavailableException(msg)
    }

    private class FakeService(
        private val response: ArticlesResponse? = null,
        private val errorCode: Int = -1,
        private val errorMessage: String? = null,
        private val emitNullResponse: Boolean = false,
    ) : IArticleService.Stub() {
        override fun getApiVersion(): Int = 1
        override fun getArticles(criteria: FilterCriteria, callback: IArticlesCallback) {
            when {
                emitNullResponse -> callback.onResult(null)
                response != null -> callback.onResult(response)
                errorCode != -1 -> callback.onError(errorCode, errorMessage)
                else -> error("FakeService not configured")
            }
        }
        override fun asBinder(): IBinder = Binder()
    }

    private class NeverRespondingService : IArticleService.Stub() {
        @Volatile var callbackInvoked: Boolean = false
        override fun getApiVersion(): Int = 1
        override fun getArticles(criteria: FilterCriteria, callback: IArticlesCallback) {
            callbackInvoked = true
        }
        override fun asBinder(): IBinder = Binder()
    }
}
