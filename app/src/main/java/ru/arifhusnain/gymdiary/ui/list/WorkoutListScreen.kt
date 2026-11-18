package ru.arifhusnain.gymdiary.ui.list

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import ru.arifhusnain.gymdiary.ui.CompactCardPaddingH
import ru.arifhusnain.gymdiary.ui.CompactCardPaddingV
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.KeyboardArrowUp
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
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch
import ru.arifhusnain.gymdiary.data.local.entity.TemplateEntity
import ru.arifhusnain.gymdiary.data.model.WorkoutStatus
import ru.arifhusnain.gymdiary.data.repository.WorkoutListItem
import ru.arifhusnain.gymdiary.domain.Dates
import ru.arifhusnain.gymdiary.domain.Notation
import java.time.Instant
import java.time.ZoneId

private data class MonthSection(
    val key: String,
    val title: String,
    val count: Int,
    val items: List<WorkoutListItem>,
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun WorkoutListScreen(
    viewModel: WorkoutListViewModel,
    onOpenWorkout: (String) -> Unit,
    onEditTemplate: (String) -> Unit,
    embedded: Boolean = false,
) {
    val ui by viewModel.ui.collectAsStateWithLifecycle()
    val workouts = ui.items
    val templates by viewModel.templates.collectAsStateWithLifecycle()
    var showPicker by remember { mutableStateOf(false) }
    var pendingDelete by remember { mutableStateOf<WorkoutListItem?>(null) }
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val showScrollTop by remember {
        derivedStateOf {
            listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 80
        }
    }
    val sections = remember(workouts, ui.sortField, ui.ascending) {
        groupWorkoutsByMonth(workouts, ui.sortField, ui.ascending)
    }

    Scaffold(
        contentWindowInsets = if (embedded) WindowInsets(0, 0, 0, 0) else WindowInsets.safeDrawing,
        topBar = {
            if (!embedded) {
                TopAppBar(title = { Text("Тренировки") })
            }
        },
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
            Column(
                Modifier
                    .fillMaxSize()
                    .padding(padding),
            ) {
                SortBar(
                    sortField = ui.sortField,
                    ascending = ui.ascending,
                    onToggle = viewModel::toggleSort,
                )
                Box(Modifier.weight(1f).fillMaxWidth()) {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(
                            start = 16.dp,
                            end = 16.dp,
                            top = 4.dp,
                            bottom = if (embedded) 72.dp else 96.dp,
                        ),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        sections.forEach { section ->
                            stickyHeader(key = "month-${section.key}") {
                                MonthStickyHeader(
                                    title = section.title,
                                    count = section.count,
                                )
                            }
                            items(section.items, key = { it.id }) { item ->
                                WorkoutCard(
                                    item = item,
                                    onClick = { onOpenWorkout(item.id) },
                                    onLongClick = { pendingDelete = item },
                                )
                            }
                        }
                    }
                    ScrollToTopButton(
                        visible = showScrollTop,
                        onClick = {
                            scope.launch { listState.animateScrollToItem(0) }
                        },
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(end = 16.dp, bottom = 16.dp),
                    )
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
}

private fun groupWorkoutsByMonth(
    workouts: List<WorkoutListItem>,
    sortField: WorkoutSortField,
    ascending: Boolean,
): List<MonthSection> {
    if (workouts.isEmpty()) return emptyList()
    val byMonth = workouts.groupBy { Dates.yearMonthKey(it.epochDay) }
    val keys = when {
        sortField == WorkoutSortField.DATE && ascending -> byMonth.keys.sorted()
        else -> byMonth.keys.sortedDescending()
    }
    return keys.map { key ->
        val items = byMonth.getValue(key)
        MonthSection(
            key = key,
            title = Dates.monthYearTitle(items.first().epochDay),
            count = items.size,
            items = items,
        )
    }
}

private fun workoutCountLabel(count: Int): String {
    val mod100 = count % 100
    val mod10 = count % 10
    val word = when {
        mod100 in 11..14 -> "тренировок"
        mod10 == 1 -> "тренировка"
        mod10 in 2..4 -> "тренировки"
        else -> "тренировок"
    }
    return "$count $word"
}

@Composable
private fun SortBar(
    sortField: WorkoutSortField,
    ascending: Boolean,
    onToggle: (WorkoutSortField) -> Unit,
) {
    Surface(color = MaterialTheme.colorScheme.background) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp),
        ) {
            SortHeader(
                title = "Дата",
                active = sortField == WorkoutSortField.DATE,
                ascending = ascending,
                modifier = Modifier.weight(0.32f),
                onClick = { onToggle(WorkoutSortField.DATE) },
            )
            SortHeader(
                title = "День",
                active = sortField == WorkoutSortField.WEEKDAY,
                ascending = ascending,
                modifier = Modifier.weight(0.16f),
                onClick = { onToggle(WorkoutSortField.WEEKDAY) },
            )
            SortHeader(
                title = "Название",
                active = sortField == WorkoutSortField.NAME,
                ascending = ascending,
                modifier = Modifier.weight(0.52f),
                onClick = { onToggle(WorkoutSortField.NAME) },
            )
        }
    }
}

@Composable
private fun MonthStickyHeader(
    title: String,
    count: Int,
) {
    Surface(
        color = MaterialTheme.colorScheme.background,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(
            "$title · ${workoutCountLabel(count)}",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 10.dp, bottom = 6.dp),
        )
    }
}

@Composable
private fun ScrollToTopButton(
    visible: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn() + scaleIn(),
        exit = fadeOut() + scaleOut(),
        modifier = modifier,
    ) {
        SmallFloatingActionButton(
            onClick = onClick,
            containerColor = MaterialTheme.colorScheme.secondaryContainer,
            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
        ) {
            Icon(Icons.Outlined.KeyboardArrowUp, contentDescription = "Наверх")
        }
    }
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
            Modifier.padding(horizontal = CompactCardPaddingH, vertical = 12.dp),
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
                val meta = buildList {
                    if (item.status == WorkoutStatus.DRAFT) add("не завершена")
                    item.durationLabel?.let { add(it) }
                }
                if (meta.isNotEmpty()) {
                    Text(
                        meta.joinToString(" · "),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (item.status == WorkoutStatus.DRAFT) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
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
                        Modifier.padding(horizontal = CompactCardPaddingH, vertical = CompactCardPaddingV),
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
