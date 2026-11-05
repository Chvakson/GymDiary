package ru.arifhusnain.gymdiary.ui.exercises

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ru.arifhusnain.gymdiary.data.model.EquipmentKind
import ru.arifhusnain.gymdiary.data.model.EquipmentPreset
import ru.arifhusnain.gymdiary.data.repository.ProgressExercise
import ru.arifhusnain.gymdiary.domain.MuscleGroup
import ru.arifhusnain.gymdiary.domain.MuscleGroups
import ru.arifhusnain.gymdiary.ui.AppOverflowMenu
import ru.arifhusnain.gymdiary.ui.templates.MuscleGroupDropdown

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExercisesScreen(
    viewModel: ExercisesViewModel,
    onTemplates: () -> Unit,
    onProgress: () -> Unit,
    onSettings: () -> Unit,
    onBack: () -> Unit,
) {
    val catalog by viewModel.catalog.collectAsStateWithLifecycle()
    val equipment by viewModel.equipment.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var editor by remember { mutableStateOf<EditorState?>(null) }
    var pendingDelete by remember { mutableStateOf<ProgressExercise?>(null) }
    var filterGroup by rememberSaveable { mutableStateOf<String?>(null) }

    LaunchedEffect(viewModel) {
        viewModel.messages.collect { snackbarHostState.showSnackbar(it) }
    }

    val filtered = remember(catalog, filterGroup) {
        if (filterGroup == null) {
            catalog
        } else {
            catalog.filter {
                MuscleGroups.resolve(it.muscleGroup, it.name).name == filterGroup
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Упражнения") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Назад")
                    }
                },
                actions = {
                    AppOverflowMenu(
                        onExercises = {},
                        onTemplates = onTemplates,
                        onProgress = onProgress,
                        onSettings = onSettings,
                    )
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            FloatingActionButton(onClick = { editor = EditorState.Create }) {
                Icon(Icons.Outlined.Add, contentDescription = "Добавить")
            }
        },
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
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
                    "Нет упражнений в этой группе",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(24.dp),
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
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
                                    )
                                },
                        ) {
                            Row(
                                Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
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
                                            append(group.title)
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
            onSave = { name, group, defaultEquipmentId ->
                when (state) {
                    is EditorState.Create ->
                        viewModel.create(name, group, defaultEquipmentId)
                    is EditorState.Edit ->
                        viewModel.update(state.id, name, group, defaultEquipmentId)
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

@Composable
private fun MuscleGroupChipBar(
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

private sealed class EditorState {
    data object Create : EditorState()
    data class Edit(
        val id: String,
        val name: String,
        val group: MuscleGroup,
        val defaultEquipmentId: String?,
    ) : EditorState()
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ExerciseEditorDialog(
    state: EditorState,
    equipment: List<EquipmentPreset>,
    onDismiss: () -> Unit,
    onSave: (String, MuscleGroup, String?) -> Unit,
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
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(if (state is EditorState.Create) "Новое упражнение" else "Изменить")
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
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
                DefaultEquipmentPicker(
                    equipment = equipment,
                    selectedId = defaultEquipmentId,
                    onSelect = { defaultEquipmentId = it },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onSave(name, group, defaultEquipmentId) },
                enabled = name.trim().isNotEmpty(),
            ) { Text("Сохранить") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Отмена") }
        },
    )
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
    val bars = remember(equipment) { equipment.filter { it.kind == EquipmentKind.BAR } }
    val others = remember(equipment) { equipment.filter { it.kind == EquipmentKind.OTHER } }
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
        DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
            DropdownMenuItem(
                text = { Text("Не задано") },
                onClick = {
                    onSelect(null)
                    menu = false
                },
            )
            if (bars.isNotEmpty()) {
                DropdownMenuItem(
                    text = {
                        Text(
                            "Гриф",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    },
                    onClick = {},
                    enabled = false,
                )
                bars.forEach { item ->
                    DropdownMenuItem(
                        text = { Text(item.chipLabel(), maxLines = 1, softWrap = false) },
                        onClick = {
                            onSelect(item.id)
                            menu = false
                        },
                    )
                }
            }
            if (others.isNotEmpty()) {
                DropdownMenuItem(
                    text = {
                        Text(
                            "Остальное",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    },
                    onClick = {},
                    enabled = false,
                )
                others.forEach { item ->
                    DropdownMenuItem(
                        text = { Text(item.chipLabel(), maxLines = 1, softWrap = false) },
                        onClick = {
                            onSelect(item.id)
                            menu = false
                        },
                    )
                }
            }
        }
    }
}
