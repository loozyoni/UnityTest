package com.example.news.ui.presentation.filters

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import com.example.news.ui.R
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class TitleQueryFilterControl @Inject constructor() : FilterControl {

    override val id: String = "title-query"

    @Composable
    override fun Render(draft: FilterDraft, onUpdate: (FilterDraft) -> Unit) {
        OutlinedTextField(
            value = draft.titleQuery,
            onValueChange = { newValue -> onUpdate(draft.copy(titleQuery = newValue)) },
            label = { Text(stringResource(R.string.filter_title_query_label)) },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("filter_title_query"),
        )
    }
}
