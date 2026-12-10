package ru.arifhusnain.gymdiary.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.clickable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import ru.arifhusnain.gymdiary.ui.CompactCardPaddingH
import ru.arifhusnain.gymdiary.ui.CompactCardPaddingV
import ru.arifhusnain.gymdiary.ui.CompactOutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch
import ru.arifhusnain.gymdiary.GymDiaryApplication
import ru.arifhusnain.gymdiary.data.exporting.WorkoutExcelShare
import ru.arifhusnain.gymdiary.data.model.EquipmentKind
import ru.arifhusnain.gymdiary.data.model.EquipmentPreset
import ru.arifhusnain.gymdiary.data.model.ThemeMode
import ru.arifhusnain.gymdiary.domain.Notation
import ru.arifhusnain.gymdiary.ui.BackupMenuHost
import ru.arifhusnain.gymdiary.ui.ExportPeriodDialog
import ru.arifhusnain.gymdiary.ui.bringIntoViewWhenFocused
import ru.arifhusnain.gymdiary.ui.hideImeOnTapOutside
import ru.arifhusnain.gymdiary.ui.rememberBackupController
import ru.arifhusnain.gymdiary.ui.rememberHideImeActions

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    onBack: () -> Unit,
) {
    val drafts by viewModel.drafts.collectAsStateWithLifecycle()
    val defaultId by viewModel.defaultId.collectAsStateWithLifecycle()
    val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
    val restAlertEnabled by viewModel.restAlertEnabled.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val focusManager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    val imeActions = rememberHideImeActions()
    val context = LocalContext.current
    val app = context.applicationContext as GymDiaryApplication
    val backupController = rememberBackupController(app.container.repository, app.container.settings)
    val scope = rememberCoroutineScope()
    val bars = drafts.filter { it.kind == EquipmentKind.BAR }
    val others = drafts.filter { it.kind == EquipmentKind.OTHER }
    var showExcel by remember { mutableStateOf(false) }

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
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                SettingsSection(title = "Тема", initiallyExpanded = true) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ThemeChip("Система", themeMode == ThemeMode.SYSTEM) {
                            viewModel.setThemeMode(ThemeMode.SYSTEM)
                        }
                        ThemeChip("Светлая", themeMode == ThemeMode.LIGHT) {
                            viewModel.setThemeMode(ThemeMode.LIGHT)
                        }
                        ThemeChip("Тёмная", themeMode == ThemeMode.DARK) {
                            viewModel.setThemeMode(ThemeMode.DARK)
                        }
                    }
                }

                SettingsSection(title = "Отдых", initiallyExpanded = true) {
                    Row(
                        Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                "Звук и вибрация",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                "Сигнал по окончании таймера отдыха между подходами",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Switch(
                            checked = restAlertEnabled,
                            onCheckedChange = viewModel::setRestAlertEnabled,
                        )
                    }
                }

                SettingsSection(title = "Данные", initiallyExpanded = true) {
                    DataCluster(label = "Выгрузка") {
                        OutlinedButton(onClick = { showExcel = true }) {
                            Text("Excel", maxLines = 1, softWrap = false)
                        }
                        OutlinedButton(onClick = onExportWorkouts) {
                            Text("Бэкап тренировок", maxLines = 1, softWrap = false)
                        }
                        OutlinedButton(onClick = onExportTemplates) {
                            Text("Бэкап шаблонов", maxLines = 1, softWrap = false)
                        }
                    }
                    DataCluster(label = "Импорт") {
                        OutlinedButton(onClick = onImportWorkouts) {
                            Text("Тренировки", maxLines = 1, softWrap = false)
                        }
                        OutlinedButton(onClick = onImportTemplates) {
                            Text("Шаблоны", maxLines = 1, softWrap = false)
                        }
                    }
                }

                SettingsSection(title = "Снаряжение", initiallyExpanded = true) {
                    EquipmentCluster(label = "Гриф") {
                        Text(
                            "Суммарный + гриф: «блины/стор.», итого = гриф + 2×блины.",
                            style = MaterialTheme.typography.bodySmall,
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
                            Text("Гриф", maxLines = 1, softWrap = false)
                        }
                    }
                    EquipmentCluster(label = "Остальное") {
                        Text(
                            "Имя; кг — платформа/каретка (по умолчанию 0, не гриф). ×2 — пара. Суммарный: блины/стор. + платформа.",
                            style = MaterialTheme.typography.bodySmall,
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
                            Text("Снаряд", maxLines = 1, softWrap = false)
                        }
                    }
                }
            }
        }

        if (showExcel) {
            ExportPeriodDialog(
                onDismiss = { showExcel = false },
                onExport = { fromDay, toDay ->
                    showExcel = false
                    scope.launch {
                        runCatching {
                            app.container.repository.buildWorkoutSpreadsheet(fromDay, toDay)
                        }.onSuccess { spreadsheet ->
                            if (spreadsheet == null) {
                                snackbarHostState.showSnackbar("Нет тренировок за этот период")
                            } else {
                                WorkoutExcelShare.writeAndShare(context, spreadsheet)
                            }
                        }.onFailure {
                            snackbarHostState.showSnackbar(
                                "Не удалось выгрузить: ${it.message ?: "ошибка"}",
                            )
                        }
                    }
                },
            )
        }
    }
}

@Composable
private fun SettingsSection(
    title: String,
    initiallyExpanded: Boolean = true,
    content: @Composable () -> Unit,
) {
    var expanded by rememberSaveable(title) { mutableStateOf(initiallyExpanded) }
    Surface(
        shape = RoundedCornerShape(16.dp),
        tonalElevation = 1.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            Modifier.padding(horizontal = CompactCardPaddingH, vertical = CompactCardPaddingV),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f),
                )
                Icon(
                    if (expanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                    contentDescription = if (expanded) "Свернуть" else "Развернуть",
                )
            }
            if (expanded) content()
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DataCluster(
    label: String,
    content: @Composable () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            Modifier.padding(horizontal = CompactCardPaddingH, vertical = CompactCardPaddingV),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                label,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = FontWeight.SemiBold,
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                content()
            }
        }
    }
}

@Composable
private fun EquipmentCluster(
    label: String,
    content: @Composable () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            Modifier.padding(horizontal = CompactCardPaddingH, vertical = CompactCardPaddingV),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                label,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = FontWeight.SemiBold,
            )
            content()
        }
    }
}

@Composable
private fun ThemeChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(label, maxLines = 1, softWrap = false) },
    )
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
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        FilterChip(
            selected = selected,
            onClick = onSelect,
            label = { Text("★", maxLines = 1, softWrap = false) },
        )
        CompactOutlinedTextField(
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
        CompactOutlinedTextField(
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
                .weight(0.55f)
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
    var kg by remember(item.id, item.kg) {
        mutableStateOf(if (item.kg == 0.0) "" else Notation.formatKg(item.kg))
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        CompactOutlinedTextField(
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
        CompactOutlinedTextField(
            value = kg,
            onValueChange = { raw ->
                val text = raw.replace(',', '.')
                kg = text
                val parsed = text.toDoubleOrNull() ?: 0.0
                onChange(item.copy(kg = parsed.coerceAtLeast(0.0)))
            },
            label = { Text("платф.", maxLines = 1, softWrap = false) },
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Decimal,
                imeAction = ImeAction.Done,
            ),
            keyboardActions = imeActions,
            singleLine = true,
            modifier = Modifier
                .weight(0.55f)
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
