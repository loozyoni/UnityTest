package com.example.news.ui.presentation.news

import com.example.news.ipc.Article
import com.example.news.ipc.ErrorCode
import com.example.news.ipc.FilterCriteria
import com.example.news.ipc.RgbColor
import com.example.news.ui.domain.model.ArticleResult
import com.example.news.ui.domain.repository.ArticleRepository
import com.example.news.ui.presentation.filters.FilterDraft
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class NewsListViewModelTest {

    private val dispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `initial load fetches all articles and exposes success state`() = runTest(dispatcher) {
        val repository = StaticArticleRepository(
            ArticleResult.Success(
                articles = listOf(article("Hello"), article("World")),
                totalCount = 42,
            ),
        )
        val vm = NewsListViewModel(repository)

        advanceUntilIdle()

        val state = vm.state.value
        assertFalse(state.isLoading)
        assertEquals(2, state.articles.size)
        assertEquals(42, state.totalCount)
        assertNull(state.error)
        assertEquals(FilterDraft.EMPTY, state.applied)
        assertEquals(1, repository.calls.size)
        assertTrue(repository.calls.first().isEmpty)
    }

    @Test
    fun `apply maps PERMISSION_DENIED to UiError PermissionDenied`() = runTest(dispatcher) {
        val repository = StaticArticleRepository(
            ArticleResult.Error(ErrorCode.PERMISSION_DENIED, "denied"),
        )
        val vm = NewsListViewModel(repository)
        advanceUntilIdle()

        assertEquals(UiError.PermissionDenied, vm.state.value.error)
        assertTrue(vm.state.value.articles.isEmpty())
    }

    @Test
    fun `apply maps DATA_UNAVAILABLE to UiError DataUnavailable`() = runTest(dispatcher) {
        val repository = StaticArticleRepository(
            ArticleResult.Error(ErrorCode.DATA_UNAVAILABLE, "missing"),
        )
        val vm = NewsListViewModel(repository)
        advanceUntilIdle()

        assertEquals(UiError.DataUnavailable, vm.state.value.error)
    }

    @Test
    fun `apply maps service-unavailable code to UiError ServiceUnavailable`() = runTest(dispatcher) {
        val repository = StaticArticleRepository(
            ArticleResult.Error(
                ArticleResult.CODE_SERVICE_UNAVAILABLE,
                "no service",
            ),
        )
        val vm = NewsListViewModel(repository)
        advanceUntilIdle()

        assertEquals(UiError.ServiceUnavailable, vm.state.value.error)
    }

    @Test
    fun `apply cancels the previous in-flight request`() = runTest(dispatcher) {
        val gate = ControlledArticleRepository()
        val vm = NewsListViewModel(gate)

        advanceUntilIdle()
        val first = gate.deferreds[0]

        vm.apply(FilterDraft(titleQuery = "kotlin"))
        advanceUntilIdle()
        val second = gate.deferreds[1]

        first.complete(
            ArticleResult.Success(
                articles = listOf(article("stale")),
                totalCount = 1,
            )
        )
        advanceUntilIdle()

        assertTrue(
            "First request's late reply should not have populated articles",
            vm.state.value.articles.isEmpty(),
        )
        assertTrue(vm.state.value.isLoading)

        second.complete(
            ArticleResult.Success(
                articles = listOf(article("Kotlin Wins")),
                totalCount = 1,
            )
        )
        advanceUntilIdle()

        assertEquals(listOf("Kotlin Wins"), vm.state.value.articles.map { it.title })
        assertEquals("kotlin", vm.state.value.applied.titleQuery)
    }

    @Test
    fun `retry replays the last applied filter`() = runTest(dispatcher) {
        val repository = QueueingArticleRepository(
            ArrayDeque<ArticleResult>().apply {
                add(ArticleResult.Error(ErrorCode.UNKNOWN, "boom"))
                add(
                    ArticleResult.Success(
                        articles = listOf(article("Recovered")),
                        totalCount = 1,
                    )
                )
            },
        )

        val vm = NewsListViewModel(repository)
        advanceUntilIdle()
        assertEquals(UiError.Unknown, vm.state.value.error)

        vm.retry()
        advanceUntilIdle()

        assertNull(vm.state.value.error)
        assertEquals(listOf("Recovered"), vm.state.value.articles.map { it.title })
        assertEquals(2, repository.calls.size)
    }

    private fun article(title: String) = Article(
        title = title,
        description = "desc",
        imageUrl = "https://example.invalid/$title.png",
        rating = 5,
        placeholderColor = RgbColor(0, 0, 0),
    )
}

private class StaticArticleRepository(
    private val response: ArticleResult,
) : ArticleRepository {
    val calls = mutableListOf<FilterCriteria>()
    override suspend fun getArticles(criteria: FilterCriteria): ArticleResult {
        calls += criteria
        return response
    }
}

private class QueueingArticleRepository(
    private val queue: ArrayDeque<ArticleResult>,
) : ArticleRepository {
    val calls = mutableListOf<FilterCriteria>()
    override suspend fun getArticles(criteria: FilterCriteria): ArticleResult {
        calls += criteria
        return queue.removeFirst()
    }
}

private class ControlledArticleRepository : ArticleRepository {
    val deferreds = mutableListOf<CompletableDeferred<ArticleResult>>()
    override suspend fun getArticles(criteria: FilterCriteria): ArticleResult {
        val d = CompletableDeferred<ArticleResult>()
        deferreds += d
        return d.await()
    }
}
