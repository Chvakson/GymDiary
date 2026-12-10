package ru.arifhusnain.gymdiary.ui.exercises

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Clear
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ru.arifhusnain.gymdiary.data.model.EquipmentKind
import ru.arifhusnain.gymdiary.data.model.EquipmentPreset
import ru.arifhusnain.gymdiary.data.model.WeightMode
import ru.arifhusnain.gymdiary.data.model.hintRu
import ru.arifhusnain.gymdiary.data.model.labelRu
import ru.arifhusnain.gymdiary.data.repository.ProgressExercise
import ru.arifhusnain.gymdiary.domain.MuscleGroup
import ru.arifhusnain.gymdiary.domain.MuscleGroups
import ru.arifhusnain.gymdiary.domain.Notation
import ru.arifhusnain.gymdiary.domain.WeightMath
import ru.arifhusnain.gymdiary.ui.AddFab
import ru.arifhusnain.gymdiary.ui.AddFabPosition
import ru.arifhusnain.gymdiary.ui.CompactCardPaddingH
import ru.arifhusnain.gymdiary.ui.CompactCardPaddingV
import ru.arifhusnain.gymdiary.ui.CompactOutlinedTextField
import ru.arifhusnain.gymdiary.ui.EquipmentCategoryDropdown
import ru.arifhusnain.gymdiary.ui.MuscleGroupChipBar
import ru.arifhusnain.gymdiary.ui.templates.MuscleGroupDropdown

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExercisesScreen(
    viewModel: ExercisesViewModel,
    embedded: Boolean = false,
) {
    val catalog by viewModel.catalog.collectAsStateWithLifecycle()
    val equipment by viewModel.equipment.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var editor by remember { mutableStateOf<EditorState?>(null) }
    var pendingDelete by remember { mutableStateOf<ProgressExercise?>(null) }
    var filterGroup by rememberSaveable { mutableStateOf<String?>(null) }
    var searchQuery by rememberSaveable { mutableStateOf("") }

    LaunchedEffect(viewModel) {
        viewModel.messages.collect { snackbarHostState.showSnackbar(it) }
    }

    val filtered = remember(catalog, filterGroup, searchQuery) {
        val q = searchQuery.trim()
        catalog.filter { item ->
            if (Notation.isCombinedCatalogName(item.name)) return@filter false
            val groupOk = filterGroup == null ||
                MuscleGroups.resolve(item.muscleGroup, item.name).name == filterGroup
            val searchOk = q.isEmpty() || item.name.contains(q, ignoreCase = true)
            groupOk && searchOk
        }
    }

    Scaffold(
        contentWindowInsets = if (embedded) WindowInsets(0, 0, 0, 0) else WindowInsets.safeDrawing,
        topBar = {
            if (!embedded) {
                TopAppBar(title = { Text("Упражнения") })
            }
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButtonPosition = AddFabPosition,
        floatingActionButton = {
            AddFab(
                onClick = { editor = EditorState.Create },
                contentDescription = "Добавить",
            )
        },
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            CompactOutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(top = 8.dp),
                singleLine = true,
                label = { Text("Поиск") },
                placeholder = { Text("Название упражнения") },
                leadingIcon = {
                    Icon(Icons.Outlined.Search, contentDescription = null)
                },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Outlined.Clear, contentDescription = "Очистить")
                        }
                    }
                },
            )
            MuscleGroupChipBar(
                selected = filterGroup,
                onSelect = { filterGroup = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
            )
            if (catalog.isEmpty()) {
                Column(
                    Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        "Каталог пуст",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        "Добавь упражнения — их можно выбирать в шаблонах и тренировках.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 8.dp),
                    )
                }
            } else if (filtered.isEmpty()) {
                Text(
                    when {
                        searchQuery.isNotBlank() && filterGroup != null ->
                            "Ничего не найдено в этой группе"
                        searchQuery.isNotBlank() -> "Ничего не найдено"
                        else -> "Нет упражнений в этой группе"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(24.dp),
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = 16.dp,
                        bottom = if (embedded) 72.dp else 96.dp,
                    ),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(filtered, key = { it.id }) { item ->
                        val group = MuscleGroups.resolve(item.muscleGroup, item.name)
                        val defaultEq = equipment.find { it.id == item.defaultEquipmentId }
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            tonalElevation = 1.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    editor = EditorState.Edit(
                                        id = item.id,
                                        name = item.name,
                                        group = group,
                                        defaultEquipmentId = item.defaultEquipmentId,
                                        weightMode = item.weightMode,
                                        doubleForVolume = item.doubleForVolume,
                                        platformKg = item.platformKg,
                                    )
                                },
                        ) {
                            Row(
                                Modifier.padding(horizontal = CompactCardPaddingH, vertical = CompactCardPaddingV),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        item.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        buildString {
                                            val mode = WeightMath.coalesceWeightMode(
                                                item.weightMode,
                                                defaultEq,
                                            )
                                            append(group.title)
                                            append(" · ")
                                            append(mode.labelRu())
                                            if (
                                                (
                                                    mode == WeightMode.PER_SIDE ||
                                                        mode == WeightMode.TOTAL
                                                    ) &&
                                                item.doubleForVolume
                                            ) {
                                                append(" ×2")
                                            }
                                            if (mode == WeightMode.TOTAL && item.platformKg > 0.0) {
                                                append(" · платф. ")
                                                append(Notation.formatKg(item.platformKg))
                                                append("кг")
                                            }
                                            if (defaultEq != null) {
                                                append(" · ")
                                                append(defaultEq.chipLabel())
                                            }
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                IconButton(onClick = { pendingDelete = item }) {
                                    Icon(Icons.Outlined.Delete, contentDescription = "Удалить")
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    editor?.let { state ->
        ExerciseEditorDialog(
            state = state,
            equipment = equipment,
            onDismiss = { editor = null },
            onSave = { name, group, defaultEquipmentId, weightMode, doubleForVolume, platformKg ->
                when (state) {
                    is EditorState.Create ->
                        viewModel.create(
                            name, group, defaultEquipmentId, weightMode, doubleForVolume, platformKg,
                        )
                    is EditorState.Edit ->
                        viewModel.update(
                            state.id, name, group, defaultEquipmentId, weightMode,
                            doubleForVolume, platformKg,
                        )
                }
                editor = null
            },
        )
    }

    pendingDelete?.let { item ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("Удалить упражнение?") },
            text = { Text(item.name) },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.delete(item.id)
                        pendingDelete = null
                    },
                ) { Text("Удалить") }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) { Text("Отмена") }
            },
        )
    }
}

