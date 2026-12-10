package ru.arifhusnain.gymdiary.ui.detail

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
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
import ru.arifhusnain.gymdiary.ui.CompactSetPadding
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
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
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
import kotlinx.coroutines.delay
import ru.arifhusnain.gymdiary.data.local.entity.SetEntity
import ru.arifhusnain.gymdiary.data.model.EquipmentKind
import ru.arifhusnain.gymdiary.data.model.EquipmentPreset
import ru.arifhusnain.gymdiary.data.model.LoadKind
import ru.arifhusnain.gymdiary.data.model.WeightMode
import ru.arifhusnain.gymdiary.data.repository.ProgressExercise
import ru.arifhusnain.gymdiary.data.model.WorkoutStatus
import ru.arifhusnain.gymdiary.data.repository.ExerciseCard
import ru.arifhusnain.gymdiary.data.repository.HistoryLine
import ru.arifhusnain.gymdiary.domain.Dates
import ru.arifhusnain.gymdiary.domain.Notation
import ru.arifhusnain.gymdiary.domain.WeightMath
import ru.arifhusnain.gymdiary.ui.EquipmentCategoryDropdown
import ru.arifhusnain.gymdiary.ui.SettingsGearButton
import ru.arifhusnain.gymdiary.ui.bringIntoViewWhenFocused
import ru.arifhusnain.gymdiary.ui.exercises.CatalogPickerDialog
import ru.arifhusnain.gymdiary.ui.hideImeOnTapOutside
import ru.arifhusnain.gymdiary.ui.hideImeOnUserScroll
import ru.arifhusnain.gymdiary.ui.rememberHideImeActions
import ru.arifhusnain.gymdiary.ui.reorder.DragReorderColumn
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun WorkoutDetailScreen(
    viewModel: WorkoutDetailViewModel,
    onBack: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val detail by viewModel.detail.collectAsStateWithLifecycle()
    val equipment by viewModel.equipment.collectAsStateWithLifecycle()
    val defaultBarKg by viewModel.barWeightKg.collectAsStateWithLifecycle()
    val catalog by viewModel.catalog.collectAsStateWithLifecycle()
    val onlyLogged by viewModel.showCompleted.collectAsStateWithLifecycle()
    val restTimer by viewModel.restTimer.collectAsStateWithLifecycle()
    val restAlertEnabled by viewModel.restAlertEnabled.collectAsStateWithLifecycle()
    var historyFor by remember { mutableStateOf<ExerciseCard?>(null) }
    var expandedId by remember { mutableStateOf<String?>(null) }
    var addExerciseOpen by remember { mutableStateOf(false) }
    var pendingRemove by remember { mutableStateOf<ExerciseCard?>(null) }
    var reorderMode by remember { mutableStateOf(false) }
    var warmupExpanded by rememberSaveable { mutableStateOf(false) }
    var exercisesExpanded by rememberSaveable { mutableStateOf(true) }
    var cooldownExpanded by rememberSaveable { mutableStateOf(false) }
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
                    SettingsGearButton(onClick = onOpenSettings)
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
        val allExercises = current.exercises
        val visibleExercises = remember(allExercises, onlyLogged, reorderMode) {
            if (reorderMode || !onlyLogged) allExercises
            else allExercises.filter { it.workoutExercise.isDone }
        }
        var reorderItems by remember { mutableStateOf(visibleExercises) }
        var reorderDragging by remember { mutableStateOf(false) }
        LaunchedEffect(visibleExercises.map { it.workoutExercise.id }, reorderMode) {
            if (!reorderDragging) {
                reorderItems = visibleExercises
            }
        }
        fun enterBlockEdit() {
            reorderMode = true
            expandedId = null
            stickyVisible = false
            if (onlyLogged) viewModel.setShowCompleted(false)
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
            if (reorderMode) {
                Column(
                    Modifier
                        .fillMaxSize()
                        .padding(
                            start = 16.dp,
                            end = 16.dp,
                            bottom = 16.dp,
                            top = 16.dp + filterBarDp,
                        ),
                ) {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .padding(bottom = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            "Тяни за ≡ · удали крестиком",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f),
                        )
                        TextButton(onClick = { reorderMode = false }) {
                            Text("Готово")
                        }
                    }
                    DragReorderColumn(
                        items = reorderItems,
                        keyOf = { it.workoutExercise.id },
                        onDraggingChange = { reorderDragging = it },
                        onMove = { from, to ->
                            val next = reorderItems.toMutableList()
                            val item = next.removeAt(from)
                            next.add(to, item)
                            reorderItems = next
                            viewModel.reorderExercises(next.map { it.workoutExercise.id })
                        },
                        modifier = Modifier.weight(1f, fill = false).fillMaxWidth(),
                    ) { card, index, isDragging, dragHandle ->
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            tonalElevation = if (isDragging) 4.dp else 1.dp,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        ) {
                            Row(
                                Modifier.padding(horizontal = 4.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                dragHandle()
                                Text(
                                    "${index + 1}. ${card.workoutExercise.nameSnapshot}",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                                FilledTonalIconButton(
                                    onClick = { pendingRemove = card },
                                    shape = CircleShape,
                                ) {
                                    Icon(Icons.Outlined.Close, contentDescription = "Удалить")
                                }
                            }
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .hideImeOnUserScroll()
                        .onGloballyPositioned { listCoords = it },
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        bottom = if (restTimer.active) {
                            if (restTimer.collapsed) 72.dp else 140.dp
                        } else {
                            16.dp
                        },
                        top = 16.dp + filterBarDp,
                    ),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    item(key = "warmup") {
                        PhaseSection(
                            title = "Разминка",
                            expanded = warmupExpanded,
                            onToggle = { warmupExpanded = !warmupExpanded },
                            note = current.workout.warmupNote.orEmpty(),
                            onNoteChange = viewModel::setWarmupNote,
                            elapsedMs = current.workout.warmupElapsedMs,
                            firstPlayAtMillis = current.workout.warmupFirstPlayAtMillis,
                            lastStopAtMillis = current.workout.warmupLastStopAtMillis,
                            onPlay = viewModel::onWarmupPlay,
                            onStop = viewModel::onWarmupStop,
                            onReset = viewModel::resetWarmupTimer,
                            imeActions = imeActions,
                        )
                    }
                    item(key = "exercises") {
                        ExercisesSection(
                            expanded = exercisesExpanded,
                            onToggle = {
                                exercisesExpanded = !exercisesExpanded
                                if (!exercisesExpanded) {
                                    expandedId = null
                                    stickyVisible = false
                                }
                            },
                            count = visibleExercises.size,
                            cards = visibleExercises,
                            expandedId = expandedId,
                            catalog = catalog,
                            equipment = equipment,
                            defaultBarKg = defaultBarKg,
                            imeActions = imeActions,
                            onLongPress = ::enterBlockEdit,
                            onToggleExpand = { id ->
                                expandedId = if (expandedId == id) null else id
                            },
                            onDone = { id, done -> viewModel.setDone(id, done) },
                            onHistory = { historyFor = it },
                            onAddSet = { viewModel.addSet(it) },
                            onUpdateSet = viewModel::updateSet,
                            onDeleteSet = viewModel::deleteSet,
                            onStartRest = viewModel::startRest,
                            onNote = { id, note -> viewModel.setNote(id, note) },
                            onAddExercise = { addExerciseOpen = true },
                            onLeaveViewport = { id ->
                                if (expandedId == id) stickyVisible = false
                            },
                            onSetInViewport = { setIndex, coords ->
                                val list = listCoords
                                if (list != null && list.isAttached && coords.isAttached) {
                                    val box = list.localBoundingBoxOf(coords, clipBounds = false)
                                    setBounds[setIndex] = box.top to box.bottom
                                    stickySetIndex = pickStickySetIndex(
                                        setBounds,
                                        filterBarH + stickyHeaderH + stickyOffsetPx,
                                    )
                                }
                            },
                            onCardInViewport = { id, coords ->
                                val list = listCoords
                                val isExpanded = expandedId == id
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
                    item(key = "cooldown") {
                        PhaseSection(
                            title = "Заминка",
                            expanded = cooldownExpanded,
                            onToggle = { cooldownExpanded = !cooldownExpanded },
                            note = current.workout.cooldownNote.orEmpty(),
                            onNoteChange = viewModel::setCooldownNote,
                            elapsedMs = current.workout.cooldownElapsedMs,
                            firstPlayAtMillis = current.workout.cooldownFirstPlayAtMillis,
                            lastStopAtMillis = current.workout.cooldownLastStopAtMillis,
                            onPlay = viewModel::onCooldownPlay,
                            onStop = viewModel::onCooldownStop,
                            onReset = viewModel::resetCooldownTimer,
                            imeActions = imeActions,
                        )
                    }
                    item(key = "finish") {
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
                        if (reorderMode) "Редактирование блоков" else "Показать выполненные",
                        style = MaterialTheme.typography.titleSmall,
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        softWrap = false,
                    )
                    if (!reorderMode) {
                        Switch(
                            checked = onlyLogged,
                            onCheckedChange = viewModel::setShowCompleted,
                        )
                    }
                }
            }
            if (!reorderMode && exercisesExpanded && stickyVisible && expandedCard != null) {
                Surface(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .padding(top = filterBarDp)
                        .padding(horizontal = 12.dp)
                        .zIndex(1f)
                        .offset { IntOffset(0, stickyOffsetPx.toInt()) }
                        .onGloballyPositioned { stickyHeaderH = it.size.height.toFloat() },
                    shape = RoundedCornerShape(bottomStart = 12.dp, bottomEnd = 12.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
                    tonalElevation = 2.dp,
                    shadowElevation = 3.dp,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    ExerciseHeaderRow(
                        name = expandedCard.workoutExercise.nameSnapshot,
                        done = expandedCard.workoutExercise.isDone,
                        showSummary = false,
                        setLabel = if (stickySetIndex > 0) "Подход $stickySetIndex" else null,
                        onDone = { viewModel.setDone(expandedCard.workoutExercise.id, it) },
                        onToggleExpand = { expandedId = null },
                        onHistory = { historyFor = expandedCard },
                        onAddSet = { viewModel.addSet(expandedCard.workoutExercise.id) },
                        compact = true,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                    )
                }
            }
            RestTimerBar(
                state = restTimer,
                alertEnabled = restAlertEnabled,
                onToggleCollapsed = viewModel::toggleRestCollapsed,
                onPauseResume = viewModel::pauseResumeRest,
                onAdjustSec = viewModel::adjustRestSec,
                onStop = viewModel::stopRest,
                onPickDurationSec = viewModel::pickRestDurationSec,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .zIndex(3f),
            )
        }
    }

    historyFor?.let { card ->
        HistoryDialog(
            title = card.workoutExercise.nameSnapshot,
            lines = card.fullHistory,
            onDismiss = { historyFor = null },
        )
    }

    pendingRemove?.let { card ->
        AlertDialog(
            onDismissRequest = { pendingRemove = null },
            title = { Text("Убрать из тренировки?") },
            text = {
                Text(
                    "«${card.workoutExercise.nameSnapshot}» исчезнет только из этой тренировки. " +
                        "История в других тренировках сохранится.",
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val id = card.workoutExercise.id
                        if (expandedId == id) expandedId = null
                        viewModel.removeExercise(id)
                        pendingRemove = null
                    },
                ) { Text("Убрать") }
            },
            dismissButton = {
                TextButton(onClick = { pendingRemove = null }) { Text("Отмена") }
            },
        )
    }

    if (addExerciseOpen) {
        CatalogPickerDialog(
            catalog = catalog,
            excludeIds = detail?.exercises.orEmpty().map { it.workoutExercise.exerciseId }.toSet(),
            title = "Упражнение из каталога",
            onDismiss = { addExerciseOpen = false },
            onConfirm = { picked ->
                picked.firstOrNull()?.let { viewModel.addCatalogExercise(it.id) }
                addExerciseOpen = false
            },
        )
    }
}

@Composable
private fun ExercisesSection(
    expanded: Boolean,
    onToggle: () -> Unit,
    count: Int,
    cards: List<ExerciseCard>,
    expandedId: String?,
    catalog: List<ProgressExercise>,
    equipment: List<EquipmentPreset>,
    defaultBarKg: Double,
    imeActions: KeyboardActions,
    onLongPress: () -> Unit,
    onToggleExpand: (String) -> Unit,
    onDone: (String, Boolean) -> Unit,
    onHistory: (ExerciseCard) -> Unit,
    onAddSet: (String) -> Unit,
    onUpdateSet: (SetEntity) -> Unit,
    onDeleteSet: (SetEntity) -> Unit,
    onStartRest: () -> Unit,
    onNote: (String, String?) -> Unit,
    onAddExercise: () -> Unit,
    onLeaveViewport: (String) -> Unit,
    onSetInViewport: (Int, LayoutCoordinates) -> Unit,
    onCardInViewport: (String, LayoutCoordinates) -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f),
        tonalElevation = 0.dp,
        border = BorderStroke(
            1.dp,
            MaterialTheme.colorScheme.primary.copy(alpha = 0.22f),
        ),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(horizontal = CompactCardPaddingH, vertical = CompactCardPaddingV)) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggle),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        "Упражнения",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        "$count",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Icon(
                    if (expanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                    contentDescription = if (expanded) "Свернуть" else "Развернуть",
                )
            }
            if (expanded) {
                Spacer(Modifier.height(8.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    cards.forEach { card ->
                        val id = card.workoutExercise.id
                        val isExpanded = expandedId == id
                        ExerciseBlock(
                            card = card,
                            catalog = catalog,
                            equipment = equipment,
                            defaultBarKg = defaultBarKg,
                            expanded = isExpanded,
                            onLongPress = onLongPress,
                            onToggleExpand = { onToggleExpand(id) },
                            onDone = { onDone(id, it) },
                            onHistory = { onHistory(card) },
                            onAddSet = { onAddSet(id) },
                            onUpdateSet = onUpdateSet,
                            onDeleteSet = onDeleteSet,
                            onStartRest = onStartRest,
                            onNote = { onNote(id, it) },
                            imeActions = imeActions,
                            onLeaveViewport = { if (isExpanded) onLeaveViewport(id) },
                            onSetInViewport = { setIndex, coords ->
                                if (isExpanded) onSetInViewport(setIndex, coords)
                            },
                            onCardInViewport = { coords -> onCardInViewport(id, coords) },
                        )
                    }
                    OutlinedButton(
                        onClick = onAddExercise,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(Icons.Outlined.Add, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Добавить упражнение")
                    }
                }
            }
        }
    }
}

