package ru.arifhusnain.gymdiary.ui.progress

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
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ru.arifhusnain.gymdiary.domain.Notation
import ru.arifhusnain.gymdiary.ui.AppOverflowMenu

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
    val series by viewModel.weightSeries.collectAsStateWithLifecycle()
    val selectedName = snapshot.exercises.find { it.id == selectedId }?.name.orEmpty()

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
                            "По шаблонам",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                        )
                        if (snapshot.byTemplate.isEmpty()) {
                            Text(
                                "Пока нет тренировок",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(top = 8.dp),
                            )
                        } else {
                            BarChart(
                                values = snapshot.byTemplate.map { it.count.toFloat() },
                                labels = snapshot.byTemplate.map { it.name },
                            )
                            snapshot.byTemplate.forEach { row ->
                                Text(
                                    "${row.name}: ${row.count}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.padding(top = 4.dp),
                                )
                            }
                        }
                    }
                }
            }
            item {
                Surface(shape = RoundedCornerShape(16.dp), tonalElevation = 1.dp) {
                    Column(Modifier.padding(16.dp)) {
                        Text(
                            "Вес по упражнениям",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            "Максимальный вес подхода за тренировку.",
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
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                snapshot.exercises.take(16).forEach { ex ->
                                    FilterChip(
                                        selected = ex.id == selectedId,
                                        onClick = { viewModel.selectExercise(ex.id) },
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
                            Spacer(Modifier.height(8.dp))
                            Text(
                                selectedName.ifBlank { "Упражнение" },
                                style = MaterialTheme.typography.titleSmall,
                            )
                            if (series.isEmpty()) {
                                Text(
                                    "Нет весов в подходах",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(top = 8.dp),
                                )
                            } else {
                                LineChart(
                                    values = series.map { it.kg.toFloat() },
                                    labels = series.map { it.dateLabel },
                                )
                                val last = series.last()
                                val first = series.first()
                                val delta = last.kg - first.kg
                                val deltaText = when {
                                    series.size < 2 -> "одна точка"
                                    delta > 0 -> "+${Notation.formatKg(delta)} кг"
                                    delta < 0 -> "${Notation.formatKg(delta)} кг"
                                    else -> "без изменения"
                                }
                                Text(
                                    "Сейчас ${Notation.formatKg(last.kg)} кг · $deltaText",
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
