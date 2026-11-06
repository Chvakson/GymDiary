package ru.arifhusnain.gymdiary.ui.templates

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ru.arifhusnain.gymdiary.data.local.entity.TemplateExerciseEntity
import ru.arifhusnain.gymdiary.domain.MuscleGroup
import ru.arifhusnain.gymdiary.domain.MuscleGroups
import ru.arifhusnain.gymdiary.domain.Notation
import ru.arifhusnain.gymdiary.ui.exercises.CatalogPickerDialog

private enum class AddPickerMode { Single, Superset }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TemplateEditScreen(
    viewModel: TemplateEditViewModel,
    onBack: () -> Unit,
) {
    val name by viewModel.name.collectAsStateWithLifecycle()
    val rows by viewModel.drafts.collectAsStateWithLifecycle()
    val catalog by viewModel.catalog.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var addMode by remember { mutableStateOf<AddPickerMode?>(null) }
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
            verticalArrangement = Arrangement.spacedBy(14.dp),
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
                    "Добавь упражнение или суперсет из каталога. Суперсет — два движения в одном подходе (A затем B). Нажми «Сохранить» вверху.",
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
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { addMode = AddPickerMode.Single },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("Добавить упражнение")
                    }
                    OutlinedButton(
                        onClick = { addMode = AddPickerMode.Superset },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("Добавить суперсет")
                    }
                }
            }
        }
    }

    pendingRemove?.let { row ->
        AlertDialog(
            onDismissRequest = { pendingRemove = null },
            title = { Text("Удалить?") },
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

    when (addMode) {
        AddPickerMode.Single -> {
            CatalogPickerDialog(
                catalog = catalog,
                excludeIds = rows.map { it.exerciseId }.toSet(),
                title = "Упражнение из каталога",
                requireCount = 1,
                onDismiss = { addMode = null },
                onConfirm = { picked ->
                    picked.firstOrNull()?.let(viewModel::addCatalogExercise)
                    addMode = null
                },
            )
        }
        AddPickerMode.Superset -> {
            CatalogPickerDialog(
                catalog = catalog,
                excludeIds = rows.map { it.exerciseId }.toSet(),
                title = "Суперсет из каталога",
                requireCount = 2,
                onDismiss = { addMode = null },
                onConfirm = { picked ->
                    if (picked.size >= 2) {
                        viewModel.addCatalogSuperset(picked[0], picked[1])
                    }
                    addMode = null
                },
            )
        }
        null -> Unit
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
    val kindLabel = if (row.isSuperset) "Суперсет" else "Упражнение"
    val subtitle = if (row.isSuperset) {
        val a = partA.ifBlank { "A" }
        val b = partB.ifBlank { "B" }
        "$a  ·  $b"
    } else {
        name.ifBlank { "Без названия" }
    }
    val border = if (row.isSuperset) {
        BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f))
    } else {
        BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        tonalElevation = if (row.isSuperset) 2.dp else 1.dp,
        shadowElevation = 0.dp,
        border = border,
        color = if (row.isSuperset) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.28f)
        } else {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
        },
    ) {
        Column(
            Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        "${index + 1}. $kindLabel",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = if (row.isSuperset) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                    )
                    Text(
                        subtitle,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Medium,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 2.dp),
                    )
                }
                FilledTonalIconButton(
                    onClick = onRemove,
                    shape = CircleShape,
                ) {
                    Icon(Icons.Outlined.Close, contentDescription = "Удалить")
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))

            Row(verticalAlignment = Alignment.Top) {
                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        onChange(row.copy(nameSnapshot = it))
                    },
                    label = {
                        Text(
                            if (row.isSuperset) "Название блока" else "Название",
                            maxLines = 1,
                            softWrap = false,
                        )
                    },
                    modifier = Modifier.weight(1f),
                    singleLine = true,
                )
                Spacer(Modifier.width(8.dp))
                MuscleGroupDropdown(
                    selected = selectedGroup,
                    onSelect = { group ->
                        onChange(row.copy(muscleGroup = group.name))
                    },
                    modifier = Modifier.width(118.dp),
                )
            }

            if (row.isSuperset) {
                Text(
                    "Части суперсета",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedTextField(
                    value = partA,
                    onValueChange = {
                        partA = it
                        onChange(row.copy(partA = it.ifBlank { null }, isSuperset = true))
                    },
                    label = { Text("A — первое", maxLines = 1, softWrap = false) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                )
                OutlinedTextField(
                    value = partB,
                    onValueChange = {
                        partB = it
                        onChange(row.copy(partB = it.ifBlank { null }, isSuperset = true))
                    },
                    label = { Text("B — второе", maxLines = 1, softWrap = false) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MuscleGroupDropdown(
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