@Composable
private fun PhaseSection(
    title: String,
    expanded: Boolean,
    onToggle: () -> Unit,
    note: String,
    onNoteChange: (String?) -> Unit,
    elapsedMs: Long,
    firstPlayAtMillis: Long?,
    lastStopAtMillis: Long?,
    onPlay: () -> Unit,
    onStop: (Long) -> Unit,
    onReset: () -> Unit,
    imeActions: KeyboardActions,
) {
    var draft by remember(note) { mutableStateOf(note) }
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f),
        tonalElevation = 0.dp,
        border = BorderStroke(
            1.dp,
            MaterialTheme.colorScheme.primary.copy(alpha = 0.22f),
        ),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(horizontal = CompactCardPaddingH, vertical = CompactCardPaddingV)) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggle),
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
            if (expanded) {
                Spacer(Modifier.height(10.dp))
                PhaseElapsedTimer(
                    phaseTitle = title,
                    elapsedMs = elapsedMs,
                    firstPlayAtMillis = firstPlayAtMillis,
                    lastStopAtMillis = lastStopAtMillis,
                    onPlay = onPlay,
                    onStop = onStop,
                    onReset = onReset,
                )
                Spacer(Modifier.height(10.dp))
                CompactOutlinedTextField(
                    value = draft,
                    onValueChange = {
                        draft = it
                        onNoteChange(it)
                    },
                    label = { Text("Заметка") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .bringIntoViewWhenFocused(),
                    minLines = 2,
                    maxLines = 5,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = imeActions,
                )
            }
        }
    }
}

