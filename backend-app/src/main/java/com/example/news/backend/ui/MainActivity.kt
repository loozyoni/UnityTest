package com.example.news.backend.ui

import android.os.Bundle
import android.util.Log
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import com.example.news.backend.R
import com.example.news.backend.data.ArticleRepository
import com.example.news.backend.data.ArticleRepositoryException
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * The backend app's only launcher activity. Its sole purpose is to satisfy
 * the brief's requirement that "the backend app must be independently
 * installable and launchable on its own", and to act as a smoke test:
 * if you can open this app and see the article count, the asset loaded
 * and the data layer is working.
 *
 * [ArticleRepository] is injected by Hilt as a process-scoped singleton,
 * shared with [com.example.news.backend.ipc.ArticleService].
 */
@AndroidEntryPoint
class MainActivity : AppCompatActivity() {

    @Inject lateinit var repository: ArticleRepository

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_main)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        val statusView = findViewById<TextView>(R.id.status)
        statusView.text = getString(R.string.status_loading)

        lifecycleScope.launch {
            statusView.text = renderStatus()
        }
    }

    private suspend fun renderStatus(): String = withContext(Dispatchers.IO) {
        try {
            val count = repository.getAll().size
            getString(R.string.status_ready, count)
        } catch (e: ArticleRepositoryException) {
            Log.e(TAG, "Failed to load dataset for status screen", e)
            getString(R.string.status_failed)
        }
    }

    companion object {
        private const val TAG = "BackendStatusActivity"
    }
}
