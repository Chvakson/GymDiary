package ru.arifhusnain.gymdiary.ui

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue

@Composable
fun AppOverflowMenu(
    onTemplates: () -> Unit,
    onProgress: () -> Unit,
    onSettings: () -> Unit,
    onExportExcel: (() -> Unit)? = null,
) {
    var open by remember { mutableStateOf(false) }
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
        if (onExportExcel != null) {
            DropdownMenuItem(
                text = { Text("Выгрузить в Excel") },
                onClick = {
                    open = false
                    onExportExcel()
                },
            )
        }
    }
}
