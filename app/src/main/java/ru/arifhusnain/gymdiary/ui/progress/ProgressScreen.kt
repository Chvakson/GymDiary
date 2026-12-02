package ru.arifhusnain.gymdiary.ui.progress

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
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
import ru.arifhusnain.gymdiary.ui.CompactCardPaddingH
import ru.arifhusnain.gymdiary.ui.CompactCardPaddingV
import ru.arifhusnain.gymdiary.ui.SettingsGearButton

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ProgressScreen(
    viewModel: ProgressViewModel,
    onSettings: () -> Unit,
) {
    val snapshot by viewModel.snapshot.collectAsStateWithLifecycle()
    val selectedId by viewModel.selectedExerciseId.collectAsStateWithLifecycle()
    val series by viewModel.series.collectAsStateWithLifecycle()
    val selectedName = snapshot.exercises.find { it.id == selectedId }?.name.orEmpty()
    var selectedPoint by remember { mutableStateOf<ProgressPoint?>(null) }
    val selectedIndex = selectedPoint?.let { point ->
        series.indexOfFirst {
            it.epochDay == point.epochDay && it.setLines == point.setLines
        }.takeIf { it >= 0 }
    }
    val weightLine = WeightLineEmerald
    val repsLine = RepsLineDarkBlue

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                title = { Text("Прогресс") },
                actions = { SettingsGearButton(onClick = onSettings) },
            )
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 8.dp),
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
                            "Выбери группу мышц, затем упражнение. Вес и повторы на одном графике — тап по точке для деталей.",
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
                            LaunchedEffect(selectedGroup?.name) {
                                val groupName = selectedGroup?.name ?: return@LaunchedEffect
                                if (expandedGroup == null) {
                                    expandedGroup = groupName
                                }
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
                                FlowRow(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 10.dp),
                                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    ChartLegendSwatch(color = weightLine, label = "Вес, кг")
                                    ChartLegendSwatch(color = repsLine, label = "Повторы")
                                    ChartLegendSwatch(
                                        color = ProgressVolumeFillPurple,
                                        label = "Объём",
                                        fill = true,
                                    )
                                }
                                DualLineChart(
                                    primaryValues = series.map { it.maxKg.toFloat() },
                                    secondaryValues = series.map { it.totalReps.toFloat() },
                                    labels = series.map { it.dateLabel },
                                    epochDays = series.map { it.epochDay },
                                    volumeValues = series.map { it.volumeKg.toFloat() },
                                    primaryColor = weightLine,
                                    secondaryColor = repsLine,
                                    primaryPointColor = WeightPointEmerald,
                                    secondaryPointColor = RepsPointBlue,
                                    volumeFillColor = ProgressVolumeFillPurple,
                                    selectedIndex = selectedIndex,
                                    onPointClick = { index ->
                                        selectedPoint = series[index]
                                    },
                                )
                                ProgressSnapshotCard(
                                    last = series.last(),
                                    first = series.first(),
                                    hasTrend = series.size >= 2,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 10.dp),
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
        Column(Modifier.padding(horizontal = CompactCardPaddingH, vertical = CompactCardPaddingV)) {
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
        Column(Modifier.padding(horizontal = CompactCardPaddingH, vertical = CompactCardPaddingV)) {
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

private val WeightLineEmerald = Color(0xFF10B981)
private val WeightPointEmerald = Color(0xFF059669)
private val RepsLineDarkBlue = Color(0xFF1E3A8A)
private val RepsPointBlue = Color(0xFF3B82F6)

@Composable
private fun ProgressSnapshotCard(
    last: ProgressPoint,
    first: ProgressPoint,
    hasTrend: Boolean,
    modifier: Modifier = Modifier,
) {
    val outline = MaterialTheme.colorScheme.outlineVariant
    val deltaKg = last.maxKg - first.maxKg
    val deltaReps = last.totalReps - first.totalReps
    val deltaVolume = last.volumeKg - first.volumeKg
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        tonalElevation = 0.dp,
        border = BorderStroke(1.dp, outline),
        color = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                "Сейчас",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                SnapshotMetric(
                    label = "кг",
                    value = if (last.maxKg <= 0.0) "свой вес" else Notation.formatKg(last.maxKg),
                    modifier = Modifier.weight(1f),
                )
                SnapshotMetric(
                    label = "подходы",
                    value = last.setCount.toString(),
                    modifier = Modifier.weight(1f),
                )
                SnapshotMetric(
                    label = "объём",
                    value = Notation.formatKg(last.volumeKg),
                    modifier = Modifier.weight(1f),
                )
            }
            HorizontalDivider(color = outline.copy(alpha = 0.85f))
            Text(
                "Прирост",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                SnapshotDelta(
                    label = "кг",
                    value = if (!hasTrend) {
                        "—"
                    } else {
                        formatSignedKg(deltaKg)
                    },
                    positive = hasTrend && deltaKg > 0,
                    negative = hasTrend && deltaKg < 0,
                    modifier = Modifier.weight(1f),
                )
                SnapshotDelta(
                    label = "повторы",
                    value = if (!hasTrend) {
                        "—"
                    } else {
                        formatSignedInt(deltaReps)
                    },
                    positive = hasTrend && deltaReps > 0,
                    negative = hasTrend && deltaReps < 0,
                    modifier = Modifier.weight(1f),
                )
                SnapshotDelta(
                    label = "объём",
                    value = if (!hasTrend) {
                        "—"
                    } else {
                        formatSignedKg(deltaVolume)
                    },
                    positive = hasTrend && deltaVolume > 0,
                    negative = hasTrend && deltaVolume < 0,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun SnapshotMetric(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        tonalElevation = 1.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
    ) {
        Column(
            Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                softWrap = false,
            )
            Text(
                value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun SnapshotDelta(
    label: String,
    value: String,
    positive: Boolean,
    negative: Boolean,
    modifier: Modifier = Modifier,
) {
    val tint = when {
        positive -> WeightLineEmerald
        negative -> MaterialTheme.colorScheme.error
        else -> MaterialTheme.colorScheme.onSurface
    }
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
    ) {
        Column(
            Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                softWrap = false,
            )
            Text(
                value,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = tint,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun ChartLegendSwatch(
    color: Color,
    label: String,
    fill: Boolean = false,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        if (fill) {
            Box(
                Modifier
                    .size(width = 14.dp, height = 10.dp)
                    .background(color, RoundedCornerShape(3.dp))
                    .border(
                        BorderStroke(1.dp, color.copy(alpha = 1f)),
                        RoundedCornerShape(3.dp),
                    ),
            )
        } else {
            Box(
                Modifier
                    .size(10.dp)
                    .background(color, CircleShape),
            )
        }
        Spacer(Modifier.width(6.dp))
        Text(
            label,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            softWrap = false,
        )
    }
}

private fun formatSignedKg(delta: Double): String = when {
    delta > 0 -> "+${Notation.formatKg(delta)}"
    delta < 0 -> Notation.formatKg(delta)
    else -> "0"
}

private fun formatSignedInt(delta: Int): String = when {
    delta > 0 -> "+$delta"
    else -> delta.toString()
}

private fun formatKgLine(kg: Double): String =
    if (kg <= 0.0) "свой вес" else "${Notation.formatKg(kg)} кг"
