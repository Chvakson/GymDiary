package ru.arifhusnain.gymdiary.ui.detail

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.History
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ru.arifhusnain.gymdiary.data.local.entity.SetEntity
import ru.arifhusnain.gymdiary.data.model.LoadKind
import ru.arifhusnain.gymdiary.data.model.WorkoutStatus
import ru.arifhusnain.gymdiary.data.repository.ExerciseCard
import ru.arifhusnain.gymdiary.data.repository.HistoryLine
import ru.arifhusnain.gymdiary.domain.Notation
import ru.arifhusnain.gymdiary.ui.AppOverflowMenu

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorkoutDetailScreen(
    viewModel: WorkoutDetailViewModel,
    onBack: () -> Unit,
    onOpenTemplates: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val detail by viewModel.detail.collectAsStateWithLifecycle()
    val barWeightKg by viewModel.barWeightKg.collectAsStateWithLifecycle()
    var historyFor by remember { mutableStateOf<ExerciseCard?>(null) }
    var expandedId by remember { mutableStateOf<String?>(null) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(viewModel) {
        viewModel.copyUndoEvent.collect {
            snackbarHostState.currentSnackbarData?.dismiss()
            val result = snackbarHostState.showSnackbar(
                message = "Подходы как в прошлый раз",
                actionLabel = "Отмена",
                duration = SnackbarDuration.Long,
            )
            if (result == SnackbarResult.ActionPerformed) {
                viewModel.undoCopyLast()
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(detail?.title ?: "Тренировка") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Назад")
                    }
                },
                actions = {
                    AppOverflowMenu(
                        onTemplates = onOpenTemplates,
                        onSettings = onOpenSettings,
                    )
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { padding ->
        val current = detail
        if (current == null) {
            Column(Modifier.padding(padding).padding(24.dp)) {
                Text("Загрузка…")
            }
            return@Scaffold
        }
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(current.exercises, key = { it.workoutExercise.id }) { card ->
                ExerciseBlock(
                    card = card,
                    barWeightKg = barWeightKg,
                    expanded = expandedId == card.workoutExercise.id,
                    onToggleExpand = {
                        expandedId =
                            if (expandedId == card.workoutExercise.id) null
                            else card.workoutExercise.id
                    },
                    onDone = { viewModel.setDone(card.workoutExercise.id, it) },
                    onHistory = { historyFor = card },
                    onCopyLast = { viewModel.copyLast(card.workoutExercise.id) },
                    onAddSet = { viewModel.addSet(card.workoutExercise.id, it) },
                    onUpdateSet = viewModel::updateSet,
                    onDeleteSet = viewModel::deleteSet,
                    onNote = { viewModel.setNote(card.workoutExercise.id, it) },
                )
            }
            item {
                Spacer(Modifier.height(8.dp))
                if (current.workout.status == WorkoutStatus.DRAFT) {
                    Button(
                        onClick = viewModel::finish,
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text("Завершить") }
                } else {
                    OutlinedButton(
                        onClick = viewModel::reopen,
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text("Вернуть в черновик") }
                }
            }
        }
    }

    historyFor?.let { card ->
        HistoryDialog(
            title = card.workoutExercise.nameSnapshot,
            lines = card.fullHistory,
            onDismiss = { historyFor = null },
        )
    }
}

@Composable
private fun ExerciseBlock(
    card: ExerciseCard,
    barWeightKg: Double,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    onDone: (Boolean) -> Unit,
    onHistory: () -> Unit,
    onCopyLast: () -> Unit,
    onAddSet: (LoadKind) -> Unit,
    onUpdateSet: (SetEntity) -> Unit,
    onDeleteSet: (SetEntity) -> Unit,
    onNote: (String?) -> Unit,
) {
    Surface(shape = RoundedCornerShape(16.dp), tonalElevation = 1.dp, onClick = onToggleExpand) {
        Column(Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.Top) {
                Checkbox(
                    checked = card.workoutExercise.isDone,
                    onCheckedChange = onDone,
                )
                Column(Modifier.weight(1f).padding(top = 10.dp)) {
                    Text(
                        card.workoutExercise.nameSnapshot,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    card.stackedHistory.forEach { line ->
                        Text(
                            line.text,
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (line.isCurrentWorkout) {
                                MaterialTheme.colorScheme.onSurface
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.padding(top = 2.dp),
                        )
                    }
                    if (card.stackedHistory.isEmpty()) {
                        Text(
                            "пока нет строк",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 2.dp),
                        )
                    }
                }
                IconButton(onClick = onHistory) {
                    Icon(Icons.Outlined.History, contentDescription = "Вся история")
                }
            }
            if (expanded) {
                Spacer(Modifier.height(8.dp))
                Text(
                    "как в заметке: ${card.currentLine.ifBlank { "—" }}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = onCopyLast) { Text("Как в прошлый раз") }
                    OutlinedButton(onClick = { onAddSet(LoadKind.BAR) }) { Text("Ещё подход") }
                }
                Spacer(Modifier.height(8.dp))
                card.currentSets.forEach { set ->
                    SetEditor(
                        set = set,
                        barWeightKg = barWeightKg,
                        onChange = onUpdateSet,
                        onDelete = { onDeleteSet(set) },
                    )
                }
                var note by remember(card.workoutExercise.id, card.workoutExercise.notes) {
                    mutableStateOf(card.workoutExercise.notes.orEmpty())
                }
                OutlinedTextField(
                    value = note,
                    onValueChange = {
                        note = it
                        onNote(it)
                    },
                    label = { Text("Пометка (плечо…)") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    singleLine = true,
                )
            }
        }
    }
}

@Composable
private fun SetEditor(
    set: SetEntity,
    barWeightKg: Double,
    onChange: (SetEntity) -> Unit,
    onDelete: () -> Unit,
) {
    var kindMenu by remember { mutableStateOf(false) }
    val isBar = set.loadKind == LoadKind.BAR
    Column(Modifier.padding(vertical = 6.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (isBar) {
                val initialPlates =
                    if (set.weightKg == 0.0) ""
                    else Notation.formatKg((set.weightKg - barWeightKg).coerceAtLeast(0.0))
                var platesText by remember(set.id) { mutableStateOf(initialPlates) }
                val livePlates = platesText.replace(',', '.').toDoubleOrNull() ?: 0.0
                OutlinedTextField(
                    value = platesText,
                    onValueChange = { raw ->
                        val text = raw.replace(',', '.')
                        platesText = text
                        val p = text.toDoubleOrNull() ?: 0.0
                        onChange(set.copy(weightKg = barWeightKg + p))
                    },
                    label = { Text("блины, кг") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    "итого ${Notation.formatKg(barWeightKg + livePlates)}кг",
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.weight(1f),
                )
            } else {
                NumberField(
                    fieldKey = set.id to "kg",
                    initial = set.weightKg.takeIf { it != 0.0 }?.let { Notation.formatKg(it) }.orEmpty(),
                    label = "кг",
                    modifier = Modifier.weight(1f),
                    onNumber = { onChange(set.copy(weightKg = it ?: 0.0)) },
                )
            }
            Spacer(Modifier.width(8.dp))
            NumberField(
                fieldKey = set.id to "reps",
                initial = set.reps.takeIf { it != 0 }?.toString().orEmpty(),
                label = "повт.",
                modifier = Modifier.weight(1f),
                integer = true,
                onNumber = { onChange(set.copy(reps = it?.toInt() ?: 0)) },
            )
            Spacer(Modifier.width(8.dp))
            NumberField(
                fieldKey = set.id to "extra",
                initial = set.extraReps?.toString().orEmpty(),
                label = "+повт",
                modifier = Modifier.weight(0.8f),
                integer = true,
                onNumber = { onChange(set.copy(extraReps = it?.toInt()?.takeIf { n -> n > 0 })) },
            )
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(top = 4.dp),
        ) {
            BoxWithKind(set.loadKind, onClick = { kindMenu = true })
            DropdownMenu(expanded = kindMenu, onDismissRequest = { kindMenu = false }) {
                LoadKind.entries.forEach { kind ->
                    DropdownMenuItem(
                        text = { Text(kindLabel(kind)) },
                        onClick = {
                            onChange(set.copy(loadKind = kind))
                            kindMenu = false
                        },
                    )
                }
            }
            if (!isBar) {
                Spacer(Modifier.width(8.dp))
                NumberField(
                    fieldKey = set.id to "added",
                    initial = set.addedWeightKg?.let { Notation.formatKg(it) }.orEmpty(),
                    label = "+кг",
                    modifier = Modifier.weight(1f),
                    onNumber = { onChange(set.copy(addedWeightKg = it)) },
                )
            }
            TextButton(onClick = onDelete) { Text("×") }
        }
    }
}

@Composable
private fun BoxWithKind(kind: LoadKind, onClick: () -> Unit) {
    FilterChip(
        selected = true,
        onClick = onClick,
        label = { Text(kindLabel(kind)) },
    )
}

private fun kindLabel(kind: LoadKind): String = when (kind) {
    LoadKind.BAR -> "гриф"
    LoadKind.SINGLE_DUMBBELL -> "по N"
    LoadKind.PAIR_DUMBBELLS -> "N×2"
    LoadKind.BODYWEIGHT -> "тело"
    LoadKind.ADDED_WEIGHT -> "+кг"
}

@Composable
private fun NumberField(
    fieldKey: Any,
    initial: String,
    label: String,
    modifier: Modifier = Modifier,
    integer: Boolean = false,
    onNumber: (Double?) -> Unit,
) {
    var text by remember(fieldKey) { mutableStateOf(initial) }
    OutlinedTextField(
        value = text,
        onValueChange = { raw ->
            val normalized = raw.replace(',', '.')
            text = normalized
            if (normalized.isBlank()) {
                onNumber(null)
                return@OutlinedTextField
            }
            if (integer) {
                normalized.toIntOrNull()?.let { onNumber(it.toDouble()) }
            } else {
                normalized.toDoubleOrNull()?.let(onNumber)
            }
        },
        label = { Text(label) },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        singleLine = true,
        modifier = modifier,
    )
}

@Composable
private fun HistoryDialog(
    title: String,
    lines: List<HistoryLine>,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("История: $title") },
        text = {
            if (lines.isEmpty()) {
                Text("Пока нет прошлых сессий")
            } else {
                Column {
                    lines.asReversed().forEach { line ->
                        Text(
                            "${line.dateLabel}${if (line.isCurrentWorkout) " · сегодня" else ""}",
                            style = MaterialTheme.typography.labelLarge,
                            modifier = Modifier.padding(top = 8.dp),
                        )
                        Text(line.text, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Закрыть") }
        },
    )
}
