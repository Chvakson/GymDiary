package ru.arifhusnain.gymdiary.ui.exercises

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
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
    val snackbarHostState = remember { SnackbarHostState() }
    var editor by remember { mutableStateOf<EditorState?>(null) }
    var pendingDelete by remember { mutableStateOf<ProgressExercise?>(null) }

    LaunchedEffect(viewModel) {
        viewModel.messages.collect { snackbarHostState.showSnackbar(it) }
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
        if (catalog.isEmpty()) {
            Column(
                Modifier
                    .fillMaxSize()
                    .padding(padding)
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
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(catalog, key = { it.id }) { item ->
                    val group = MuscleGroups.resolve(item.muscleGroup, item.name)
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        tonalElevation = 1.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                editor = EditorState.Edit(item.id, item.name, group)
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
                                    group.title,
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

    editor?.let { state ->
        ExerciseEditorDialog(
            state = state,
            onDismiss = { editor = null },
            onSave = { name, group ->
                when (state) {
                    is EditorState.Create -> viewModel.create(name, group)
                    is EditorState.Edit -> viewModel.update(state.id, name, group)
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
    data class Edit(val id: String, val name: String, val group: MuscleGroup) : EditorState()
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ExerciseEditorDialog(
    state: EditorState,
    onDismiss: () -> Unit,
    onSave: (String, MuscleGroup) -> Unit,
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
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onSave(name, group) },
                enabled = name.trim().isNotEmpty(),
            ) { Text("Сохранить") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Отмена") }
        },
    )
}
