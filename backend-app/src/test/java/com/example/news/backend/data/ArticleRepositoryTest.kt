package com.example.news.backend.data

import com.example.news.ipc.Article
import com.example.news.ipc.RgbColor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.IOException
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger

// Robolectric runs the real org.json so tests that exercise the default parser
// don't hit the android.jar stubs.
@RunWith(RobolectricTestRunner::class)
class ArticleRepositoryTest {

    @Test
    fun getAll_loadsExactlyOnceFromSource() {
        val openCount = AtomicInteger(0)
        val source = ArticleJsonSource {
            openCount.incrementAndGet()
            EMPTY_ARTICLES_JSON.byteInputStream()
        }
        val repo = ArticleRepository(source)

        repo.getAll()
        repo.getAll()
        repo.getAll()

        assertEquals(1, openCount.get())
    }

    @Test
    fun getAll_returnsParsedArticles() {
        val parsed = listOf(
            Article("a", "b", "c", 1, RgbColor(0, 0, 0)),
        )
        val repo = ArticleRepository(
            source = { byteArrayOf(0).inputStream() },
            parse = { parsed },
        )
        assertEquals(parsed, repo.getAll())
    }

    @Test
    fun getAll_returnsSameInstanceOnRepeatedCalls() {
        val repo = ArticleRepository(
            source = { EMPTY_ARTICLES_JSON.byteInputStream() },
        )
        val first = repo.getAll()
        val second = repo.getAll()
        assertSame(first, second)
    }

    @Test
    fun getAll_wrapsIoFailures() {
        val repo = ArticleRepository(
            source = { throw IOException("disk on fire") },
        )
        val ex = assertThrows(ArticleRepositoryException::class.java) { repo.getAll() }
        assertTrue(ex.cause is IOException)
    }

    @Test
    fun getAll_wrapsParseFailures() {
        val repo = ArticleRepository(
            source = { "not json".byteInputStream() },
        )
        assertThrows(ArticleRepositoryException::class.java) { repo.getAll() }
    }

    @Test
    fun returnedList_isUnmodifiable() {
        val repo = ArticleRepository(
            source = { EMPTY_ARTICLES_JSON.byteInputStream() },
        )
        val list = repo.getAll()
        @Suppress("UNCHECKED_CAST")
        assertThrows(UnsupportedOperationException::class.java) {
            (list as MutableList<Article>).clear()
        }
    }

    @Test
    fun invalidate_forcesReload() {
        val openCount = AtomicInteger(0)
        val source = ArticleJsonSource {
            openCount.incrementAndGet()
            EMPTY_ARTICLES_JSON.byteInputStream()
        }
        val repo = ArticleRepository(source)
        repo.getAll()
        repo.invalidate()
        repo.getAll()
        assertEquals(2, openCount.get())
    }

    @Test
    fun concurrentCallers_stillLoadOnlyOnce() {
        val openCount = AtomicInteger(0)
        val source = ArticleJsonSource {
            openCount.incrementAndGet()
            // tiny sleep to widen the race window
            Thread.sleep(5)
            EMPTY_ARTICLES_JSON.byteInputStream()
        }
        val repo = ArticleRepository(source)

        val threads = 16
        val pool = Executors.newFixedThreadPool(threads)
        val ready = CountDownLatch(threads)
        val go = CountDownLatch(1)
        val done = CountDownLatch(threads)

        repeat(threads) {
            pool.submit {
                ready.countDown()
                go.await()
                repo.getAll()
                done.countDown()
            }
        }
        ready.await()
        go.countDown()
        assertTrue(done.await(5, TimeUnit.SECONDS))
        pool.shutdown()

        assertEquals(1, openCount.get())
    }

    private companion object {
        const val EMPTY_ARTICLES_JSON = """{"articles":[]}"""
    }
}
