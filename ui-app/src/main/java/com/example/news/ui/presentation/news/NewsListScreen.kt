package com.example.news.ui.presentation.news

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.news.ui.R
import com.example.news.ui.presentation.filters.FilterControl
import com.example.news.ui.presentation.filters.FilterDraft
import com.example.news.ui.presentation.filters.FilterPanel
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NewsListScreen(
    filterControls: Set<FilterControl>,
    viewModel: NewsListViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var sheetOpen by remember { mutableStateOf(false) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val coroutineScope = rememberCoroutineScope()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.title_news_list)) },
                actions = {
                    IconButton(onClick = { sheetOpen = true }) {
                        Icon(
                            imageVector = Icons.Filled.FilterList,
                            contentDescription = stringResource(R.string.action_open_filters),
                        )
                    }
                },
            )
        },
    ) { padding ->
        NewsListContent(
            state = state,
            onRetry = viewModel::retry,
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        )
    }

    if (sheetOpen) {
        // Snapshot the applied draft once when the sheet opens so subsequent
        // background StateFlow emissions (loading flag flips, etc.) don't
        // re-key FilterPanel's internal `draft` state mid-animation.
        val initialDraft = remember { state.applied }

        fun closeAndThen(action: () -> Unit) {
            // Run the state mutation only after the hide animation completes;
            // updating StateFlow mid-animation forces the background screen
            // to recompose during the slide-down and produces visible jank.
            coroutineScope.launch { sheetState.hide() }.invokeOnCompletion {
                sheetOpen = false
                action()
            }
        }

        ModalBottomSheet(
            onDismissRequest = { sheetOpen = false },
            sheetState = sheetState,
            contentWindowInsets = { WindowInsets(0) },
        ) {
            FilterPanel(
                initial = initialDraft,
                controls = filterControls,
                onApply = { draft -> closeAndThen { viewModel.apply(draft) } },
                onClear = { closeAndThen { viewModel.apply(FilterDraft.EMPTY) } },
                // System-bar / IME insets are applied here, at the
                // sheet-content level, rather than inside FilterPanel.
                // Keeping FilterPanel insets-agnostic makes it safe to
                // host in test environments whose Activity hasn't set
                // up an insets controller.
                modifier = Modifier
                    .navigationBarsPadding()
                    .imePadding(),
            )
        }
    }
}

@Composable
private fun NewsListContent(
    state: UiState,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier) {
        when {
            state.isLoading && state.articles.isEmpty() -> {
                CircularProgressIndicator(
                    modifier = Modifier.align(Alignment.Center),
                )
            }
            state.error != null && state.articles.isEmpty() -> {
                ErrorView(
                    error = state.error,
                    onRetry = onRetry,
                    modifier = Modifier.align(Alignment.Center),
                )
            }
            state.articles.isEmpty() -> {
                Text(
                    text = stringResource(R.string.status_empty),
                    modifier = Modifier.align(Alignment.Center),
                )
            }
            else -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    item("count") {
                        Text(
                            text = stringResource(
                                R.string.status_count,
                                state.articles.size,
                                state.totalCount,
                            ),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    items(
                        items = state.articles,
                        key = { article -> "${article.title}|${article.imageUrl}" },
                    ) { article ->
                        ArticleCard(article = article)
                    }
                }
            }
        }
    }
}

@Composable
private fun ErrorView(
    error: UiError,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val message = when (error) {
        UiError.PermissionDenied -> stringResource(R.string.error_permission_denied)
        UiError.DataUnavailable -> stringResource(R.string.error_data_unavailable)
        UiError.ServiceUnavailable -> stringResource(R.string.error_service_unavailable)
        UiError.Unknown -> stringResource(R.string.error_generic)
    }
    Column(
        modifier = modifier.padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(text = message, style = MaterialTheme.typography.bodyLarge)
        Button(onClick = onRetry) {
            Text(stringResource(R.string.action_retry))
        }
    }
}