@Composable
private fun PhaseElapsedTimer(
    phaseTitle: String,
    elapsedMs: Long,
    firstPlayAtMillis: Long?,
    lastStopAtMillis: Long?,
    onPlay: () -> Unit,
    onStop: (Long) -> Unit,
    onReset: () -> Unit,
) {
    var running by remember { mutableStateOf(false) }
    var baseElapsed by remember { mutableLongStateOf(elapsedMs) }
    var startedAt by remember { mutableStateOf<Long?>(null) }
    var nowTick by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var confirmReset by remember { mutableStateOf(false) }

    LaunchedEffect(elapsedMs, running) {
        if (!running) {
            baseElapsed = elapsedMs
        }
    }
    LaunchedEffect(running) {
        if (!running) return@LaunchedEffect
        while (true) {
            nowTick = System.currentTimeMillis()
            delay(250)
        }
    }
    DisposableEffect(Unit) {
        onDispose {
            val start = startedAt
            if (running && start != null) {
                val total = baseElapsed + (System.currentTimeMillis() - start).coerceAtLeast(0L)
                onStop(total)
            }
        }
    }

    val displayMs = if (running) {
        val start = startedAt ?: nowTick
        baseElapsed + (nowTick - start).coerceAtLeast(0L)
    } else {
        baseElapsed
    }
    val canReset = running ||
        displayMs > 0L ||
        firstPlayAtMillis != null ||
        lastStopAtMillis != null

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                formatElapsed(displayMs),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f),
            )
            FilledTonalIconButton(
                onClick = {
                    if (running) {
                        val start = startedAt ?: System.currentTimeMillis()
                        val total = baseElapsed + (System.currentTimeMillis() - start).coerceAtLeast(0L)
                        baseElapsed = total
                        startedAt = null
                        running = false
                        onStop(total)
                    } else {
                        startedAt = System.currentTimeMillis()
                        running = true
                        onPlay()
                    }
                },
                shape = CircleShape,
            ) {
                if (running) {
                    Icon(Icons.Outlined.Stop, contentDescription = "Стоп")
                } else {
                    Icon(Icons.Outlined.PlayArrow, contentDescription = "Старт")
                }
            }
        }
        if (firstPlayAtMillis != null) {
            Text(
                "Старт: ${Dates.formatClock(firstPlayAtMillis)}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (lastStopAtMillis != null) {
            Text(
                "Стоп: ${Dates.formatClock(lastStopAtMillis)}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (canReset) {
            TextButton(
                onClick = { confirmReset = true },
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
            ) {
                Text("Сбросить таймер")
            }
        }
    }

    if (confirmReset) {
        AlertDialog(
            onDismissRequest = { confirmReset = false },
            title = { Text("Сбросить «$phaseTitle»?") },
            text = {
                Text(
                    "Таймер остановится, накопленное время и метки старта/стопа будут очищены.",
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        running = false
                        startedAt = null
                        baseElapsed = 0L
                        confirmReset = false
                        onReset()
                    },
                ) { Text("Сбросить") }
            },
            dismissButton = {
                TextButton(onClick = { confirmReset = false }) { Text("Отмена") }
            },
        )
    }
}

