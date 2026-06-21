package com.example.news.ui.presentation.filters

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.news.ui.R

@Composable
fun FilterPanel(
    initial: FilterDraft,
    controls: Set<FilterControl>,
    onApply: (FilterDraft) -> Unit,
    onClear: () -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(16.dp),
) {
    var draft by remember(initial) { mutableStateOf(initial) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(contentPadding),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(
            text = stringResource(R.string.filter_panel_title),
            style = MaterialTheme.typography.titleMedium,
        )

        controls.sortedBy { it.id }.forEach { control ->
            androidx.compose.runtime.key(control.id) {
                control.Render(
                    draft = draft,
                    onUpdate = { updated -> draft = updated },
                )
            }
        }

        Spacer(Modifier.height(8.dp))

        androidx.compose.foundation.layout.Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TextButton(
                onClick = {
                    draft = FilterDraft.EMPTY
                    onClear()
                },
                modifier = Modifier.testTag("filter_clear"),
            ) {
                Text(stringResource(R.string.action_clear))
            }
            Button(
                onClick = { onApply(draft) },
                modifier = Modifier.testTag("filter_apply"),
            ) {
                Text(stringResource(R.string.action_apply))
            }
        }
    }
}
