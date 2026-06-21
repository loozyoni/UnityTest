package com.example.news.ui.data.repository

import android.os.RemoteException
import android.util.Log
import com.example.news.ipc.ArticlesResponse
import com.example.news.ipc.ErrorCode
import com.example.news.ipc.FilterCriteria
import com.example.news.ipc.IArticleService
import com.example.news.ipc.IArticlesCallback
import com.example.news.ui.data.ipc.ArticleServiceConnection
import com.example.news.ui.data.ipc.ServiceUnavailableException
import com.example.news.ui.domain.model.ArticleResult
import com.example.news.ui.domain.repository.ArticleRepository
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume
import kotlinx.coroutines.suspendCancellableCoroutine

/**
 * Data-layer implementation of [ArticleRepository] backed by the
 * backend's AIDL service.
 *
 *  1. Acquire (lazily binding if needed) the [IArticleService] from
 *     [ArticleServiceConnection].
 *  2. Build a one-shot [IArticlesCallback.Stub] that resumes the
 *     coroutine with [ArticleResult].
 *  3. Translate [RemoteException] / [ServiceUnavailableException] /
 *     unexpected throws to [ArticleResult.Error] so callers never
 *     `try`/`catch` across the IPC boundary.
 */
@Singleton
class ArticleClientRepository @Inject constructor(
    private val connection: ArticleServiceConnection,
) : ArticleRepository {

    override suspend fun getArticles(criteria: FilterCriteria): ArticleResult {
        val service: IArticleService = try {
            connection.acquire()
        } catch (e: ServiceUnavailableException) {
            return ArticleResult.Error(
                ArticleResult.CODE_SERVICE_UNAVAILABLE,
                e.message,
            )
        } catch (e: RuntimeException) {
            Log.e(TAG, "Unexpected failure acquiring service", e)
            return ArticleResult.Error(
                ArticleResult.CODE_SERVICE_UNAVAILABLE,
                e.message,
            )
        }

        return suspendCancellableCoroutine { cont ->
            val callback = object : IArticlesCallback.Stub() {
                override fun onResult(response: ArticlesResponse?) {
                    if (cont.isActive) {
                        if (response == null) {
                            cont.resume(
                                ArticleResult.Error(
                                    ErrorCode.UNKNOWN,
                                    "Backend delivered null response",
                                )
                            )
                        } else {
                            cont.resume(
                                ArticleResult.Success(
                                    articles = response.articles,
                                    totalCount = response.totalCount,
                                )
                            )
                        }
                    }
                }

                override fun onError(code: Int, message: String?) {
                    if (cont.isActive) {
                        cont.resume(ArticleResult.Error(code, message))
                    }
                }
            }

            try {
                service.getArticles(criteria, callback)
            } catch (e: RemoteException) {
                if (cont.isActive) {
                    cont.resume(
                        ArticleResult.Error(
                            ArticleResult.CODE_SERVICE_UNAVAILABLE,
                            e.message,
                        )
                    )
                }
            } catch (e: RuntimeException) {
                if (cont.isActive) {
                    cont.resume(
                        ArticleResult.Error(ErrorCode.UNKNOWN, e.message)
                    )
                }
            }
        }
    }

    private companion object {
        const val TAG = "ArticleClientRepository"
    }
}
