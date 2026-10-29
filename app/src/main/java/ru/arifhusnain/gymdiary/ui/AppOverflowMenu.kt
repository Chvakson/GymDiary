package ru.arifhusnain.gymdiary.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier

@Composable
fun AppOverflowMenu(
    onTemplates: () -> Unit,
    onProgress: () -> Unit,
    onSettings: () -> Unit,
    onExportExcel: (() -> Unit)? = null,
    onExportWorkouts: (() -> Unit)? = null,
    onImportWorkouts: (() -> Unit)? = null,
    onExportTemplates: (() -> Unit)? = null,
    onImportTemplates: (() -> Unit)? = null,
) {
    var open by remember { mutableStateOf(false) }
    var showExportSheet by remember { mutableStateOf(false) }
    var showImportSheet by remember { mutableStateOf(false) }
    val hasExport =
        onExportExcel != null || onExportWorkouts != null || onExportTemplates != null
    val hasImport = onImportWorkouts != null || onImportTemplates != null

    IconButton(onClick = { open = true }) {
        Icon(Icons.Outlined.MoreVert, contentDescription = "Меню")
    }
    DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
        DropdownMenuItem(
            text = { Text("Шаблоны") },
            onClick = {
                open = false
                onTemplates()
            },
        )
        DropdownMenuItem(
            text = { Text("Прогресс") },
            onClick = {
                open = false
                onProgress()
            },
        )
        DropdownMenuItem(
            text = { Text("Настройки") },
            onClick = {
                open = false
                onSettings()
            },
        )
        if (hasExport) {
            DropdownMenuItem(
                text = { Text("Выгрузка данных") },
                onClick = {
                    open = false
                    showExportSheet = true
                },
            )
        }
        if (hasImport) {
            DropdownMenuItem(
                text = { Text("Импорт данных") },
                onClick = {
                    open = false
                    showImportSheet = true
                },
            )
        }
    }

    if (showExportSheet) {
        AlertDialog(
            onDismissRequest = { showExportSheet = false },
            title = { Text("Выгрузка данных") },
            text = {
                Column {
                    if (onExportExcel != null) {
                        TextButton(
                            onClick = {
                                showExportSheet = false
                                onExportExcel()
                            },
                            modifier = Modifier.fillMaxWidth(),
                        ) { Text("Excel (тренировки за период)") }
                    }
                    if (onExportWorkouts != null) {
                        TextButton(
                            onClick = {
                                showExportSheet = false
                                onExportWorkouts()
                            },
                            modifier = Modifier.fillMaxWidth(),
                        ) { Text("Бэкап тренировок") }
                    }
                    if (onExportTemplates != null) {
                        TextButton(
                            onClick = {
                                showExportSheet = false
                                onExportTemplates()
                            },
                            modifier = Modifier.fillMaxWidth(),
                        ) { Text("Бэкап шаблонов") }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showExportSheet = false }) { Text("Отмена") }
            },
        )
    }

    if (showImportSheet) {
        AlertDialog(
            onDismissRequest = { showImportSheet = false },
            title = { Text("Импорт данных") },
            text = {
                Column {
                    if (onImportWorkouts != null) {
                        TextButton(
                            onClick = {
                                showImportSheet = false
                                onImportWorkouts()
                            },
                            modifier = Modifier.fillMaxWidth(),
                        ) { Text("Тренировки") }
                    }
                    if (onImportTemplates != null) {
                        TextButton(
                            onClick = {
                                showImportSheet = false
                                onImportTemplates()
                            },
                            modifier = Modifier.fillMaxWidth(),
                        ) { Text("Шаблоны") }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showImportSheet = false }) { Text("Отмена") }
            },
        )
    }
}
