package ru.arifhusnain.gymdiary.ui.progress

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ru.arifhusnain.gymdiary.data.repository.ProgressExercise
import ru.arifhusnain.gymdiary.data.repository.ProgressPoint
import ru.arifhusnain.gymdiary.domain.MuscleGroup
import ru.arifhusnain.gymdiary.domain.MuscleGroups
import ru.arifhusnain.gymdiary.domain.Notation
import ru.arifhusnain.gymdiary.ui.AppOverflowMenu

private enum class ProgressMetric { WEIGHT, REPS }

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ProgressScreen(
    viewModel: ProgressViewModel,
    onTemplates: () -> Unit,
    onSettings: () -> Unit,
    onBack: () -> Unit,
) {
    val snapshot by viewModel.snapshot.collectAsStateWithLifecycle()
    val selectedId by viewModel.selectedExerciseId.collectAsStateWithLifecycle()
    val series by viewModel.series.collectAsStateWithLifecycle()
    val selectedName = snapshot.exercises.find { it.id == selectedId }?.name.orEmpty()
    var selectedPoint by remember { mutableStateOf<ProgressPoint?>(null) }
    var metric by rememberSaveable { mutableStateOf(ProgressMetric.WEIGHT) }
    val selectedIndex = selectedPoint?.let { point ->
        series.indexOfFirst {
            it.epochDay == point.epochDay && it.setLines == point.setLines
        }.takeIf { it >= 0 }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Прогресс") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Назад")
                    }
                },
                actions = {
                    AppOverflowMenu(
                        onTemplates = onTemplates,
                        onProgress = {},
                        onSettings = onSettings,
                    )
                },
            )
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatCard(
                        title = "Тренировок",
                        value = snapshot.workoutCount.toString(),
                        modifier = Modifier.weight(1f),
                    )
                    StatCard(
                        title = "Завершено",
                        value = snapshot.doneCount.toString(),
                        modifier = Modifier.weight(1f),
                    )
                }
            }
            item {
                Surface(shape = RoundedCornerShape(16.dp), tonalElevation = 1.dp) {
                    Column(Modifier.padding(16.dp)) {
                        Text(
                            "Вес и повторы",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            "Выбери группу мышц, затем упражнение. Макс. вес и сумма повторов за тренировку — тап по точке или столбцу для деталей.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 4.dp),
                        )
                        Spacer(Modifier.height(8.dp))
                        if (snapshot.exercises.isEmpty()) {
                            Text(
                                "Нет упражнений в истории",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        } else {
                            val byGroup = remember(snapshot.exercises) {
                                snapshot.exercises.groupBy {
                                    MuscleGroups.resolve(it.muscleGroup, it.name)
                                }
                            }
                            val tabs = remember(byGroup) {
                                MuscleGroups.primaryTabs +
                                    listOfNotNull(
                                        MuscleGroup.OTHER.takeIf {
                                            !byGroup[MuscleGroup.OTHER].isNullOrEmpty()
                                        },
                                    )
                            }
                            val selectedGroup = remember(selectedId, snapshot.exercises) {
                                snapshot.exercises.find { it.id == selectedId }
                                    ?.let { MuscleGroups.resolve(it.muscleGroup, it.name) }
                            }
                            var expandedGroup by rememberSaveable {
                                mutableStateOf(selectedGroup?.name)
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                tabs.forEach { group ->
                                    val items = byGroup[group].orEmpty()
                                    MuscleGroupAccordion(
                                        title = group.title,
                                        count = items.size,
                                        expanded = expandedGroup == group.name,
                                        onToggle = {
                                            expandedGroup =
                                                if (expandedGroup == group.name) null else group.name
                                        },
                                        exercises = items,
                                        selectedId = selectedId,
                                        onSelect = { id ->
                                            selectedPoint = null
                                            viewModel.selectExercise(id)
                                        },
                                    )
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                            Text(
                                selectedName.ifBlank { "Упражнение" },
                                style = MaterialTheme.typography.titleSmall,
                            )
                            if (series.isEmpty()) {
                                Text(
                                    "Нет подходов в истории",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(top = 8.dp),
                                )
                            } else {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 8.dp),
                                ) {
                                    Row(
                                        Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        FilterChip(
                                            selected = metric == ProgressMetric.WEIGHT,
                                            onClick = { metric = ProgressMetric.WEIGHT },
                                            label = {
                                                Text("Вес", maxLines = 1, softWrap = false)
                                            },
                                        )
                                        FilterChip(
                                            selected = metric == ProgressMetric.REPS,
                                            onClick = { metric = ProgressMetric.REPS },
                                            label = {
                                                Text("Повторы", maxLines = 1, softWrap = false)
                                            },
                                        )
                                    }
                                }
                                val epochDays = series.map { it.epochDay }
                                val dateLabels = series.map { it.dateLabel }
                                when (metric) {
                                    ProgressMetric.WEIGHT -> {
                                        Text(
                                            "Вес, кг",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(top = 10.dp),
                                        )
                                        LineChart(
                                            values = series.map { it.maxKg.toFloat() },
                                            labels = dateLabels,
                                            epochDays = epochDays,
                                            lineColor = MaterialTheme.colorScheme.primary,
                                            pointColor = MaterialTheme.colorScheme.tertiary,
                                            selectedIndex = selectedIndex,
                                            onPointClick = { index ->
                                                selectedPoint = series[index]
                                            },
                                        )
                                    }
                                    ProgressMetric.REPS -> {
                                        Text(
                                            "Повторы",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(top = 10.dp),
                                        )
                                        LineChart(
                                            values = series.map { it.totalReps.toFloat() },
                                            labels = dateLabels,
                                            epochDays = epochDays,
                                            lineColor = RepsLineDarkBlue,
                                            pointColor = RepsPointBlue,
                                            selectedIndex = selectedIndex,
                                            onPointClick = { index ->
                                                selectedPoint = series[index]
                                            },
                                        )
                                    }
                                }
                                val last = series.last()
                                val first = series.first()
                                val deltaKg = last.maxKg - first.maxKg
                                val deltaReps = last.totalReps - first.totalReps
                                val kgText = when {
                                    series.size < 2 -> "одна точка"
                                    deltaKg > 0 -> "+${Notation.formatKg(deltaKg)} кг"
                                    deltaKg < 0 -> "${Notation.formatKg(deltaKg)} кг"
                                    else -> "вес без изменения"
                                }
                                val repsText = when {
                                    series.size < 2 -> ""
                                    deltaReps > 0 -> " · +$deltaReps повт."
                                    deltaReps < 0 -> " · $deltaReps повт."
                                    else -> " · повторы без изменения"
                                }
                                Text(
                                    "Сейчас ${Notation.formatKg(last.maxKg)} кг, ${last.totalReps} повт. · $kgText$repsText",
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.padding(top = 8.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    selectedPoint?.let { point ->
        AlertDialog(
            onDismissRequest = { selectedPoint = null },
            title = { Text("${point.dateLabel} ${point.weekdayLabel}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Вес (макс): ${formatKgLine(point.maxKg)}")
                    Text("Повторы в лучшем: ${point.repsAtMax}")
                    Text("Всего повторов: ${point.totalReps}")
                    Text("Подходов: ${point.setCount}")
                    Text("Объём: ${Notation.formatKg(point.volumeKg)}")
                    if (point.setLines.isNotEmpty()) {
                        Spacer(Modifier.height(8.dp))
                        point.setLines.forEach { line ->
                            Text(
                                line,
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { selectedPoint = null }) { Text("ОК") }
            },
        )
    }
}

@Composable
private fun StatCard(
    title: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    Surface(shape = RoundedCornerShape(16.dp), tonalElevation = 1.dp, modifier = modifier) {
        Column(Modifier.padding(16.dp)) {
            Text(
                title,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                value,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MuscleGroupAccordion(
    title: String,
    count: Int,
    expanded: Boolean,
    onToggle: () -> Unit,
    exercises: List<ProgressExercise>,
    selectedId: String?,
    onSelect: (String) -> Unit,
) {
    val hasSelected = exercises.any { it.id == selectedId }
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (expanded) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
        } else {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
        },
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggle),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = if (!expanded && hasSelected) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                    modifier = Modifier.weight(1f),
                )
                Text(
                    count.toString(),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(end = 6.dp),
                )
                Icon(
                    if (expanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                    contentDescription = if (expanded) "Свернуть" else "Развернуть",
                )
            }
            if (expanded) {
                Spacer(Modifier.height(8.dp))
                if (exercises.isEmpty()) {
                    Text(
                        "Нет упражнений в этой группе",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        exercises.forEach { ex ->
                            FilterChip(
                                selected = ex.id == selectedId,
                                onClick = { onSelect(ex.id) },
                                label = {
                                    Text(
                                        ex.name,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}

private val RepsLineDarkBlue = Color(0xFF1E3A8A)
private val RepsPointBlue = Color(0xFF3B82F6)

private fun formatKgLine(kg: Double): String =
    if (kg <= 0.0) "свой вес" else "${Notation.formatKg(kg)} кг"
