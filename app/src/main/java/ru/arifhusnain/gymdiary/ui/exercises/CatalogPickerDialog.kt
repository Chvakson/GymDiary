package ru.arifhusnain.gymdiary.ui.exercises

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import ru.arifhusnain.gymdiary.ui.CompactCardPaddingH
import ru.arifhusnain.gymdiary.ui.CompactCardPaddingV
import ru.arifhusnain.gymdiary.ui.CompactOutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import ru.arifhusnain.gymdiary.data.repository.ProgressExercise
import ru.arifhusnain.gymdiary.domain.MuscleGroups
import ru.arifhusnain.gymdiary.domain.Notation
import ru.arifhusnain.gymdiary.ui.MuscleGroupChipBar

/**
 * Picks real catalog exercises only (no combined «A · B» rows).
 * @param requireCount 1 = single; 2 = ordered pair for a pair-only template/workout superset (A then B).
 */
@Composable
fun CatalogPickerDialog(
    catalog: List<ProgressExercise>,
    excludeIds: Set<String> = emptySet(),
    title: String = "Упражнение из каталога",
    requireCount: Int = 1,
    onDismiss: () -> Unit,
    onConfirm: (List<ProgressExercise>) -> Unit,
) {
    var query by remember { mutableStateOf("") }
    var filterGroup by rememberSaveable { mutableStateOf<String?>(null) }
    var selectedIds by remember { mutableStateOf<List<String>>(emptyList()) }
    val limit = requireCount.coerceAtLeast(1)

    val filtered = remember(query, catalog, excludeIds, filterGroup) {
        val q = query.trim()
        catalog
            .filter { it.id !in excludeIds }
            .filterNot { Notation.isCombinedCatalogName(it.name) }
            .filter {
                filterGroup == null ||
                    MuscleGroups.resolve(it.muscleGroup, it.name).name == filterGroup
            }
            .filter { q.isEmpty() || it.name.contains(q, ignoreCase = true) }
    }
    val selectedItems = remember(selectedIds, catalog) {
        selectedIds.mapNotNull { id -> catalog.find { it.id == id } }
    }
    val canConfirm = selectedItems.size == limit

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (limit > 1) {
                    Text(
                        "Выбери $limit упражнения по порядку (A затем B).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                CompactOutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    label = { Text("Поиск") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                MuscleGroupChipBar(
                    selected = filterGroup,
                    onSelect = { filterGroup = it },
                    modifier = Modifier.fillMaxWidth(),
                )
                if (filtered.isEmpty()) {
                    Text(
                        when {
                            catalog.isEmpty() ->
                                "Каталог пуст — добавь упражнения в «Упражнения»"
                            filterGroup != null && query.isBlank() ->
                                "Нет упражнений в этой группе"
                            else -> "Ничего не найдено"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 320.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        filtered.forEach { item ->
                            val orderIndex = selectedIds.indexOf(item.id)
                            val isSelected = orderIndex >= 0
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        selectedIds = toggleSelection(
                                            current = selectedIds,
                                            id = item.id,
                                            limit = limit,
                                        )
                                    },
                            ) {
                                Row(
                                    Modifier.padding(horizontal = CompactCardPaddingH, vertical = CompactCardPaddingV),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    if (limit > 1) {
                                        Checkbox(
                                            checked = isSelected,
                                            onCheckedChange = {
                                                selectedIds = toggleSelection(
                                                    current = selectedIds,
                                                    id = item.id,
                                                    limit = limit,
                                                )
                                            },
                                        )
                                    }
                                    Column(Modifier.weight(1f)) {
                                        Text(
                                            buildString {
                                                if (isSelected && limit > 1) {
                                                    append(if (orderIndex == 0) "A · " else "B · ")
                                                }
                                                append(item.name)
                                            },
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            MuscleGroups.resolve(item.muscleGroup, item.name).title,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { if (canConfirm) onConfirm(selectedItems) },
                enabled = canConfirm,
            ) { Text("Добавить") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Отмена") }
        },
    )
}

private fun toggleSelection(
    current: List<String>,
    id: String,
    limit: Int,
): List<String> {
    if (id in current) return current.filterNot { it == id }
    if (current.size >= limit) return current
    return current + id
}
