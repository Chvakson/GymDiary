package ru.arifhusnain.gymdiary.ui.templates

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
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
import ru.arifhusnain.gymdiary.domain.MuscleGroup
import ru.arifhusnain.gymdiary.domain.MuscleGroups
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
    var pendingRemove by remember { mutableStateOf<TemplateExerciseEntity?>(null) }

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
                    "Суперсет — два движения в одном подходе (A затем B). Группа мышц нужна для статистики. Нажми «Сохранить» вверху.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            itemsIndexed(rows, key = { _, row -> row.id }) { index, row ->
                TemplateExerciseEditor(
                    index = index,
                    row = row,
                    onChange = viewModel::updateDraft,
                    onRemove = { pendingRemove = row },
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

    pendingRemove?.let { row ->
        AlertDialog(
            onDismissRequest = { pendingRemove = null },
            title = { Text("Удалить упражнение?") },
            text = { Text(row.nameSnapshot.ifBlank { "Без названия" }) },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.removeExercise(row.id)
                        pendingRemove = null
                    },
                ) { Text("Удалить") }
            },
            dismissButton = {
                TextButton(onClick = { pendingRemove = null }) { Text("Отмена") }
            },
        )
    }

    if (addOpen) {
        var newName by remember { mutableStateOf("") }
        var newGroup by remember { mutableStateOf(MuscleGroup.OTHER) }
        var groupTouched by remember { mutableStateOf(false) }
        AlertDialog(
            onDismissRequest = { addOpen = false },
            title = { Text("Новое упражнение") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = newName,
                        onValueChange = {
                            newName = it
                            if (!groupTouched && it.isNotBlank()) {
                                newGroup = MuscleGroups.classify(it)
                            }
                        },
                        label = { Text("Название") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    MuscleGroupDropdown(
                        selected = newGroup,
                        onSelect = {
                            groupTouched = true
                            newGroup = it
                        },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.addExercise(newName, newGroup)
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

@OptIn(ExperimentalMaterial3Api::class)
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
    val selectedGroup = MuscleGroups.resolve(row.muscleGroup, name)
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
            MuscleGroupDropdown(
                selected = selectedGroup,
                onSelect = { group ->
                    onChange(row.copy(muscleGroup = group.name))
                },
                modifier = Modifier
                    .padding(start = 8.dp)
                    .width(118.dp),
            )
            FilledTonalIconButton(
                onClick = onRemove,
                shape = CircleShape,
                modifier = Modifier.padding(start = 4.dp),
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MuscleGroupDropdown(
    selected: MuscleGroup,
    onSelect: (MuscleGroup) -> Unit,
    modifier: Modifier = Modifier,
) {
    var expanded by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = it },
        modifier = modifier,
    ) {
        OutlinedTextField(
            value = selected.title,
            onValueChange = {},
            readOnly = true,
            singleLine = true,
            label = { Text("Группа", maxLines = 1, softWrap = false) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            modifier = Modifier
                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                .fillMaxWidth(),
        )
        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
        ) {
            MuscleGroups.all.forEach { group ->
                DropdownMenuItem(
                    text = { Text(group.title) },
                    onClick = {
                        onSelect(group)
                        expanded = false
                    },
                )
            }
        }
    }
}
