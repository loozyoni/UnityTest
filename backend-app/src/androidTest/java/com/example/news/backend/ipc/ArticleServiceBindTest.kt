package com.example.news.backend.ipc

import android.content.Intent
import android.os.IBinder
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.rule.ServiceTestRule
import com.example.news.ipc.ArticlesResponse
import com.example.news.ipc.FilterCriteria
import com.example.news.ipc.IArticleService
import com.example.news.ipc.IArticlesCallback
import com.example.news.ipc.IpcConstants
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicReference

/**
 * End-to-end binder test: binds to the real [ArticleService] in the same
 * APK and exercises filter criteria over AIDL. Verifies the production
 * Parcelable wire format works on a real Android process - something
 * Robolectric does not stress.
 */
@RunWith(AndroidJUnit4::class)
class ArticleServiceBindTest {

    @get:Rule
    val serviceRule: ServiceTestRule = ServiceTestRule()

    @Test
    fun apiVersion_matchesContract() {
        val service = bindAndGet()
        assertEquals(IpcConstants.API_VERSION, service.apiVersion)
    }

    @Test
    fun getArticles_withEmptyCriteria_returnsEverything() {
        val service = bindAndGet()
        val response = awaitArticles(service, FilterCriteria.ALL)
        assertEquals(response.totalCount, response.articles.size)
        assertTrue("dataset is non-empty", response.articles.isNotEmpty())
    }

    @Test
    fun getArticles_withTitleQuery_filtersTitleCaseInsensitively() {
        val service = bindAndGet()
        val response = awaitArticles(service, FilterCriteria(titleQuery = "billboard"))
        assertTrue("expected at least one match", response.articles.isNotEmpty())
        assertTrue(
            "every result must contain query in title",
            response.articles.all { it.title.contains("billboard", ignoreCase = true) },
        )
        assertTrue(
            "filtered count should be smaller than total",
            response.articles.size < response.totalCount,
        )
    }

    @Test
    fun getArticles_withRatingsFilter_keepsOnlyMatchingRatings() {
        val service = bindAndGet()
        val response = awaitArticles(service, FilterCriteria(ratings = intArrayOf(4, 5)))
        assertTrue(response.articles.all { it.rating == 4 || it.rating == 5 })
    }

    @Test
    fun getArticles_withCombinedCriteria_appliesAndLogic() {
        val service = bindAndGet()
        val response = awaitArticles(
            service,
            FilterCriteria(titleQuery = "billboard", ratings = intArrayOf(1)),
        )
        assertTrue(response.articles.all { it.title.contains("billboard", ignoreCase = true) })
        assertTrue(response.articles.all { it.rating == 1 })
    }

    private fun bindAndGet(): IArticleService {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val intent = Intent(context, ArticleService::class.java)
        val binder: IBinder = serviceRule.bindService(intent)
        return IArticleService.Stub.asInterface(binder)
    }

    private fun awaitArticles(
        service: IArticleService,
        criteria: FilterCriteria,
    ): ArticlesResponse {
        val latch = CountDownLatch(1)
        val result = AtomicReference<ArticlesResponse?>()
        val errorCode = AtomicReference<Int?>()
        val errorMessage = AtomicReference<String?>()

        service.getArticles(
            criteria,
            object : IArticlesCallback.Stub() {
                override fun onResult(response: ArticlesResponse) {
                    result.set(response)
                    latch.countDown()
                }

                override fun onError(code: Int, message: String?) {
                    errorCode.set(code)
                    errorMessage.set(message)
                    latch.countDown()
                }
            },
        )

        assertTrue(
            "service did not respond within ${TIMEOUT_SECONDS}s",
            latch.await(TIMEOUT_SECONDS, TimeUnit.SECONDS),
        )
        assertNull(
            "expected success but got error code=${errorCode.get()} message=${errorMessage.get()}",
            errorCode.get(),
        )
        return requireNotNull(result.get()) { "result should not be null on success" }
    }

    private companion object {
        const val TIMEOUT_SECONDS: Long = 5
    }
}
