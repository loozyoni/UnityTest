package com.example.news.ui.data.ipc

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.os.IBinder
import android.util.Log
import com.example.news.ipc.IArticleService
import com.example.news.ipc.IpcConstants
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Long-lived holder of a binder connection to the backend's
 * `ArticleService`.
 */
@Singleton
open class ArticleServiceConnection @Inject constructor(
    private val appContext: Context,
) {

    private val mutex = Mutex()

    @Volatile
    private var cachedService: IArticleService? = null

    @Volatile
    private var pending: CompletableDeferred<IArticleService>? = null

    private val connection: ServiceConnection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, binder: IBinder?) {
            val stub = binder?.let { IArticleService.Stub.asInterface(it) }
            cachedService = stub
            val waiter = pending
            pending = null
            if (stub != null) {
                waiter?.complete(stub)
            } else {
                waiter?.completeExceptionally(
                    ServiceUnavailableException("Backend returned a null binder")
                )
            }
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            Log.w(TAG, "Backend service disconnected; will re-bind on next request")
            cachedService = null
        }

        override fun onNullBinding(name: ComponentName?) {
            Log.e(TAG, "Backend returned null binding from $name")
            cachedService = null
            val waiter = pending
            pending = null
            waiter?.completeExceptionally(
                ServiceUnavailableException("Null binding from backend service")
            )
        }

        override fun onBindingDied(name: ComponentName?) {
            Log.e(TAG, "Backend binding died for $name")
            cachedService = null
            try {
                appContext.unbindService(this)
            } catch (e: IllegalArgumentException) {
                // Already unbound by the framework.
            }
            val waiter = pending
            pending = null
            waiter?.completeExceptionally(
                ServiceUnavailableException("Binding to backend service died")
            )
        }
    }

    @Throws(ServiceUnavailableException::class)
    open suspend fun acquire(): IArticleService {
        cachedService?.let { return it }
        return mutex.withLock {
            cachedService?.let { return@withLock it }

            val deferred = CompletableDeferred<IArticleService>()
            pending = deferred

            val intent = Intent(IpcConstants.BIND_ARTICLE_SERVICE_ACTION).apply {
                component = ComponentName(
                    IpcConstants.BACKEND_PACKAGE,
                    IpcConstants.SERVICE_CLASS_NAME,
                )
            }
            val started = try {
                appContext.bindService(intent, connection, Context.BIND_AUTO_CREATE)
            } catch (e: SecurityException) {
                pending = null
                throw ServiceUnavailableException(
                    "Not permitted to bind to backend service (signature mismatch?)",
                    e,
                )
            }
            if (!started) {
                pending = null
                try {
                    appContext.unbindService(connection)
                } catch (e: IllegalArgumentException) {
                    // Connection was never registered; ignore.
                }
                throw ServiceUnavailableException(
                    "bindService returned false; is the backend APK installed?"
                )
            }

            deferred.await()
        }
    }

    fun release() {
        cachedService = null
        try {
            appContext.unbindService(connection)
        } catch (e: IllegalArgumentException) {
            // Not bound; ignore.
        }
    }

    private companion object {
        const val TAG = "ArticleSvcConnection"
    }
}
