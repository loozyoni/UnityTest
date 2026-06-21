package com.example.news.backend.ipc

import android.app.Service
import android.content.Intent
import android.os.Binder
import android.os.IBinder
import android.os.RemoteException
import android.util.Log
import com.example.news.backend.data.ArticleRepository
import com.example.news.backend.data.ArticleRepositoryException
import com.example.news.backend.domain.ArticleFilterEngine
import com.example.news.ipc.ArticlesResponse
import com.example.news.ipc.ErrorCode
import com.example.news.ipc.FilterCriteria
import com.example.news.ipc.IArticleService
import com.example.news.ipc.IArticlesCallback
import com.example.news.ipc.IpcConstants
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineName
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/**
 * The bound service that exposes [IArticleService] over Binder.
 *
 * Dependencies are supplied by Hilt ([ArticleRepository],
 * [CallerVerifier], [ArticleFilterEngine]). The coroutine [scope] stays
 * local because it is tied to this service's lifecycle, not the app scope.
 *
 * Threading contract:
 *  - `onBind` returns the same [IArticleService.Stub] for every caller;
 *    the Android framework dispatches AIDL calls onto a Binder thread pool
 *    inside this process. Multiple calls can run concurrently.
 *  - The stub captures all per-call inputs that depend on Binder identity
 *    (e.g. `Binder.getCallingUid()`) on the Binder thread, then dispatches
 *    the actual work to a [Dispatchers.Default] coroutine so JSON parsing
 *    and filtering never block the Binder pool.
 *  - Replies go back through the caller-supplied [IArticlesCallback];
 *    `RemoteException` (e.g. caller process died mid-flight) is logged
 *    and swallowed so a misbehaving caller cannot crash the backend.
 *
 * Lifecycle:
 *  - [onDestroy] cancels the [scope] so any in-flight work cleans up.
 */
@AndroidEntryPoint
class ArticleService : Service() {

    @Inject lateinit var repository: ArticleRepository
    @Inject lateinit var callerVerifier: CallerVerifier
    @Inject lateinit var filterEngine: ArticleFilterEngine

    private val serviceJob = SupervisorJob()
    private val scopeExceptionHandler = CoroutineExceptionHandler { _, e ->
        Log.e(TAG, "Uncaught exception in service scope", e)
    }
    private val scope = CoroutineScope(
        serviceJob +
            Dispatchers.Default +
            CoroutineName("ArticleService") +
            scopeExceptionHandler
    )

    override fun onBind(intent: Intent?): IBinder = stub

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    private val stub: IArticleService.Stub = object : IArticleService.Stub() {

        override fun getApiVersion(): Int = IpcConstants.API_VERSION

        override fun getArticles(
            criteria: FilterCriteria?,
            callback: IArticlesCallback?,
        ) {
            if (callback == null) {
                Log.w(TAG, "Refusing call with null callback")
                return
            }

            val callingUid = Binder.getCallingUid()
            val callerDescription = callerVerifier.describeCaller(callingUid)

            if (!callerVerifier.isCallerAcceptable(callingUid)) {
                Log.w(TAG, "Rejecting caller (allowlist miss): $callerDescription")
                replySafely(callback) {
                    it.onError(ErrorCode.PERMISSION_DENIED, "Caller is not allowed")
                }
                return
            }

            if (criteria == null) {
                Log.w(TAG, "Rejecting call with null criteria from $callerDescription")
                replySafely(callback) {
                    it.onError(ErrorCode.INVALID_ARGUMENT, "FilterCriteria is required")
                }
                return
            }

            scope.launch {
                handleGetArticles(criteria, callback, callerDescription)
            }
        }
    }

    private suspend fun handleGetArticles(
        criteria: FilterCriteria,
        callback: IArticlesCallback,
        callerDescription: String,
    ) {
        val response = try {
            val all = repository.getAll()
            val filtered = filterEngine.apply(all, criteria)
            ArticlesResponse(articles = filtered, totalCount = all.size)
        } catch (e: ArticleRepositoryException) {
            Log.e(TAG, "Data load failure (caller=$callerDescription)", e)
            replySafely(callback) {
                it.onError(ErrorCode.DATA_UNAVAILABLE, "Articles dataset is unavailable")
            }
            return
        } catch (e: RuntimeException) {
            Log.e(TAG, "Unexpected failure (caller=$callerDescription)", e)
            replySafely(callback) {
                it.onError(ErrorCode.INTERNAL, "Internal error")
            }
            return
        }

        replySafely(callback) { it.onResult(response) }
    }

    private inline fun replySafely(
        callback: IArticlesCallback,
        action: (IArticlesCallback) -> Unit,
    ) {
        try {
            action(callback)
        } catch (e: RemoteException) {
            Log.w(TAG, "Caller process is gone before reply was delivered", e)
        }
    }

    companion object {
        private const val TAG = "ArticleService"
    }
}
