package ru.arifhusnain.gymdiary.ui.list

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FabPosition
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.zIndex
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch
import ru.arifhusnain.gymdiary.GymDiaryApplication
import ru.arifhusnain.gymdiary.data.exporting.WorkoutExcelShare
import ru.arifhusnain.gymdiary.data.local.entity.TemplateEntity
import ru.arifhusnain.gymdiary.data.model.WorkoutStatus
import ru.arifhusnain.gymdiary.data.repository.WorkoutListItem
import ru.arifhusnain.gymdiary.domain.Dates
import ru.arifhusnain.gymdiary.domain.Notation
import ru.arifhusnain.gymdiary.ui.AppOverflowMenu
import ru.arifhusnain.gymdiary.ui.BackupMenuHost
import ru.arifhusnain.gymdiary.ui.rememberBackupController
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorkoutListScreen(
    viewModel: WorkoutListViewModel,
    onOpenWorkout: (String) -> Unit,
    onOpenTemplates: () -> Unit,
    onOpenProgress: () -> Unit,
    onOpenSettings: () -> Unit,
    onEditTemplate: (String) -> Unit,
) {
    val ui by viewModel.ui.collectAsStateWithLifecycle()
    val workouts = ui.items
    val templates by viewModel.templates.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val app = context.applicationContext as GymDiaryApplication
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val backupController = rememberBackupController(app.container.repository, app.container.settings)
    var showPicker by remember { mutableStateOf(false) }
    var showExport by remember { mutableStateOf(false) }
    var pendingDelete by remember { mutableStateOf<WorkoutListItem?>(null) }

    BackupMenuHost(
        controller = backupController,
        snackbarHostState = snackbarHostState,
    ) { onExportWorkouts, onImportWorkouts, onExportTemplates, onImportTemplates ->
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Список тренировок") },
                actions = {
                    AppOverflowMenu(
                        onTemplates = onOpenTemplates,
                        onProgress = onOpenProgress,
                        onSettings = onOpenSettings,
                        onExportExcel = { showExport = true },
                        onExportWorkouts = onExportWorkouts,
                        onImportWorkouts = onImportWorkouts,
                        onExportTemplates = onExportTemplates,
                        onImportTemplates = onImportTemplates,
                    )
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButtonPosition = FabPosition.Center,
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showPicker = true },
                shape = CircleShape,
                modifier = Modifier.size(56.dp),
            ) {
                Icon(Icons.Outlined.Add, contentDescription = "Новая тренировка")
            }
        },
    ) { padding ->
        if (workouts.isEmpty()) {
            Box(
                Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(24.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    "Выбери шаблон и начни первую",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            var filterBarH by remember { mutableFloatStateOf(0f) }
            val filterBarDp = with(LocalDensity.current) { filterBarH.toDp() }
            Box(
                Modifier
                    .fillMaxSize()
                    .padding(padding),
            ) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = 8.dp + filterBarDp,
                        bottom = 96.dp,
                    ),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(workouts, key = { it.id }) { item ->
                        WorkoutCard(
                            item = item,
                            onClick = { onOpenWorkout(item.id) },
                            onLongClick = { pendingDelete = item },
                        )
                    }
                }
                Surface(
                    color = MaterialTheme.colorScheme.background,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .zIndex(1f)
                        .onGloballyPositioned { filterBarH = it.size.height.toFloat() },
                ) {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 8.dp),
                    ) {
                        SortHeader(
                            title = "Дата",
                            active = ui.sortField == WorkoutSortField.DATE,
                            ascending = ui.ascending,
                            modifier = Modifier.weight(0.32f),
                            onClick = { viewModel.toggleSort(WorkoutSortField.DATE) },
                        )
                        SortHeader(
                            title = "День",
                            active = ui.sortField == WorkoutSortField.WEEKDAY,
                            ascending = ui.ascending,
                            modifier = Modifier.weight(0.16f),
                            onClick = { viewModel.toggleSort(WorkoutSortField.WEEKDAY) },
                        )
                        SortHeader(
                            title = "Название",
                            active = ui.sortField == WorkoutSortField.NAME,
                            ascending = ui.ascending,
                            modifier = Modifier.weight(0.52f),
                            onClick = { viewModel.toggleSort(WorkoutSortField.NAME) },
                        )
                    }
                }
            }
        }
    }

    if (showPicker) {
        TemplatePickerSheet(
            templates = templates,
            onDismiss = { showPicker = false },
            onPick = { templateId, epochDay ->
                showPicker = false
                viewModel.startWorkout(templateId, epochDay, onOpenWorkout)
            },
            onEdit = { id ->
                showPicker = false
                onEditTemplate(id)
            },
        )
    }

    if (showExport) {
        ExportPeriodDialog(
            onDismiss = { showExport = false },
            onExport = { fromDay, toDay ->
                showExport = false
                viewModel.exportExcel(fromDay, toDay) { spreadsheet ->
                    if (spreadsheet == null) {
                        scope.launch {
                            snackbarHostState.showSnackbar("Нет тренировок за этот период")
                        }
                    } else {
                        WorkoutExcelShare.writeAndShare(context, spreadsheet)
                    }
                }
            },
        )
    }

    pendingDelete?.let { item ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("Удалить тренировку?") },
            text = { Text("${item.dateLabel} ${item.displayName}") },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.deleteWorkout(item.id)
                        pendingDelete = null
                    },
                ) { Text("Удалить") }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) { Text("Отмена") }
            },
        )
    }
    } // BackupMenuHost
}