private fun formatElapsed(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val h = totalSec / 3600L
    val m = (totalSec % 3600L) / 60L
    val s = totalSec % 60L
    return if (h > 0L) {
        String.format(Locale.getDefault(), "%d:%02d:%02d", h, m, s)
    } else {
        String.format(Locale.getDefault(), "%02d:%02d", m, s)
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ExerciseBlock(
    card: ExerciseCard,
    catalog: List<ProgressExercise>,
    equipment: List<EquipmentPreset>,
    defaultBarKg: Double,
    expanded: Boolean,
    onLongPress: () -> Unit,
    onToggleExpand: () -> Unit,
    onDone: (Boolean) -> Unit,
    onHistory: () -> Unit,
    onAddSet: () -> Unit,
    onUpdateSet: (SetEntity) -> Unit,
    onDeleteSet: (SetEntity) -> Unit,
    onStartRest: () -> Unit,
    onNote: (String?) -> Unit,
    imeActions: KeyboardActions,
    onCardInViewport: (LayoutCoordinates) -> Unit = {},
    onSetInViewport: (Int, LayoutCoordinates) -> Unit = { _, _ -> },
    onLeaveViewport: () -> Unit = {},
) {
    val profileA = remember(card.workoutExercise, catalog, equipment) {
        resolveWeightProfile(
            catalog = catalog,
            equipment = equipment,
            exerciseId = card.workoutExercise.exerciseId,
            partName = if (card.workoutExercise.isSuperset) card.workoutExercise.partA else null,
        )
    }
    val profileB = remember(card.workoutExercise, catalog, equipment) {
        if (!card.workoutExercise.isSuperset) {
            WeightMath.Profile.DEFAULT
        } else {
            resolveWeightProfile(
                catalog = catalog,
                equipment = equipment,
                exerciseId = null,
                partName = card.workoutExercise.partB,
            )
        }
    }
    DisposableEffect(expanded) {
        onDispose {
            if (expanded) onLeaveViewport()
        }
    }
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 3.dp,
        shadowElevation = 1.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = if (expanded) {
            Modifier.onGloballyPositioned(onCardInViewport)
        } else {
            Modifier
        },
    ) {
        Column(Modifier.padding(horizontal = CompactCardPaddingH, vertical = CompactCardPaddingV)) {
            ExerciseHeaderRow(
                name = card.workoutExercise.nameSnapshot,
                done = card.workoutExercise.isDone,
                showSummary = !expanded,
                summaryLines = Notation.formatSetLines(card.currentSets),
                comment = card.workoutExercise.notes,
                onDone = onDone,
                onToggleExpand = onToggleExpand,
                onLongPress = onLongPress,
                onHistory = onHistory,
                onAddSet = if (expanded) onAddSet else null,
            )
            if (expanded) {
                Spacer(Modifier.height(4.dp))
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    card.currentSets.forEachIndexed { index, set ->
                        SetEditor(
                            index = index + 1,
                            set = set,
                            isSuperset = card.workoutExercise.isSuperset,
                            partA = card.workoutExercise.partA ?: "A",
                            partB = card.workoutExercise.partB ?: "B",
                            profileA = profileA,
                            profileB = profileB,
                            equipment = equipment,
                            defaultBarKg = defaultBarKg,
                            onChange = onUpdateSet,
                            onDelete = { onDeleteSet(set) },
                            onStartRest = onStartRest,
                            imeActions = imeActions,
                            onPositioned = { onSetInViewport(index + 1, it) },
                        )
                    }
                }
                var note by remember(card.workoutExercise.id, card.workoutExercise.notes) {
                    mutableStateOf(card.workoutExercise.notes.orEmpty())
                }
                CompactOutlinedTextField(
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

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ExerciseHeaderRow(
    name: String,
    done: Boolean,
    showSummary: Boolean,
    summaryLines: List<String> = emptyList(),
    comment: String? = null,
    setLabel: String? = null,
    onDone: (Boolean) -> Unit,
    onToggleExpand: () -> Unit,
    onLongPress: (() -> Unit)? = null,
    onHistory: () -> Unit,
    onRemove: (() -> Unit)? = null,
    onAddSet: (() -> Unit)? = null,
    compact: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val trimmedComment = comment?.trim()?.takeIf { it.isNotEmpty() }
    Row(
        verticalAlignment = if (compact) Alignment.CenterVertically else Alignment.Top,
        modifier = modifier.fillMaxWidth(),
    ) {
        Checkbox(
            checked = done,
            onCheckedChange = onDone,
        )
        Column(
            Modifier
                .weight(1f)
                .padding(top = if (compact) 0.dp else 10.dp)
                .then(
                    if (onLongPress != null) {
                        Modifier.combinedClickable(
                            onClick = onToggleExpand,
                            onLongClick = onLongPress,
                        )
                    } else {
                        Modifier.clickable(onClick = onToggleExpand)
                    },
                ),
        ) {
            Text(
                name,
                style = if (compact) {
                    MaterialTheme.typography.titleSmall
                } else {
                    MaterialTheme.typography.titleMedium
                },
                fontWeight = FontWeight.SemiBold,
                maxLines = if (compact) 1 else 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (setLabel != null) {
                Text(
                    setLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.padding(top = 1.dp),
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
        if (!compact) {
            IconButton(onClick = onHistory) {
                Icon(Icons.Outlined.History, contentDescription = "Вся история")
            }
            if (onRemove != null) {
                IconButton(onClick = onRemove) {
                    Icon(Icons.Outlined.Delete, contentDescription = "Убрать из тренировки")
                }
            }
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
    profileA: WeightMath.Profile,
    profileB: WeightMath.Profile,
    equipment: List<EquipmentPreset>,
    defaultBarKg: Double,
    onChange: (SetEntity) -> Unit,
    onDelete: () -> Unit,
    onStartRest: () -> Unit,
    imeActions: KeyboardActions,
    onPositioned: (LayoutCoordinates) -> Unit = {},
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.background,
        tonalElevation = 0.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .onGloballyPositioned(onPositioned),
    ) {
        Column(Modifier.padding(CompactSetPadding)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                "$index",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier.weight(1f),
            )
            TextButton(
                onClick = onStartRest,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
            ) {
                Text("Отдых")
            }
            IconButton(onClick = onDelete) {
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
            weightProfile = profileA,
            equipment = equipment,
            defaultBarKg = defaultBarKg,
            onWeightKind = { w, kind, bar, eqId ->
                onChange(set.copy(weightKg = w, loadKind = kind, barKg = bar, equipmentId = eqId))
            },
            onReps = { r, extra -> onChange(set.copy(reps = r, extraReps = extra)) },
            imeActions = imeActions,
        )
        if (isSuperset) {
            Spacer(Modifier.height(4.dp))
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
                weightProfile = profileB,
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
    weightProfile: WeightMath.Profile,
    equipment: List<EquipmentPreset>,
    defaultBarKg: Double,
    onWeightKind: (Double, LoadKind, Double?, String?) -> Unit,
    onReps: (Int, Int?) -> Unit,
    imeActions: KeyboardActions,
) {
    var menu by remember { mutableStateOf(false) }
    val matched = equipment.find { it.id == equipmentId }
        ?: matchEquipment(equipment, loadKind, barKg, defaultBarKg)
    val useBasePlusPlates = WeightMath.usesBasePlusPlates(
        mode = weightProfile.mode,
        matched = matched,
        loadKind = loadKind,
        barKg = barKg,
    )
    // Bar or platform/carriage. TOTAL non-bar → exercise platformKg (else preset/0).
    val baseKg = WeightMath.resolveBaseKg(
        mode = weightProfile.mode,
        matched = matched,
        loadKind = loadKind,
        barKg = barKg,
        defaultBarKg = defaultBarKg,
        exercisePlatformKg = weightProfile.platformKg,
    )
    val platesPerSide = weightProfile.mode == WeightMode.TOTAL && useBasePlusPlates &&
        WeightMath.doublesPlatesForTotal(
            matched = matched,
            loadKind = loadKind,
            doubleForVolume = weightProfile.doubleForVolume,
        )
    val showPair = weightProfile.showPairMark || matched?.pair == true ||
        loadKind == LoadKind.PAIR_DUMBBELLS ||
        (platesPerSide && matched?.kind != EquipmentKind.BAR)
    val persistKind = when (matched?.kind) {
        EquipmentKind.BAR -> LoadKind.BAR
        EquipmentKind.OTHER -> when {
            showPair -> LoadKind.PAIR_DUMBBELLS
            weightProfile.mode == WeightMode.PER_SIDE -> LoadKind.SINGLE_DUMBBELL
            else -> LoadKind.MACHINE
        }
        null -> when {
            useBasePlusPlates && baseKg > 0.0 &&
                (loadKind == LoadKind.BAR || weightProfile.mode != WeightMode.TOTAL) -> LoadKind.BAR
            showPair -> LoadKind.PAIR_DUMBBELLS
            weightProfile.mode == WeightMode.PER_SIDE -> LoadKind.SINGLE_DUMBBELL
            else -> LoadKind.MACHINE
        }
    }
    // Persist platform/bar in barKg for TOTAL so totals round-trip; 0 for machines.
    val persistBaseKg: Double? =
        if (useBasePlusPlates && (weightProfile.mode == WeightMode.TOTAL || persistKind == LoadKind.BAR)) {
            baseKg
        } else {
            null
        }
    val typedKg = WeightMath.typedKgFromStored(
        storedWorkingKg = weightKg,
        baseKg = baseKg,
        useBasePlusPlates = useBasePlusPlates,
        platesPerSide = platesPerSide,
    )
    var weightText by remember(setId, side, platesPerSide, baseKg, matched?.id) {
        mutableStateOf(if (typedKg == 0.0) "" else Notation.formatKg(typedKg))
    }
    val liveTyped = weightText.replace(',', '.').toDoubleOrNull() ?: 0.0
    val liveTotal = WeightMath.storedWorkingKg(
        typedKg = liveTyped,
        baseKg = baseKg,
        useBasePlusPlates = useBasePlusPlates,
        platesPerSide = platesPerSide,
    )
    LaunchedEffect(setId, side, useBasePlusPlates, baseKg, weightKg, matched?.id, persistKind) {
        if (useBasePlusPlates && baseKg > 0.0 && weightKg < baseKg) {
            onWeightKind(baseKg, persistKind, persistBaseKg, matched?.id)
        }
    }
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
            CompactOutlinedTextField(
                value = weightText,
                onValueChange = { raw ->
                    val text = raw.replace(',', '.')
                    weightText = text
                    val p = text.toDoubleOrNull() ?: 0.0
                    val stored = WeightMath.storedWorkingKg(
                        typedKg = p,
                        baseKg = baseKg,
                        useBasePlusPlates = useBasePlusPlates,
                        platesPerSide = platesPerSide,
                    )
                    onWeightKind(stored, persistKind, persistBaseKg, matched?.id)
                },
                label = {
                    FieldLabel(
                        WeightMath.platesFieldLabel(
                            platesPerSide = platesPerSide,
                            useBasePlusPlates = useBasePlusPlates,
                        ),
                    )
                },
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
            if (useBasePlusPlates) {
                Spacer(Modifier.width(8.dp))
                Text(
                    "итого ${Notation.formatKg(liveTotal)}кг",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary,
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
            if (showPair && (platesPerSide || !useBasePlusPlates)) {
                Text(
                    "×2",
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    softWrap = false,
                )
                Spacer(Modifier.width(8.dp))
            }
            FilterChip(
                selected = matched != null || (useBasePlusPlates && matched == null),
                onClick = { menu = true },
                label = {
                    Text(
                        when {
                            matched != null -> matched.chipLabel()
                            weightProfile.mode == WeightMode.TOTAL && useBasePlusPlates ->
                                "платформа ${Notation.formatKg(baseKg)}кг"
                            useBasePlusPlates ->
                                "Гриф ${Notation.formatKg(baseKg)}кг"
                            else -> "снаряд"
                        },
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
            )
            EquipmentCategoryDropdown(
                expanded = menu,
                onDismissRequest = { menu = false },
                equipment = equipment,
                preferredKind = matched?.kind,
                onPick = { item ->
                    if (item.kind == EquipmentKind.BAR) {
                        val total = WeightMath.storedWorkingKg(
                            typedKg = liveTyped,
                            baseKg = item.kg,
                            useBasePlusPlates = true,
                            platesPerSide = true, // BAR always plates-per-side
                        )
                        onWeightKind(total, LoadKind.BAR, item.kg, item.id)
                    } else {
                        val kind = when {
                            item.pair || weightProfile.showPairMark -> LoadKind.PAIR_DUMBBELLS
                            weightProfile.mode == WeightMode.PER_SIDE -> LoadKind.SINGLE_DUMBBELL
                            else -> LoadKind.MACHINE
                        }
                        if (weightProfile.mode == WeightMode.TOTAL) {
                            // Prefer exercise platform; else preset kg (default 0).
                            val platform = WeightMath.totalNonBarPlatformKg(
                                exercisePlatformKg = weightProfile.platformKg,
                                fallbackKg = item.kg,
                            )
                            val doublePlates = WeightMath.doublesPlatesForTotal(
                                matched = item,
                                loadKind = kind,
                                doubleForVolume = weightProfile.doubleForVolume,
                            )
                            val total = WeightMath.storedWorkingKg(
                                typedKg = liveTyped,
                                baseKg = platform,
                                useBasePlusPlates = true,
                                platesPerSide = doublePlates,
                            )
                            onWeightKind(total, kind, platform, item.id)
                        } else {
                            onWeightKind(liveTyped, kind, null, item.id)
                        }
                    }
                    menu = false
                },
            )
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

private fun resolveWeightProfile(
    catalog: List<ProgressExercise>,
    equipment: List<EquipmentPreset>,
    exerciseId: String?,
    partName: String?,
): WeightMath.Profile {
    fun profileFor(item: ProgressExercise): WeightMath.Profile {
        val preset = item.defaultEquipmentId?.let { id -> equipment.find { it.id == id } }
        return WeightMath.profileFor(
            weightMode = item.weightMode,
            doubleForVolume = item.doubleForVolume,
            defaultEquipment = preset,
            platformKg = item.platformKg,
        )
    }
    exerciseId
        ?.let { id -> catalog.find { it.id == id } }
        ?.let { return profileFor(it) }
    val name = partName?.trim()?.takeIf { it.isNotEmpty() } ?: return WeightMath.Profile.DEFAULT
    val match = catalog.find { it.name.equals(name, ignoreCase = true) }
        ?: return WeightMath.Profile.DEFAULT
    return profileFor(match)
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
    CompactOutlinedTextField(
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
                // AlertDialog clips unbounded Column content — cap height and scroll.
                val newestFirst = remember(lines) { lines.asReversed() }
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 420.dp),
                ) {
                    items(
                        items = newestFirst,
                        key = { it.workoutExerciseId },
                    ) { line ->
                        Text(
                            "${line.dateLabel}${if (line.isToday) " · сегодня" else ""}",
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
