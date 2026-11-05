package ru.arifhusnain.gymdiary.ui.detail

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.History
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.zIndex
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ru.arifhusnain.gymdiary.data.local.entity.SetEntity
import ru.arifhusnain.gymdiary.data.model.EquipmentKind
import ru.arifhusnain.gymdiary.data.model.EquipmentPreset
import ru.arifhusnain.gymdiary.data.model.LoadKind
import ru.arifhusnain.gymdiary.data.model.WorkoutStatus
import ru.arifhusnain.gymdiary.data.repository.ExerciseCard
import ru.arifhusnain.gymdiary.data.repository.HistoryLine
import ru.arifhusnain.gymdiary.data.repository.ProgressExercise
import ru.arifhusnain.gymdiary.domain.MuscleGroup
import ru.arifhusnain.gymdiary.domain.MuscleGroups
import ru.arifhusnain.gymdiary.domain.Notation
import ru.arifhusnain.gymdiary.ui.AppOverflowMenu
import ru.arifhusnain.gymdiary.ui.bringIntoViewWhenFocused
import ru.arifhusnain.gymdiary.ui.hideImeOnTapOutside
import ru.arifhusnain.gymdiary.ui.hideImeOnUserScroll
import ru.arifhusnain.gymdiary.ui.rememberHideImeActions

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorkoutDetailScreen(
    viewModel: WorkoutDetailViewModel,
    onBack: () -> Unit,
    onOpenTemplates: () -> Unit,
    onOpenProgress: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val detail by viewModel.detail.collectAsStateWithLifecycle()
    val equipment by viewModel.equipment.collectAsStateWithLifecycle()
    val defaultBarKg by viewModel.barWeightKg.collectAsStateWithLifecycle()
    val catalog by viewModel.catalog.collectAsStateWithLifecycle()
    val onlyLogged by viewModel.showCompleted.collectAsStateWithLifecycle()
    var historyFor by remember { mutableStateOf<ExerciseCard?>(null) }
    var expandedId by remember { mutableStateOf<String?>(null) }
    var addExerciseOpen by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }
    val focusManager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    val imeActions = rememberHideImeActions()

    Scaffold(
        contentWindowInsets = WindowInsets.systemBars,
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
                        onProgress = onOpenProgress,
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
        var listCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }
        var stickyOffsetPx by remember { mutableFloatStateOf(0f) }
        var stickyVisible by remember { mutableStateOf(false) }
        var stickyHeaderH by remember { mutableFloatStateOf(0f) }
        var filterBarH by remember { mutableFloatStateOf(0f) }
        val setBounds = remember { mutableStateMapOf<Int, Pair<Float, Float>>() }
        var stickySetIndex by remember { mutableIntStateOf(0) }
        val visibleExercises = remember(current.exercises, onlyLogged) {
            if (onlyLogged) current.exercises.filter { it.workoutExercise.isDone } else current.exercises
        }
        LaunchedEffect(onlyLogged, visibleExercises.map { it.workoutExercise.id }) {
            if (expandedId != null && visibleExercises.none { it.workoutExercise.id == expandedId }) {
                expandedId = null
                stickyVisible = false
            }
        }
        val expandedCard = visibleExercises.find { it.workoutExercise.id == expandedId }
        LaunchedEffect(expandedId) {
            stickyVisible = false
            stickyOffsetPx = 0f
            stickySetIndex = 0
            setBounds.clear()
        }
        val filterBarDp = with(LocalDensity.current) { filterBarH.toDp() }
        Box(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .imePadding()
                .hideImeOnTapOutside(focusManager, keyboard),
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .hideImeOnUserScroll()
                    .onGloballyPositioned { listCoords = it },
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    bottom = 16.dp,
                    top = 16.dp + filterBarDp,
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(visibleExercises, key = { it.workoutExercise.id }) { card ->
                    val isExpanded = expandedId == card.workoutExercise.id
                    ExerciseBlock(
                        card = card,
                        equipment = equipment,
                        defaultBarKg = defaultBarKg,
                        expanded = isExpanded,
                        onToggleExpand = {
                            expandedId =
                                if (expandedId == card.workoutExercise.id) null
                                else card.workoutExercise.id
                        },
                        onDone = { viewModel.setDone(card.workoutExercise.id, it) },
                        onHistory = { historyFor = card },
                        onAddSet = { viewModel.addSet(card.workoutExercise.id) },
                        onUpdateSet = viewModel::updateSet,
                        onDeleteSet = viewModel::deleteSet,
                        onNote = { viewModel.setNote(card.workoutExercise.id, it) },
                        imeActions = imeActions,
                        onLeaveViewport = { if (isExpanded) stickyVisible = false },
                        onSetInViewport = { index, coords ->
                            val list = listCoords
                            if (isExpanded && list != null && list.isAttached && coords.isAttached) {
                                val box = list.localBoundingBoxOf(coords, clipBounds = false)
                                setBounds[index] = box.top to box.bottom
                                stickySetIndex =
                                    pickStickySetIndex(
                                        setBounds,
                                        filterBarH + stickyHeaderH + stickyOffsetPx,
                                    )
                            }
                        },
                        onCardInViewport = { coords ->
                            val list = listCoords
                            if (!isExpanded || list == null || !list.isAttached || !coords.isAttached) {
                                if (isExpanded) stickyVisible = false
                            } else {
                                val box = list.localBoundingBoxOf(coords, clipBounds = false)
                                val headerH = stickyHeaderH
                                stickyVisible = box.bottom > filterBarH && box.top < filterBarH
                                stickyOffsetPx =
                                    if (headerH > 0f) {
                                        minOf(0f, box.bottom - filterBarH - headerH)
                                    } else {
                                        0f
                                    }
                                stickySetIndex = pickStickySetIndex(
                                    setBounds,
                                    filterBarH + headerH + stickyOffsetPx,
                                )
                            }
                        },
                    )
                }
                item {
                    OutlinedButton(
                        onClick = { addExerciseOpen = true },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(Icons.Outlined.Add, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Добавить упражнение")
                    }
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
            Surface(
                color = MaterialTheme.colorScheme.background,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .zIndex(2f)
                    .onGloballyPositioned { filterBarH = it.size.height.toFloat() },
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        "Показать выполненные",
                        style = MaterialTheme.typography.titleSmall,
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        softWrap = false,
                    )
                    Switch(
                        checked = onlyLogged,
                        onCheckedChange = viewModel::setShowCompleted,
                    )
                }
            }
            if (stickyVisible && expandedCard != null) {
                Surface(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .padding(top = filterBarDp)
                        .padding(horizontal = 16.dp)
                        .zIndex(1f)
                        .offset { IntOffset(0, stickyOffsetPx.toInt()) }
                        .onGloballyPositioned { stickyHeaderH = it.size.height.toFloat() },
                    shape = RoundedCornerShape(bottomStart = 16.dp, bottomEnd = 16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 6.dp,
                    shadowElevation = 8.dp,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                ) {
                    ExerciseHeaderRow(
                        name = expandedCard.workoutExercise.nameSnapshot,
                        done = expandedCard.workoutExercise.isDone,
                        expanded = true,
                        showSummary = false,
                        setLabel = if (stickySetIndex > 0) "Подход $stickySetIndex" else null,
                        onDone = { viewModel.setDone(expandedCard.workoutExercise.id, it) },
                        onToggleExpand = { expandedId = null },
                        onHistory = { historyFor = expandedCard },
                        onAddSet = { viewModel.addSet(expandedCard.workoutExercise.id) },
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                    )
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

    if (addExerciseOpen) {
        AddExerciseDialog(
            catalog = catalog,
            alreadyOnWorkout = detail?.exercises.orEmpty().map { it.workoutExercise.exerciseId }.toSet(),
            onDismiss = { addExerciseOpen = false },
            onConfirm = { name, group, existingId ->
                viewModel.addExercise(name, group, existingId)
                addExerciseOpen = false
            },
        )
    }
}

@Composable
private fun ExerciseBlock(
    card: ExerciseCard,
    equipment: List<EquipmentPreset>,
    defaultBarKg: Double,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    onDone: (Boolean) -> Unit,
    onHistory: () -> Unit,
    onAddSet: () -> Unit,
    onUpdateSet: (SetEntity) -> Unit,
    onDeleteSet: (SetEntity) -> Unit,
    onNote: (String?) -> Unit,
    imeActions: KeyboardActions,
    onCardInViewport: (LayoutCoordinates) -> Unit = {},
    onSetInViewport: (Int, LayoutCoordinates) -> Unit = { _, _ -> },
    onLeaveViewport: () -> Unit = {},
) {
    DisposableEffect(expanded) {
        onDispose {
            if (expanded) onLeaveViewport()
        }
    }
    Surface(
        shape = RoundedCornerShape(16.dp),
        tonalElevation = 1.dp,
        modifier = if (expanded) {
            Modifier.onGloballyPositioned(onCardInViewport)
        } else {
            Modifier
        },
    ) {
        Column(Modifier.padding(12.dp)) {
            ExerciseHeaderRow(
                name = card.workoutExercise.nameSnapshot,
                done = card.workoutExercise.isDone,
                expanded = expanded,
                showSummary = !expanded,
                summaryLines = Notation.formatSetLines(card.currentSets),
                comment = card.workoutExercise.notes,
                onDone = onDone,
                onToggleExpand = onToggleExpand,
                onHistory = onHistory,
                onAddSet = if (expanded) onAddSet else null,
            )
            if (expanded) {
                Spacer(Modifier.height(8.dp))
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    card.currentSets.forEachIndexed { index, set ->
                        SetEditor(
                            index = index + 1,
                            set = set,
                            isSuperset = card.workoutExercise.isSuperset,
                            partA = card.workoutExercise.partA ?: "A",
                            partB = card.workoutExercise.partB ?: "B",
                            equipment = equipment,
                            defaultBarKg = defaultBarKg,
                            onChange = onUpdateSet,
                            onDelete = { onDeleteSet(set) },
                            imeActions = imeActions,
                            onPositioned = { onSetInViewport(index + 1, it) },
                        )
                    }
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
                    label = { Text("Комментарий") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp)
                        .bringIntoViewWhenFocused(),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = imeActions,
                )
            }
        }
    }
}

@Composable
private fun ExerciseHeaderRow(
    name: String,
    done: Boolean,
    expanded: Boolean,
    showSummary: Boolean,
    summaryLines: List<String> = emptyList(),
    comment: String? = null,
    setLabel: String? = null,
    onDone: (Boolean) -> Unit,
    onToggleExpand: () -> Unit,
    onHistory: () -> Unit,
    onAddSet: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val trimmedComment = comment?.trim()?.takeIf { it.isNotEmpty() }
    Row(verticalAlignment = Alignment.Top, modifier = modifier.fillMaxWidth()) {
        Checkbox(
            checked = done,
            onCheckedChange = onDone,
        )
        Column(
            Modifier
                .weight(1f)
                .padding(top = 10.dp)
                .clickable(onClick = onToggleExpand),
        ) {
            Text(
                name,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (setLabel != null) {
                Text(
                    setLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.padding(top = 2.dp),
                )
            }
            if (showSummary) {
                if (summaryLines.isEmpty()) {
                    Text(
                        "сегодня нет подходов",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 2.dp),
                    )
                } else {
                    Column(Modifier.padding(top = 4.dp)) {
                        summaryLines.forEach { line ->
                            Text(
                                line,
                                style = MaterialTheme.typography.bodyMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                softWrap = false,
                            )
                        }
                    }
                }
                if (trimmedComment != null) {
                    Text(
                        trimmedComment,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }
            }
        }
        IconButton(onClick = onToggleExpand) {
            Icon(
                if (expanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                contentDescription = if (expanded) "Свернуть" else "Развернуть",
            )
        }
        IconButton(onClick = onHistory) {
            Icon(Icons.Outlined.History, contentDescription = "Вся история")
        }
        if (onAddSet != null) {
            FilledTonalIconButton(onClick = onAddSet, shape = CircleShape) {
                Icon(Icons.Outlined.Add, contentDescription = "Ещё подход")
            }
        }
    }
}

@Composable
private fun SetEditor(
    index: Int,
    set: SetEntity,
    isSuperset: Boolean,
    partA: String,
    partB: String,
    equipment: List<EquipmentPreset>,
    defaultBarKg: Double,
    onChange: (SetEntity) -> Unit,
    onDelete: () -> Unit,
    imeActions: KeyboardActions,
    onPositioned: (LayoutCoordinates) -> Unit = {},
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        tonalElevation = 3.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier
            .fillMaxWidth()
            .onGloballyPositioned(onPositioned),
    ) {
        Column(Modifier.padding(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                "$index",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier.weight(1f),
            )
            FilledTonalIconButton(onClick = onDelete, shape = CircleShape) {
                Icon(Icons.Outlined.Close, contentDescription = "Удалить подход")
            }
        }
        MovementBlock(
            title = if (isSuperset) partA else null,
            setId = set.id,
            side = "a",
            weightKg = set.weightKg,
            loadKind = set.loadKind,
            reps = set.reps,
            extraReps = set.extraReps,
            barKg = set.barKg,
            equipmentId = set.equipmentId,
            equipment = equipment,
            defaultBarKg = defaultBarKg,
            onWeightKind = { w, kind, bar, eqId ->
                onChange(set.copy(weightKg = w, loadKind = kind, barKg = bar, equipmentId = eqId))
            },
            onReps = { r, extra -> onChange(set.copy(reps = r, extraReps = extra)) },
            imeActions = imeActions,
        )
        if (isSuperset) {
            Spacer(Modifier.height(8.dp))
            MovementBlock(
                title = partB,
                setId = set.id,
                side = "b",
                weightKg = set.bWeightKg ?: 0.0,
                loadKind = set.bLoadKind ?: LoadKind.MACHINE,
                reps = set.bReps ?: 0,
                extraReps = null,
                barKg = set.bBarKg,
                equipmentId = set.bEquipmentId,
                equipment = equipment,
                defaultBarKg = defaultBarKg,
                onWeightKind = { w, kind, bar, eqId ->
                    onChange(
                        set.copy(
                            bWeightKg = w,
                            bLoadKind = kind,
                            bBarKg = bar,
                            bEquipmentId = eqId,
                            bReps = set.bReps ?: 0,
                        ),
                    )
                },
                onReps = { r, _ -> onChange(set.copy(bReps = r)) },
                imeActions = imeActions,
            )
        }
        }
    }
}

@Composable
private fun MovementBlock(
    title: String?,
    setId: String,
    side: String,
    weightKg: Double,
    loadKind: LoadKind,
    reps: Int,
    extraReps: Int?,
    barKg: Double?,
    equipmentId: String?,
    equipment: List<EquipmentPreset>,
    defaultBarKg: Double,
    onWeightKind: (Double, LoadKind, Double?, String?) -> Unit,
    onReps: (Int, Int?) -> Unit,
    imeActions: KeyboardActions,
) {
    var menu by remember { mutableStateOf(false) }
    val matched = equipment.find { it.id == equipmentId }
        ?: matchEquipment(equipment, loadKind, barKg, defaultBarKg)
    val useBar = matched?.kind == EquipmentKind.BAR ||
        (matched == null && (loadKind == LoadKind.BAR || barKg != null))
    val selectedBarKg = when {
        useBar && matched != null -> matched.kg
        useBar && barKg != null -> barKg
        useBar -> defaultBarKg
        else -> 0.0
    }
    val otherKind =
        if (matched?.pair == true || loadKind == LoadKind.PAIR_DUMBBELLS) {
            LoadKind.PAIR_DUMBBELLS
        } else {
            LoadKind.MACHINE
        }
    val typedKg = if (useBar) (weightKg - selectedBarKg).coerceAtLeast(0.0) else weightKg
    var weightText by remember(setId, side) {
        mutableStateOf(if (typedKg == 0.0) "" else Notation.formatKg(typedKg))
    }
    val liveTyped = weightText.replace(',', '.').toDoubleOrNull() ?: 0.0
    Column {
        if (title != null) {
            Text(
                title,
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = weightText,
                onValueChange = { raw ->
                    val text = raw.replace(',', '.')
                    weightText = text
                    val p = text.toDoubleOrNull() ?: 0.0
                    if (useBar) {
                        onWeightKind(selectedBarKg + p, LoadKind.BAR, selectedBarKg, matched?.id)
                    } else {
                        onWeightKind(p, otherKind, null, matched?.id)
                    }
                },
                label = { FieldLabel("вес") },
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Decimal,
                    imeAction = ImeAction.Done,
                ),
                keyboardActions = imeActions,
                singleLine = true,
                modifier = Modifier
                    .weight(1f)
                    .bringIntoViewWhenFocused(),
            )
            if (useBar) {
                Spacer(Modifier.width(8.dp))
                Text(
                    "итого ${Notation.formatKg(selectedBarKg + liveTyped)}кг",
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.weight(1f),
                )
            }
            Spacer(Modifier.width(8.dp))
            val repsInitial = when {
                extraReps != null && extraReps > 0 -> "${reps}+$extraReps"
                reps != 0 -> reps.toString()
                else -> ""
            }
            NumberField(
                fieldKey = setId to "${side}reps",
                initial = repsInitial,
                label = "повт",
                placeholder = "12+1",
                keyboardType = KeyboardType.Text,
                imeActions = imeActions,
                modifier = Modifier
                    .weight(1f)
                    .bringIntoViewWhenFocused(),
                onText = { text ->
                    val plus = Regex("""^(\d+)\s*\+\s*(\d+)$""").find(text.trim())
                    if (plus != null) {
                        onReps(plus.groupValues[1].toInt(), plus.groupValues[2].toInt())
                    } else {
                        onReps(text.toIntOrNull() ?: 0, null)
                    }
                },
            )
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(top = 4.dp),
        ) {
            if (!useBar && matched?.pair == true) {
                Text(
                    "×2",
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    softWrap = false,
                )
                Spacer(Modifier.width(8.dp))
            }
            FilterChip(
                selected = matched != null,
                onClick = { menu = true },
                label = {
                    Text(
                        matched?.chipLabel()
                            ?: if (useBar) {
                                "Гриф ${Notation.formatKg(selectedBarKg)}кг"
                            } else {
                                "снаряд"
                            },
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
            )
            DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                val bars = equipment.filter { it.kind == EquipmentKind.BAR }
                val others = equipment.filter { it.kind == EquipmentKind.OTHER }
                if (bars.isNotEmpty()) {
                    DropdownMenuItem(
                        text = {
                            Text(
                                "Гриф",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        },
                        onClick = {},
                        enabled = false,
                    )
                    bars.forEach { item ->
                        DropdownMenuItem(
                            text = { Text(item.chipLabel(), maxLines = 1, softWrap = false) },
                            onClick = {
                                // Keep already typed plates/weight when switching bars or from other.
                                val plates = liveTyped
                                onWeightKind(item.kg + plates, LoadKind.BAR, item.kg, item.id)
                                menu = false
                            },
                        )
                    }
                }
                if (bars.isNotEmpty() && others.isNotEmpty()) {
                    Spacer(
                        Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp, horizontal = 12.dp)
                            .height(1.dp)
                            .background(MaterialTheme.colorScheme.outlineVariant),
                    )
                }
                if (others.isNotEmpty()) {
                    DropdownMenuItem(
                        text = {
                            Text(
                                "Остальное",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        },
                        onClick = {},
                        enabled = false,
                    )
                    others.forEach { item ->
                        DropdownMenuItem(
                            text = { Text(item.chipLabel(), maxLines = 1, softWrap = false) },
                            onClick = {
                                val kind =
                                    if (item.pair) LoadKind.PAIR_DUMBBELLS else LoadKind.MACHINE
                                onWeightKind(liveTyped, kind, null, item.id)
                                menu = false
                            },
                        )
                    }
                }
            }
        }
    }
}

private fun pickStickySetIndex(
    bounds: Map<Int, Pair<Float, Float>>,
    pinY: Float,
): Int {
    if (bounds.isEmpty()) return 0
    val covering = bounds.filter { (_, r) -> r.first <= pinY && r.second > pinY }
    if (covering.isNotEmpty()) return covering.keys.min()
    val passed = bounds.filter { it.value.second <= pinY }
    if (passed.isNotEmpty()) return passed.keys.max()
    return bounds.keys.min()
}

private fun matchEquipment(
    equipment: List<EquipmentPreset>,
    loadKind: LoadKind,
    barKg: Double?,
    defaultBarKg: Double,
): EquipmentPreset? {
    if (loadKind != LoadKind.BAR && barKg == null) return null
    val kg = barKg ?: defaultBarKg
    return equipment.find { it.kind == EquipmentKind.BAR && it.kg == kg }
}

@Composable
private fun FieldLabel(text: String) {
    Text(text, maxLines = 1, softWrap = false, overflow = TextOverflow.Clip)
}

@Composable
private fun NumberField(
    fieldKey: Any,
    initial: String,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    keyboardType: KeyboardType = KeyboardType.Decimal,
    imeActions: KeyboardActions = KeyboardActions.Default,
    onNumber: ((Double?) -> Unit)? = null,
    onText: ((String) -> Unit)? = null,
) {
    var text by remember(fieldKey) { mutableStateOf(initial) }
    OutlinedTextField(
        value = text,
        onValueChange = { raw ->
            val normalized = raw.replace(',', '.')
            text = normalized
            onText?.invoke(normalized)
            if (onNumber != null) {
                if (normalized.isBlank()) onNumber(null)
                else normalized.toDoubleOrNull()?.let(onNumber)
            }
        },
        label = { FieldLabel(label) },
        placeholder = placeholder?.let { hint -> { FieldLabel(hint) } },
        keyboardOptions = KeyboardOptions(
            keyboardType = keyboardType,
            imeAction = ImeAction.Done,
        ),
        keyboardActions = imeActions,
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
                        line.setLines.forEach { setLine ->
                            Text(
                                setLine,
                                style = MaterialTheme.typography.bodyMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                softWrap = false,
                            )
                        }
                        line.comment?.let { comment ->
                            Text(
                                comment,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(top = 2.dp),
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Закрыть") }
        },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddExerciseDialog(
    catalog: List<ProgressExercise>,
    alreadyOnWorkout: Set<String>,
    onDismiss: () -> Unit,
    onConfirm: (name: String, group: MuscleGroup, existingId: String?) -> Unit,
) {
    var newName by remember { mutableStateOf("") }
    var newGroup by remember { mutableStateOf(MuscleGroup.OTHER) }
    var groupTouched by remember { mutableStateOf(false) }
    var selectedId by remember { mutableStateOf<String?>(null) }
    val suggestions = remember(newName, catalog, alreadyOnWorkout) {
        val q = newName.trim()
        catalog
            .filter { it.id !in alreadyOnWorkout }
            .filter {
                q.isEmpty() || it.name.contains(q, ignoreCase = true)
            }
            .take(8)
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Добавить упражнение") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = newName,
                    onValueChange = { text ->
                        newName = text
                        selectedId = null
                        if (!groupTouched && text.isNotBlank()) {
                            newGroup = MuscleGroups.classify(text)
                        }
                    },
                    label = { Text("Название") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (suggestions.isNotEmpty()) {
                    Text(
                        "Из каталога",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    suggestions.forEach { item ->
                        val selected = selectedId == item.id
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (selected) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    selectedId = item.id
                                    newName = item.name
                                    if (!groupTouched) {
                                        newGroup = MuscleGroups.resolve(item.muscleGroup, item.name)
                                    }
                                },
                        ) {
                            Text(
                                item.name,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
                MuscleGroupDropdown(
                    selected = newGroup,
                    onSelect = {
                        groupTouched = true
                        newGroup = it
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onConfirm(newName, newGroup, selectedId)
                },
                enabled = newName.trim().isNotEmpty(),
            ) { Text("Добавить") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Отмена") }
        },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MuscleGroupDropdown(
    selected: MuscleGroup,
    onSelect: (MuscleGroup) -> Unit,
    modifier: Modifier = Modifier,
) {
    var expanded by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = it },
        modifier = modifier,
    ) {
        OutlinedTextField(
            value = selected.title,
            onValueChange = {},
            readOnly = true,
            singleLine = true,
            label = { Text("Группа", maxLines = 1, softWrap = false) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            modifier = Modifier
                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                .fillMaxWidth(),
        )
        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
        ) {
            MuscleGroups.all.forEach { group ->
                DropdownMenuItem(
                    text = { Text(group.title) },
                    onClick = {
                        onSelect(group)
                        expanded = false
                    },
                )
            }
        }
    }
}
