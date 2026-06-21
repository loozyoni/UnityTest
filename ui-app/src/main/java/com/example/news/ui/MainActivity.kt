package com.example.news.ui

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import com.example.news.ui.presentation.filters.FilterControl
import com.example.news.ui.presentation.news.NewsListScreen
import com.example.news.ui.presentation.theme.NewsTheme
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

/**
 * Single launcher activity for the news app.
 *
 * The activity injects the registered set of [FilterControl]s and hands
 * them to [NewsListScreen]; the screen itself stays free of Hilt.
 */
@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject lateinit var filterControls: @JvmSuppressWildcards Set<FilterControl>

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            NewsTheme {
                Surface(color = MaterialTheme.colorScheme.background) {
                    NewsListScreen(filterControls = filterControls)
                }
            }
        }
    }
}
