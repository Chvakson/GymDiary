package ru.arifhusnain.gymdiary.ui

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import ru.arifhusnain.gymdiary.data.backup.BackupImportMode
import ru.arifhusnain.gymdiary.data.backup.BackupKind
import ru.arifhusnain.gymdiary.data.backup.BackupShare
import ru.arifhusnain.gymdiary.data.backup.GymBackupJson
import ru.arifhusnain.gymdiary.data.repository.GymRepository
import ru.arifhusnain.gymdiary.data.settings.SettingsStore

class BackupController(
    private val repository: GymRepository,
    private val settings: SettingsStore,
) {
    suspend fun exportWorkoutsJson(): String =
        repository.exportWorkoutsBackupJson(settings.snapshot())

    suspend fun exportTemplatesJson(): String =
        repository.exportTemplatesBackupJson()

    suspend fun importWorkoutsJson(raw: String, mode: BackupImportMode) {
        val restored = repository.importWorkoutsBackupJson(raw, mode)
        settings.restore(restored)
    }

    suspend fun importTemplatesJson(raw: String, mode: BackupImportMode) {
        repository.importTemplatesBackupJson(raw, mode)
    }
}

@Composable
fun rememberBackupController(
    repository: GymRepository,
    settings: SettingsStore,
): BackupController = remember(repository, settings) {
    BackupController(repository, settings)
}

private data class PendingImport(
    val uri: Uri,
    val kind: BackupKind,
)

@Composable
fun BackupMenuHost(
    controller: BackupController,
    snackbarHostState: SnackbarHostState,
    onImported: (() -> Unit)? = null,
    content: @Composable (
        onExportWorkouts: () -> Unit,
        onImportWorkouts: () -> Unit,
        onExportTemplates: () -> Unit,
        onImportTemplates: () -> Unit,
    ) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var pending by remember { mutableStateOf<PendingImport?>(null) }
    var pickKind by remember { mutableStateOf<BackupKind?>(null) }

    val picker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri ->
        val kind = pickKind
        pickKind = null
        if (uri != null && kind != null) {
            pending = PendingImport(uri, kind)
        }
    }

    content(
        {
            scope.launch {
                runCatching {
                    val json = controller.exportWorkoutsJson()
                    BackupShare.writeAndShare(
                        context,
                        json,
                        filePrefix = "gymdiary-workouts",
                        chooserTitle = "Выгрузить тренировки",
                    )
                }.onFailure {
                    snackbarHostState.showSnackbar(
                        "Не удалось выгрузить: ${it.message ?: "ошибка"}",
                    )
                }
            }
        },
        {
            pickKind = BackupKind.WORKOUTS
            picker.launch(arrayOf("application/json", "text/*", "*/*"))
        },
        {
            scope.launch {
                runCatching {
                    val json = controller.exportTemplatesJson()
                    BackupShare.writeAndShare(
                        context,
                        json,
                        filePrefix = "gymdiary-templates",
                        chooserTitle = "Выгрузить шаблоны",
                    )
                }.onFailure {
                    snackbarHostState.showSnackbar(
                        "Не удалось выгрузить: ${it.message ?: "ошибка"}",
                    )
                }
            }
        },
        {
            pickKind = BackupKind.TEMPLATES
            picker.launch(arrayOf("application/json", "text/*", "*/*"))
        },
    )

    pending?.let { target ->
        val title = when (target.kind) {
            BackupKind.WORKOUTS -> "Импорт тренировок"
            BackupKind.TEMPLATES -> "Импорт шаблонов"
        }
        val body = when (target.kind) {
            BackupKind.WORKOUTS ->
                "«Заменить» удалит текущие тренировки и подходы, затем загрузит файл " +
                    "(снаряжение тоже из бэкапа). Шаблоны не трогает. " +
                    "«Объединить» перезапишет совпадающие id. Без подтверждения ничего не стирается."
            BackupKind.TEMPLATES ->
                "«Заменить» удалит текущие шаблоны и их состав, затем загрузит файл. " +
                    "Тренировки и снаряжение не трогает. «Объединить» перезапишет совпадающие id. " +
                    "Без подтверждения ничего не стирается."
        }
        AlertDialog(
            onDismissRequest = { pending = null },
            title = { Text(title) },
            text = { Text(body) },
            confirmButton = {
                TextButton(
                    onClick = {
                        val job = target
                        pending = null
                        scope.launch {
                            runCatching {
                                val raw = BackupShare.readUri(context, job.uri)
                                when (job.kind) {
                                    BackupKind.WORKOUTS -> {
                                        if (GymBackupJson.detectKind(raw) != BackupKind.WORKOUTS) {
                                            error("Это не файл тренировок")
                                        }
                                        controller.importWorkoutsJson(raw, BackupImportMode.REPLACE)
                                    }
                                    BackupKind.TEMPLATES -> {
                                        if (GymBackupJson.detectKind(raw) != BackupKind.TEMPLATES) {
                                            error("Это не файл шаблонов")
                                        }
                                        controller.importTemplatesJson(raw, BackupImportMode.REPLACE)
                                    }
                                }
                            }.onSuccess {
                                onImported?.invoke()
                                snackbarHostState.showSnackbar(
                                    when (job.kind) {
                                        BackupKind.WORKOUTS -> "Тренировки заменены"
                                        BackupKind.TEMPLATES -> "Шаблоны заменены"
                                    },
                                )
                            }.onFailure {
                                snackbarHostState.showSnackbar(
                                    "Импорт не удался: ${it.message ?: "ошибка"}",
                                )
                            }
                        }
                    },
                ) { Text("Заменить") }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    TextButton(
                        onClick = {
                            val job = target
                            pending = null
                            scope.launch {
                                runCatching {
                                    val raw = BackupShare.readUri(context, job.uri)
                                    when (job.kind) {
                                        BackupKind.WORKOUTS -> {
                                            if (GymBackupJson.detectKind(raw) != BackupKind.WORKOUTS) {
                                                error("Это не файл тренировок")
                                            }
                                            controller.importWorkoutsJson(raw, BackupImportMode.MERGE)
                                        }
                                        BackupKind.TEMPLATES -> {
                                            if (GymBackupJson.detectKind(raw) != BackupKind.TEMPLATES) {
                                                error("Это не файл шаблонов")
                                            }
                                            controller.importTemplatesJson(raw, BackupImportMode.MERGE)
                                        }
                                    }
                                }.onSuccess {
                                    onImported?.invoke()
                                    snackbarHostState.showSnackbar(
                                        when (job.kind) {
                                            BackupKind.WORKOUTS -> "Тренировки объединены"
                                            BackupKind.TEMPLATES -> "Шаблоны объединены"
                                        },
                                    )
                                }.onFailure {
                                    snackbarHostState.showSnackbar(
                                        "Импорт не удался: ${it.message ?: "ошибка"}",
                                    )
                                }
                            }
                        },
                    ) { Text("Объединить") }
                    TextButton(onClick = { pending = null }) { Text("Отмена") }
                }
            },
        )
    }
}
