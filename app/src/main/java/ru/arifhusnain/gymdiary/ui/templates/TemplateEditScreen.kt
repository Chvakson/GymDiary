package ru.arifhusnain.gymdiary.ui.templates

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ru.arifhusnain.gymdiary.data.local.entity.TemplateExerciseEntity
import ru.arifhusnain.gymdiary.domain.MuscleGroup
import ru.arifhusnain.gymdiary.domain.MuscleGroups
import ru.arifhusnain.gymdiary.domain.Notation
import ru.arifhusnain.gymdiary.ui.exercises.CatalogPickerDialog
import ru.arifhusnain.gymdiary.ui.reorder.DragReorderColumn

private sealed class PickerTarget {
    data object AddSingle : PickerTarget()
    data object AddSuperset : PickerTarget()
    data class ChangeSingle(val rowId: String) : PickerTarget()
    data class ChangePartA(val rowId: String) : PickerTarget()
    data class ChangePartB(val rowId: String) : PickerTarget()
}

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
    var picker by remember { mutableStateOf<PickerTarget?>(null) }
    var pendingRemove by remember { mutableStateOf<TemplateExerciseEntity?>(null) }
    var reorderMode by remember { mutableStateOf(false) }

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
        if (reorderMode) {
            var reorderItems by remember { mutableStateOf(rows) }
            var reorderDragging by remember { mutableStateOf(false) }
            LaunchedEffect(rows.map { it.id }) {
                if (!reorderDragging) {
                    reorderItems = rows
                }
            }
            Column(
                Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(16.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        "Зажми ≡ и перетащи блок.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f),
                    )
                    FilterChip(
                        selected = true,
                        onClick = { reorderMode = false },
                        label = { Text("Готово") },
                        leadingIcon = {
                            Icon(Icons.Rounded.DragHandle, contentDescription = null)
                        },
                    )
                }
                DragReorderColumn(
                    items = reorderItems,
                    keyOf = { it.id },
                    onDraggingChange = { reorderDragging = it },
                    onMove = { from, to ->
                        val next = reorderItems.toMutableList()
                        val item = next.removeAt(from)
                        next.add(to, item)
                        reorderItems = next
                        viewModel.moveDraftTo(from, to)
                    },
                    modifier = Modifier
                        .padding(top = 12.dp)
                        .weight(1f, fill = false)
                        .fillMaxWidth(),
                ) { row, index, isDragging, dragHandle ->
                    val kindLabel = if (row.isSuperset) "Суперсет" else "Упражнение"
                    val subtitle = if (row.isSuperset) {
                        TemplateEditViewModel.autoSupersetTitle(
                            row.partA.orEmpty(),
                            row.partB.orEmpty(),
                        )
                    } else {
                        row.nameSnapshot.ifBlank { "Без названия" }
                    }
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        tonalElevation = if (isDragging) 4.dp else 1.dp,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    ) {
                        Row(
                            Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            dragHandle()
                            Column(Modifier.weight(1f)) {
                                Text(
                                    "${index + 1}. $kindLabel",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Text(
                                    subtitle,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }
        } else {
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
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            "Добавь упражнение или суперсет из каталога. Суперсет — два движения в одном подходе (A затем B). Порядок — через «Порядок» (зажми ≡). Не забудь «Сохранить».",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f),
                        )
                        FilterChip(
                            selected = false,
                            onClick = { reorderMode = true },
                            enabled = rows.size > 1,
                            label = { Text("Порядок") },
                            leadingIcon = {
                                Icon(Icons.Rounded.DragHandle, contentDescription = null)
                            },
                        )
                    }
                }
                itemsIndexed(rows, key = { _, row -> row.id }) { index, row ->
                    TemplateExerciseEditor(
                        index = index,
                        row = row,
                        onChangeGroup = { group ->
                            viewModel.updateDraft(row.copy(muscleGroup = group.name))
                        },
                        onChangeTitle = { title -> viewModel.setSupersetTitle(row.id, title) },
                        onPickExercise = { picker = PickerTarget.ChangeSingle(row.id) },
                        onPickPartA = { picker = PickerTarget.ChangePartA(row.id) },
                        onPickPartB = { picker = PickerTarget.ChangePartB(row.id) },
                        onRemove = { pendingRemove = row },
                    )
                }
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { picker = PickerTarget.AddSingle },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text("Добавить упражнение")
                        }
                        OutlinedButton(
                            onClick = { picker = PickerTarget.AddSuperset },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text("Добавить суперсет")
                        }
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

    when (val target = picker) {
        PickerTarget.AddSingle -> {
            CatalogPickerDialog(
                catalog = catalog,
                excludeIds = rows.map { it.exerciseId }.toSet(),
                title = "Упражнение из каталога",
                requireCount = 1,
                onDismiss = { picker = null },
                onConfirm = { picked ->
                    picked.firstOrNull()?.let(viewModel::addCatalogExercise)
                    picker = null
                },
            )
        }
        PickerTarget.AddSuperset -> {
            CatalogPickerDialog(
                catalog = catalog,
                excludeIds = rows.map { it.exerciseId }.toSet(),
                title = "Суперсет из каталога",
                requireCount = 2,
                onDismiss = { picker = null },
                onConfirm = { picked ->
                    if (picked.size >= 2) {
                        viewModel.addCatalogSuperset(picked[0], picked[1])
                    }
                    picker = null
                },
            )
        }
        is PickerTarget.ChangeSingle -> {
            CatalogPickerDialog(
                catalog = catalog,
                excludeIds = rows.filter { it.id != target.rowId }.map { it.exerciseId }.toSet(),
                title = "Упражнение из каталога",
                requireCount = 1,
                onDismiss = { picker = null },
                onConfirm = { picked ->
                    picked.firstOrNull()?.let { viewModel.setSingleExercise(target.rowId, it) }
                    picker = null
                },
            )
        }
        is PickerTarget.ChangePartA -> {
            CatalogPickerDialog(
                catalog = catalog,
                title = "Часть A",
                requireCount = 1,
                onDismiss = { picker = null },
                onConfirm = { picked ->
                    picked.firstOrNull()?.let { viewModel.setSupersetPartA(target.rowId, it) }
                    picker = null
                },
            )
        }
        is PickerTarget.ChangePartB -> {
            CatalogPickerDialog(
                catalog = catalog,
                title = "Часть B",
                requireCount = 1,
                onDismiss = { picker = null },
                onConfirm = { picked ->
                    picked.firstOrNull()?.let { viewModel.setSupersetPartB(target.rowId, it) }
                    picker = null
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
    onChangeGroup: (MuscleGroup) -> Unit,
    onChangeTitle: (String) -> Unit,
    onPickExercise: () -> Unit,
    onPickPartA: () -> Unit,
    onPickPartB: () -> Unit,
    onRemove: () -> Unit,
) {
    var title by remember(row.id, row.nameSnapshot) { mutableStateOf(row.nameSnapshot) }
    val selectedGroup = MuscleGroups.resolve(row.muscleGroup, row.nameSnapshot)
    val kindLabel = if (row.isSuperset) "Суперсет" else "Упражнение"
    val subtitle = if (row.isSuperset) {
        TemplateEditViewModel.autoSupersetTitle(row.partA.orEmpty(), row.partB.orEmpty())
    } else {
        row.nameSnapshot.ifBlank { "Без названия" }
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

            if (row.isSuperset) {
                OutlinedTextField(
                    value = title,
                    onValueChange = {
                        title = it
                        onChangeTitle(it)
                    },
                    label = { Text("Название суперсета", maxLines = 1, softWrap = false) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        "Группа",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    MuscleGroupDropdown(
                        selected = selectedGroup,
                        onSelect = onChangeGroup,
                        modifier = Modifier.width(140.dp),
                    )
                }
                Text(
                    "Части из каталога",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                CatalogPickButton(
                    label = "A — первое",
                    value = row.partA.orEmpty(),
                    onClick = onPickPartA,
                )
                CatalogPickButton(
                    label = "B — второе",
                    value = row.partB.orEmpty(),
                    onClick = onPickPartB,
                )
            } else {
                CatalogPickButton(
                    label = "Упражнение из каталога",
                    value = row.nameSnapshot,
                    onClick = onPickExercise,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        "Группа",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    MuscleGroupDropdown(
                        selected = selectedGroup,
                        onSelect = onChangeGroup,
                        modifier = Modifier.width(140.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun CatalogPickButton(
    label: String,
    value: String,
    onClick: () -> Unit,
) {
    OutlinedButton(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
    ) {
        Column(
            Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.Start,
        ) {
            Text(
                label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Start,
            )
            Text(
                value.ifBlank { "Выбрать…" },
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Start,
                modifier = Modifier.padding(top = 2.dp),
            )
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
