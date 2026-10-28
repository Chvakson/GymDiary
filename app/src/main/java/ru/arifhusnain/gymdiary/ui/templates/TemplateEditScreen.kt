package ru.arifhusnain.gymdiary.ui.templates

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ru.arifhusnain.gymdiary.data.local.entity.TemplateExerciseEntity
import ru.arifhusnain.gymdiary.domain.Notation

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TemplateEditScreen(
    viewModel: TemplateEditViewModel,
    onBack: () -> Unit,
) {
    val name by viewModel.name.collectAsStateWithLifecycle()
    val rows by viewModel.drafts.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var addOpen by remember { mutableStateOf(false) }

    LaunchedEffect(viewModel) {
        viewModel.saved.collect {
            snackbarHostState.showSnackbar("Сохранено")
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        Notation.displayTemplateName(name).ifBlank { "Шаблон" },
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Назад")
                    }
                },
                actions = {
                    TextButton(onClick = viewModel::save) {
                        Text("Сохранить")
                    }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                OutlinedTextField(
                    value = name,
                    onValueChange = viewModel::setName,
                    label = { Text("Название шаблона", maxLines = 1, softWrap = false) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                )
            }
            item {
                Text(
                    "Суперсет — два движения в одном подходе (A затем B). Нажми «Сохранить» вверху.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            itemsIndexed(rows, key = { _, row -> row.id }) { index, row ->
                TemplateExerciseEditor(
                    index = index,
                    row = row,
                    onChange = viewModel::updateDraft,
                    onRemove = { viewModel.removeExercise(row.id) },
                )
            }
            item {
                OutlinedButton(
                    onClick = { addOpen = true },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Добавить упражнение")
                }
            }
        }
    }

    if (addOpen) {
        var newName by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { addOpen = false },
            title = { Text("Новое упражнение") },
            text = {
                OutlinedTextField(
                    value = newName,
                    onValueChange = { newName = it },
                    label = { Text("Название") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.addExercise(newName)
                        addOpen = false
                    },
                ) { Text("Добавить") }
            },
            dismissButton = {
                TextButton(onClick = { addOpen = false }) { Text("Отмена") }
            },
        )
    }
}

@Composable
private fun TemplateExerciseEditor(
    index: Int,
    row: TemplateExerciseEntity,
    onChange: (TemplateExerciseEntity) -> Unit,
    onRemove: () -> Unit,
) {
    var name by remember(row.id, row.nameSnapshot) { mutableStateOf(row.nameSnapshot) }
    var partA by remember(row.id, row.partA) { mutableStateOf(row.partA.orEmpty()) }
    var partB by remember(row.id, row.partB) { mutableStateOf(row.partB.orEmpty()) }
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = name,
                onValueChange = {
                    name = it
                    onChange(row.copy(nameSnapshot = it))
                },
                label = { Text("${index + 1}. упражнение", maxLines = 1, softWrap = false) },
                modifier = Modifier.weight(1f),
                singleLine = true,
            )
            FilledTonalIconButton(
                onClick = onRemove,
                shape = CircleShape,
                modifier = Modifier.padding(start = 8.dp),
            ) {
                Icon(Icons.Outlined.Close, contentDescription = "Удалить упражнение")
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(
                checked = row.isSuperset,
                onCheckedChange = { checked ->
                    val a = partA.ifBlank { name.split(" и ").firstOrNull()?.trim().orEmpty() }
                    val b = partB.ifBlank { name.split(" и ").getOrNull(1)?.trim().orEmpty() }
                    partA = a
                    partB = b
                    onChange(
                        row.copy(
                            isSuperset = checked,
                            partA = a.ifBlank { null },
                            partB = b.ifBlank { null },
                        ),
                    )
                },
            )
            Text("суперсет (A и B)", maxLines = 1, softWrap = false)
        }
        if (row.isSuperset) {
            OutlinedTextField(
                value = partA,
                onValueChange = {
                    partA = it
                    onChange(row.copy(partA = it.ifBlank { null }, isSuperset = true))
                },
                label = { Text("A", maxLines = 1, softWrap = false) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
            )
            OutlinedTextField(
                value = partB,
                onValueChange = {
                    partB = it
                    onChange(row.copy(partB = it.ifBlank { null }, isSuperset = true))
                },
                label = { Text("B", maxLines = 1, softWrap = false) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
            )
        }
    }
}