private sealed class EditorState {
    data object Create : EditorState()
    data class Edit(
        val id: String,
        val name: String,
        val group: MuscleGroup,
        val defaultEquipmentId: String?,
        val weightMode: WeightMode,
        val doubleForVolume: Boolean,
        val platformKg: Double,
    ) : EditorState()
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ExerciseEditorDialog(
    state: EditorState,
    equipment: List<EquipmentPreset>,
    onDismiss: () -> Unit,
    onSave: (String, MuscleGroup, String?, WeightMode, Boolean, Double) -> Unit,
) {
    var name by remember(state) {
        mutableStateOf(
            when (state) {
                is EditorState.Create -> ""
                is EditorState.Edit -> state.name
            },
        )
    }
    var group by remember(state) {
        mutableStateOf(
            when (state) {
                is EditorState.Create -> MuscleGroup.OTHER
                is EditorState.Edit -> state.group
            },
        )
    }
    var groupTouched by remember(state) { mutableStateOf(state is EditorState.Edit) }
    var defaultEquipmentId by remember(state) {
        mutableStateOf(
            when (state) {
                is EditorState.Create -> null
                is EditorState.Edit -> state.defaultEquipmentId
            },
        )
    }
    var weightMode by remember(state, equipment) {
        val initial = when (state) {
            is EditorState.Create -> WeightMode.STACK
            is EditorState.Edit -> state.weightMode
        }
        val eqId = when (state) {
            is EditorState.Create -> null
            is EditorState.Edit -> state.defaultEquipmentId
        }
        val preset = eqId?.let { id -> equipment.find { it.id == id } }
        // Legacy STACK + default bar → TOTAL so plates-per-side / totals work without
        // a manual mode flip (persists when the user taps Save).
        mutableStateOf(WeightMath.coalesceWeightMode(initial, preset))
    }
    var doubleForVolume by remember(state) {
        mutableStateOf(
            when (state) {
                is EditorState.Create -> true
                is EditorState.Edit -> state.doubleForVolume
            },
        )
    }
    var platformText by remember(state) {
        val kg = when (state) {
            is EditorState.Create -> 0.0
            is EditorState.Edit -> state.platformKg
        }
        mutableStateOf(if (kg <= 0.0) "" else Notation.formatKg(kg))
    }
    val defaultIsBar = defaultEquipmentId
        ?.let { id -> equipment.find { it.id == id } }
        ?.kind == EquipmentKind.BAR
    val showPlatformField = weightMode == WeightMode.TOTAL && !defaultIsBar
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(if (state is EditorState.Create) "Новое упражнение" else "Изменить")
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                CompactOutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        if (!groupTouched && it.isNotBlank()) {
                            group = MuscleGroups.classify(it)
                        }
                    },
                    label = { Text("Название") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                MuscleGroupDropdown(
                    selected = group,
                    onSelect = {
                        groupTouched = true
                        group = it
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
                WeightModePicker(
                    selected = weightMode,
                    onSelect = { weightMode = it },
                    modifier = Modifier.fillMaxWidth(),
                )
                Text(
                    weightMode.hintRu(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (weightMode == WeightMode.PER_SIDE || weightMode == WeightMode.TOTAL) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { doubleForVolume = !doubleForVolume },
                    ) {
                        Checkbox(
                            checked = doubleForVolume,
                            onCheckedChange = { doubleForVolume = it },
                        )
                        Text(
                            when (weightMode) {
                                WeightMode.TOTAL -> "Блины на сторону (×2)"
                                else -> "Тоннаж ×2 (две руки/ноги)"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }
                if (showPlatformField) {
                    CompactOutlinedTextField(
                        value = platformText,
                        onValueChange = { platformText = it.replace(',', '.') },
                        label = { Text("Вес платформы, кг") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Decimal,
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Text(
                        "Каретка/платформа тренажёра для этого упражнения (0 — только блины).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                DefaultEquipmentPicker(
                    equipment = equipment,
                    selectedId = defaultEquipmentId,
                    onSelect = { id ->
                        defaultEquipmentId = id
                        val preset = id?.let { eid -> equipment.find { it.id == eid } }
                        WeightMath.suggestWeightModeForDefaultEquipment(preset)?.let {
                            weightMode = it
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val platformKg = when {
                        showPlatformField ->
                            platformText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
                        // Keep stored platform when field is hidden (e.g. bar default).
                        state is EditorState.Edit -> state.platformKg.coerceAtLeast(0.0)
                        else -> 0.0
                    }
                    onSave(
                        name,
                        group,
                        defaultEquipmentId,
                        weightMode,
                        doubleForVolume,
                        platformKg,
                    )
                },
                enabled = name.trim().isNotEmpty(),
            ) { Text("Сохранить") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Отмена") }
        },
    )
}

@Composable
private fun WeightModePicker(
    selected: WeightMode,
    onSelect: (WeightMode) -> Unit,
    modifier: Modifier = Modifier,
) {
    var menu by remember { mutableStateOf(false) }
    Column(modifier) {
        Text(
            "Режим веса",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Box {
            FilterChip(
                selected = true,
                onClick = { menu = true },
                label = {
                    Text(
                        selected.labelRu(),
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                modifier = Modifier.padding(top = 4.dp),
            )
            DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                WeightMode.entries.forEach { mode ->
                    DropdownMenuItem(
                        text = { Text(mode.labelRu()) },
                        onClick = {
                            onSelect(mode)
                            menu = false
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun DefaultEquipmentPicker(
    equipment: List<EquipmentPreset>,
    selectedId: String?,
    onSelect: (String?) -> Unit,
    modifier: Modifier = Modifier,
) {
    var menu by remember { mutableStateOf(false) }
    val selected = equipment.find { it.id == selectedId }
    Column(modifier) {
        Text(
            "Снаряд по умолчанию",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        FilterChip(
            selected = selected != null,
            onClick = { menu = true },
            label = {
                Text(
                    selected?.chipLabel() ?: "Не задано",
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )
            },
            modifier = Modifier.padding(top = 4.dp),
        )
        EquipmentCategoryDropdown(
            expanded = menu,
            onDismissRequest = { menu = false },
            equipment = equipment,
            preferredKind = selected?.kind,
            leadingContent = {
                DropdownMenuItem(
                    text = { Text("Не задано") },
                    onClick = {
                        onSelect(null)
                        menu = false
                    },
                )
            },
            onPick = { item ->
                onSelect(item.id)
                menu = false
            },
        )
    }
}
