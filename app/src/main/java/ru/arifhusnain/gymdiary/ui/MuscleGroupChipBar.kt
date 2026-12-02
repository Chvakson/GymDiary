package ru.arifhusnain.gymdiary.ui

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import ru.arifhusnain.gymdiary.domain.MuscleGroups

@Composable
fun MuscleGroupChipBar(
    selected: String?,
    onSelect: (String?) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        FilterChip(
            selected = selected == null,
            onClick = { onSelect(null) },
            label = { Text("Все", maxLines = 1, softWrap = false) },
        )
        MuscleGroups.all.forEach { group ->
            FilterChip(
                selected = selected == group.name,
                onClick = { onSelect(group.name) },
                label = { Text(group.title, maxLines = 1, softWrap = false) },
            )
        }
    }
}
