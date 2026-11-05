package ru.arifhusnain.gymdiary.ui.templates

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ru.arifhusnain.gymdiary.data.local.entity.TemplateEntity
import ru.arifhusnain.gymdiary.domain.Notation
import ru.arifhusnain.gymdiary.ui.AppOverflowMenu
import ru.arifhusnain.gymdiary.ui.list.WorkoutListViewModel

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun TemplatesScreen(
    viewModel: WorkoutListViewModel,
    onOpenTemplate: (String) -> Unit,
    onExercises: () -> Unit,
    onProgress: () -> Unit,
    onSettings: () -> Unit,
    onBack: () -> Unit,
) {
    val templates by viewModel.templates.collectAsStateWithLifecycle()
    var createOpen by remember { mutableStateOf(false) }
    var pendingDelete by remember { mutableStateOf<TemplateEntity?>(null) }
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Шаблоны") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Назад")
                    }
                },
                actions = {
                    AppOverflowMenu(
                        onExercises = onExercises,
                        onTemplates = {},
                        onProgress = onProgress,
                        onSettings = onSettings,
                    )
                },
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { createOpen = true },
                shape = CircleShape,
                modifier = Modifier.size(56.dp),
            ) {
                Icon(Icons.Outlined.Add, contentDescription = "Новый шаблон")
            }
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item {
                Text(
                    "Нажми шаблон, чтобы править состав. Удерживай, чтобы удалить.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            items(templates, key = { it.id }) { template ->
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    tonalElevation = 2.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .combinedClickable(
                            onClick = { onOpenTemplate(template.id) },
                            onLongClick = { pendingDelete = template },
                        ),
                ) {
                    Column(Modifier.padding(16.dp)) {
                        Text(
                            Notation.displayTemplateName(template.name),
                            style = MaterialTheme.typography.titleMedium,
                        )
                        template.typicalWeekdaysHint?.let {
                            Text(
                                it,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }

    pendingDelete?.let { template ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("Удалить шаблон?") },
            text = { Text(Notation.displayTemplateName(template.name)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.deleteTemplate(template.id)
                        pendingDelete = null
                    },
                ) { Text("Удалить") }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) { Text("Отмена") }
            },
        )
    }

    if (createOpen) {
        var name by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { createOpen = false },
            title = { Text("Новый шаблон") },
            text = {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Название") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.createTemplate(name) { id ->
                            createOpen = false
                            onOpenTemplate(id)
                        }
                    },
                ) { Text("Создать") }
            },
            dismissButton = {
                TextButton(onClick = { createOpen = false }) { Text("Отмена") }
            },
        )
    }
}
