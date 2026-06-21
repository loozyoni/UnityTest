package com.example.news.ui.presentation.filters

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.news.ui.R
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class RatingFilterControl @Inject constructor() : FilterControl {

    override val id: String = "rating"

    @OptIn(ExperimentalLayoutApi::class)
    @Composable
    override fun Render(draft: FilterDraft, onUpdate: (FilterDraft) -> Unit) {
        Column {
            Text(
                text = stringResource(R.string.filter_ratings_label),
                style = MaterialTheme.typography.labelLarge,
            )
            Spacer(Modifier.height(8.dp))
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ALLOWED_RATINGS.forEach { rating ->
                    val selected = rating in draft.ratings
                    FilterChip(
                        selected = selected,
                        onClick = {
                            val next = if (selected) draft.ratings - rating else draft.ratings + rating
                            onUpdate(draft.copy(ratings = next))
                        },
                        label = { Text(rating.toString()) },
                    )
                }
            }
        }
    }

    private companion object {
        val ALLOWED_RATINGS: List<Int> = (1..5).toList()
    }
}
