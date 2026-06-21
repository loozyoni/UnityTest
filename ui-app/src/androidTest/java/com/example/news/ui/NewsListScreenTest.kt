package com.example.news.ui

import androidx.activity.ComponentActivity
import androidx.compose.material3.Surface
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.news.ipc.Article
import com.example.news.ipc.RgbColor
import com.example.news.ui.domain.model.ArticleResult
import com.example.news.ui.presentation.filters.FilterDraft
import com.example.news.ui.presentation.filters.FilterPanel
import com.example.news.ui.presentation.filters.RatingFilterControl
import com.example.news.ui.presentation.filters.TitleQueryFilterControl
import com.example.news.ui.presentation.news.NewsListScreen
import com.example.news.ui.presentation.news.NewsListViewModel
import com.example.news.ui.presentation.theme.NewsTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Compose UI tests without Hilt: the screen receives a
 * [NewsListViewModel] backed by [FakeArticleRepository] directly.
 *
 * - [rendersInitialList] drives the full [NewsListScreen] (top bar +
 *   `LazyColumn`) and verifies article rendering.
 * - [applyingTitleFilterIssuesNewQuery] hosts [FilterPanel] directly
 *   rather than going through the [androidx.compose.material3.ModalBottomSheet].
 *   The sheet's enter animation runs in a separate Dialog window and
 *   keeps reattaching the `EditableText` semantics node mid-animation,
 *   producing chronic "node is no longer in the tree" flakes that no
 *   amount of polling reliably fixes. The integration we care about
 *   (FilterControl -> FilterDraft -> ViewModel.apply -> repository ->
 *   UiState) is still exercised end-to-end.
 */
@RunWith(AndroidJUnit4::class)
class NewsListScreenTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private val fake = FakeArticleRepository()

    private val filterControls = setOf(
        TitleQueryFilterControl(),
        RatingFilterControl(),
    )

    private fun seedTwoArticles() {
        fake.criteriaSeen.clear()
        fake.nextResponse.value = ArticleResult.Success(
            articles = listOf(
                Article(
                    title = "Climate report 2026",
                    description = "Coverage of the latest climate update.",
                    imageUrl = "",
                    rating = 5,
                    placeholderColor = RgbColor(0, 128, 255),
                ),
                Article(
                    title = "Markets close higher",
                    description = "Equities rallied on Friday.",
                    imageUrl = "",
                    rating = 3,
                    placeholderColor = RgbColor(200, 200, 0),
                ),
            ),
            totalCount = 2,
        )
    }

    @Test
    fun rendersInitialList() {
        seedTwoArticles()
        composeRule.setContent {
            NewsTheme {
                Surface {
                    NewsListScreen(
                        filterControls = filterControls,
                        viewModel = NewsListViewModel(fake),
                    )
                }
            }
        }

        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodes(hasText("Climate report 2026"))
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Climate report 2026").assertExists()
        composeRule.onNodeWithText("Markets close higher").assertExists()
        composeRule.onAllNodesWithContentDescription("article:", substring = true)
            .assertCountEquals(2)
    }

    @Test
    fun applyingTitleFilterIssuesNewQuery() {
        seedTwoArticles()
        val viewModel = NewsListViewModel(fake)
        composeRule.setContent {
            NewsTheme {
                Surface {
                    FilterPanel(
                        initial = FilterDraft.EMPTY,
                        controls = filterControls,
                        onApply = viewModel::apply,
                        onClear = { viewModel.apply(FilterDraft.EMPTY) },
                    )
                }
            }
        }

        composeRule.waitUntil(timeoutMillis = 10_000) {
            fake.criteriaSeen.isNotEmpty()
        }
        val before = fake.criteriaSeen.size

        fake.nextResponse.value = ArticleResult.Success(
            articles = listOf(
                Article(
                    title = "Climate report 2026",
                    description = "Filtered.",
                    imageUrl = "",
                    rating = 5,
                    placeholderColor = RgbColor(0, 128, 255),
                ),
            ),
            totalCount = 1,
        )

        composeRule.onNodeWithTag("filter_title_query").performTextReplacement("Climate")
        composeRule.onNodeWithTag("filter_apply").performClick()

        composeRule.waitUntil(timeoutMillis = 10_000) {
            fake.criteriaSeen.size > before
        }
        val last = fake.criteriaSeen.last()
        assert(last.titleQuery == "Climate") {
            "Expected title query 'Climate' but was ${last.titleQuery}"
        }
    }
}
