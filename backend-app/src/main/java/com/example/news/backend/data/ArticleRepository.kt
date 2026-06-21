package com.example.news.backend.data

import com.example.news.ipc.Article
import java.io.IOException
import java.io.InputStream
import java.util.Collections

/**
 * Single source of truth for article data inside the backend app.
 *
 * Loads the bundled JSON exactly once, lazily, on the first call to
 * [getAll]; subsequent calls return the cached, unmodifiable list without
 * touching the file system.
 *
 * Thread-safety: the cache uses a double-checked-locking idiom over a
 * `@Volatile` field so concurrent readers (e.g. multiple binder threads
 * fanning into [com.example.news.backend.ipc.ArticleService]) load at most
 * once and observe a fully-published list.
 */
class ArticleRepository(
    private val source: ArticleJsonSource,
    private val parse: (InputStream) -> List<Article> = ArticleJsonParser::parse,
) {

    private val initLock = Any()

    @Volatile
    private var cached: List<Article>? = null

    /**
     * Returns every article in the bundled dataset.
     *
     * @throws ArticleRepositoryException if the asset cannot be read or
     *         parsed. Wraps the underlying I/O or parse failure.
     */
    @Throws(ArticleRepositoryException::class)
    fun getAll(): List<Article> {
        cached?.let { return it }
        synchronized(initLock) {
            cached?.let { return it }
            val loaded = loadLocked()
            cached = loaded
            return loaded
        }
    }

    /**
     * Drops the cached list. Intended for tests; production code does not
     * need to call this because the dataset is immutable for the lifetime
     * of the process.
     */
    fun invalidate() {
        synchronized(initLock) {
            cached = null
        }
    }

    private fun loadLocked(): List<Article> {
        val parsed: List<Article> = try {
            source.openStream().use { stream -> parse(stream) }
        } catch (e: IOException) {
            throw ArticleRepositoryException("Failed to read articles asset", e)
        } catch (e: ArticleParseException) {
            throw ArticleRepositoryException("Failed to parse articles asset", e)
        } catch (e: RuntimeException) {
            throw ArticleRepositoryException("Unexpected failure loading articles", e)
        }
        return Collections.unmodifiableList(ArrayList(parsed))
    }
}

/**
 * Thrown by [ArticleRepository] when the underlying dataset cannot be
 * loaded. The original cause (I/O or parse error) is always attached.
 */
class ArticleRepositoryException(message: String, cause: Throwable? = null) :
    Exception(message, cause)