@Composable
private fun SortHeader(
    title: String,
    active: Boolean,
    ascending: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val arrow = when {
        !active -> ""
        ascending -> " ↑"
        else -> " ↓"
    }
    Text(
        "$title$arrow",
        modifier = modifier.clickable(onClick = onClick),
        style = MaterialTheme.typography.labelLarge,
        color = if (active) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
        fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Clip,
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun WorkoutCard(
    item: WorkoutListItem,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        tonalElevation = 2.dp,
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(onClick = onClick, onLongClick = onLongClick),
    ) {
        Row(
            Modifier.padding(horizontal = 16.dp, vertical = 18.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                item.dateLabel,
                modifier = Modifier.weight(0.32f),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                softWrap = false,
            )
            Text(
                item.weekdayLabel,
                modifier = Modifier.weight(0.16f),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Clip,
            )
            Column(Modifier.weight(0.52f)) {
                Text(
                    item.displayName,
                    style = MaterialTheme.typography.titleMedium,
                )
                if (item.status == WorkoutStatus.DRAFT) {
                    Text(
                        "не завершена",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TemplatePickerSheet(
    templates: List<TemplateEntity>,
    onDismiss: () -> Unit,
    onPick: (templateId: String, epochDay: Long) -> Unit,
    onEdit: (String) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var epochDay by remember { mutableStateOf(Dates.todayEpochDay()) }
    var showDate by remember { mutableStateOf(false) }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(Modifier.padding(horizontal = 20.dp, vertical = 8.dp)) {
            Text("Новая тренировка", style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(8.dp))
            TextButton(onClick = { showDate = true }) {
                Text("Дата: ${Dates.format(epochDay)}")
            }
            Spacer(Modifier.height(8.dp))
            templates.forEach { template ->
                Surface(
                    onClick = { onPick(template.id, epochDay) },
                    shape = RoundedCornerShape(14.dp),
                    tonalElevation = 1.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp),
                ) {
                    Row(
                        Modifier.padding(horizontal = 12.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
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
                        IconButton(onClick = { onEdit(template.id) }) {
                            Icon(Icons.Outlined.Edit, contentDescription = "Состав шаблона")
                        }
                    }
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }

    if (showDate) {
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = Instant.ofEpochMilli(epochDay * 86_400_000)
                .atZone(ZoneId.of("UTC"))
                .toInstant()
                .toEpochMilli(),
        )
        DatePickerDialog(
            onDismissRequest = { showDate = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { millis ->
                            epochDay = Instant.ofEpochMilli(millis)
                                .atZone(ZoneId.of("UTC"))
                                .toLocalDate()
                                .toEpochDay()
                        }
                        showDate = false
                    },
                ) { Text("ОК") }
            },
            dismissButton = {
                TextButton(onClick = { showDate = false }) { Text("Отмена") }
            },
        ) {
            DatePicker(state = pickerState)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ExportPeriodDialog(
    onDismiss: () -> Unit,
    onExport: (fromDay: Long, toDay: Long) -> Unit,
) {
    val today = Dates.todayEpochDay()
    var fromDay by remember {
        mutableStateOf(LocalDate.ofEpochDay(today).withDayOfMonth(1).toEpochDay())
    }
    var toDay by remember { mutableStateOf(today) }
    var picking by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Выгрузить в Excel") },
        text = {
            Column {
                Text(
                    "Выбери период тренировок",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(8.dp))
                TextButton(onClick = { picking = "from" }) {
                    Text("С ${Dates.format(fromDay)}")
                }
                TextButton(onClick = { picking = "to" }) {
                    Text("По ${Dates.format(toDay)}")
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onExport(fromDay, toDay) }) { Text("Выгрузить") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Отмена") }
        },
    )

    picking?.let { which ->
        val initial = if (which == "from") fromDay else toDay
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = epochDayToUtcMillis(initial),
        )
        DatePickerDialog(
            onDismissRequest = { picking = null },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { millis ->
                            val day = utcMillisToEpochDay(millis)
                            if (which == "from") fromDay = day else toDay = day
                        }
                        picking = null
                    },
                ) { Text("ОК") }
            },
            dismissButton = {
                TextButton(onClick = { picking = null }) { Text("Отмена") }
            },
        ) {
            DatePicker(state = pickerState)
        }
    }
}

private fun epochDayToUtcMillis(epochDay: Long): Long =
    Instant.ofEpochMilli(epochDay * 86_400_000)
        .atZone(ZoneId.of("UTC"))
        .toInstant()
        .toEpochMilli()

private fun utcMillisToEpochDay(millis: Long): Long =
    Instant.ofEpochMilli(millis)
        .atZone(ZoneId.of("UTC"))
        .toLocalDate()
        .toEpochDay()

