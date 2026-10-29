package ru.arifhusnain.gymdiary.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ru.arifhusnain.gymdiary.GymDiaryApplication
import ru.arifhusnain.gymdiary.data.model.EquipmentKind
import ru.arifhusnain.gymdiary.data.model.EquipmentPreset
import ru.arifhusnain.gymdiary.domain.Notation
import ru.arifhusnain.gymdiary.ui.AppOverflowMenu
import ru.arifhusnain.gymdiary.ui.BackupMenuHost
import ru.arifhusnain.gymdiary.ui.bringIntoViewWhenFocused
import ru.arifhusnain.gymdiary.ui.hideImeOnTapOutside
import ru.arifhusnain.gymdiary.ui.rememberBackupController
import ru.arifhusnain.gymdiary.ui.rememberHideImeActions

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    onTemplates: () -> Unit,
    onProgress: () -> Unit,
    onBack: () -> Unit,
) {
    val drafts by viewModel.drafts.collectAsStateWithLifecycle()
    val defaultId by viewModel.defaultId.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val focusManager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    val imeActions = rememberHideImeActions()
    val app = LocalContext.current.applicationContext as GymDiaryApplication
    val backupController = rememberBackupController(app.container.repository, app.container.settings)
    val bars = drafts.filter { it.kind == EquipmentKind.BAR }
    val others = drafts.filter { it.kind == EquipmentKind.OTHER }

    LaunchedEffect(viewModel) {
        viewModel.saved.collect {
            snackbarHostState.showSnackbar("Сохранено")
        }
    }

    BackupMenuHost(
        controller = backupController,
        snackbarHostState = snackbarHostState,
        onImported = viewModel::reloadFromStore,
    ) { onExportWorkouts, onImportWorkouts, onExportTemplates, onImportTemplates ->
    Scaffold(
        contentWindowInsets = WindowInsets.systemBars,
        topBar = {
            TopAppBar(
                title = { Text("Настройки", maxLines = 1, softWrap = false) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Назад")
                    }
                },
                actions = {
                    TextButton(onClick = viewModel::save) {
                        Text("Сохранить")
                    }
                    AppOverflowMenu(
                        onTemplates = onTemplates,
                        onProgress = onProgress,
                        onSettings = {},
                        onExportWorkouts = onExportWorkouts,
                        onImportWorkouts = onImportWorkouts,
                        onExportTemplates = onExportTemplates,
                        onImportTemplates = onImportTemplates,
                    )
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .imePadding()
                .hideImeOnTapOutside(focusManager, keyboard)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("Гриф", style = MaterialTheme.typography.titleMedium)
            Text(
                "В подходе поле «вес» — блины, итого = гриф + вес. Нажми «Сохранить» вверху.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            bars.forEach { item ->
                BarRow(
                    item = item,
                    selected = item.id == defaultId,
                    onSelect = { viewModel.setDefault(item.id) },
                    onChange = viewModel::updateDraft,
                    onDelete = { viewModel.remove(item.id) },
                    canDelete = bars.size > 1,
                    imeActions = imeActions,
                )
            }
            OutlinedButton(
                onClick = viewModel::addBar,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(Icons.Outlined.Add, contentDescription = null)
                Text("Добавить гриф", maxLines = 1, softWrap = false)
            }

            Text(
                "Остальное",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(top = 8.dp),
            )
            Text(
                "Только имя. Вес вводишь в подходе. ×2 — пара (гантели и т.п.).",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            others.forEach { item ->
                OtherRow(
                    item = item,
                    onChange = viewModel::updateDraft,
                    onDelete = { viewModel.remove(item.id) },
                    imeActions = imeActions,
                )
            }
            OutlinedButton(
                onClick = viewModel::addOther,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(Icons.Outlined.Add, contentDescription = null)
                Text("Добавить снаряд", maxLines = 1, softWrap = false)
            }
        }
    }
    } // BackupMenuHost
}

@Composable
private fun BarRow(
    item: EquipmentPreset,
    selected: Boolean,
    onSelect: () -> Unit,
    onChange: (EquipmentPreset) -> Unit,
    onDelete: () -> Unit,
    canDelete: Boolean,
    imeActions: KeyboardActions,
) {
    var name by remember(item.id, item.name) { mutableStateOf(item.name) }
    var kg by remember(item.id, item.kg) { mutableStateOf(Notation.formatKg(item.kg)) }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        FilterChip(
            selected = selected,
            onClick = onSelect,
            label = { Text("по умолч.", maxLines = 1, softWrap = false) },
        )
        OutlinedTextField(
            value = name,
            onValueChange = {
                name = it
                onChange(item.copy(name = it))
            },
            label = { Text("имя", maxLines = 1, softWrap = false) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = imeActions,
            modifier = Modifier
                .weight(1f)
                .bringIntoViewWhenFocused(),
        )
        OutlinedTextField(
            value = kg,
            onValueChange = { raw ->
                val text = raw.replace(',', '.')
                kg = text
                text.toDoubleOrNull()?.let { onChange(item.copy(kg = it)) }
            },
            label = { Text("кг", maxLines = 1, softWrap = false) },
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Decimal,
                imeAction = ImeAction.Done,
            ),
            keyboardActions = imeActions,
            singleLine = true,
            modifier = Modifier
                .weight(0.7f)
                .bringIntoViewWhenFocused(),
        )
        FilledTonalIconButton(
            onClick = onDelete,
            enabled = canDelete,
            shape = CircleShape,
        ) {
            Icon(Icons.Outlined.Delete, contentDescription = "Удалить гриф")
        }
    }
}

@Composable
private fun OtherRow(
    item: EquipmentPreset,
    onChange: (EquipmentPreset) -> Unit,
    onDelete: () -> Unit,
    imeActions: KeyboardActions,
) {
    var name by remember(item.id, item.name) { mutableStateOf(item.name) }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        OutlinedTextField(
            value = name,
            onValueChange = {
                name = it
                onChange(item.copy(name = it, kg = 0.0))
            },
            label = { Text("имя", maxLines = 1, softWrap = false) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = imeActions,
            modifier = Modifier
                .weight(1f)
                .bringIntoViewWhenFocused(),
        )
        FilterChip(
            selected = item.pair,
            onClick = { onChange(item.copy(pair = !item.pair)) },
            label = { Text("×2", maxLines = 1, softWrap = false) },
        )
        FilledTonalIconButton(
            onClick = onDelete,
            shape = CircleShape,
        ) {
            Icon(Icons.Outlined.Delete, contentDescription = "Удалить снаряд")
        }
    }
}
