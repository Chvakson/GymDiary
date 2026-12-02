package ru.arifhusnain.gymdiary.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import ru.arifhusnain.gymdiary.domain.Dates
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExportPeriodDialog(
    onDismiss: () -> Unit,
    onExport: (fromDay: Long, toDay: Long) -> Unit,
) {
    val today = Dates.todayEpochDay()
    var fromDay by remember {
        mutableStateOf(LocalDate.ofEpochDay(today).withDayOfMonth(1).toEpochDay())
    }
    var toDay by remember { mutableStateOf(today) }
    var picking by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Выгрузить в Excel") },
        text = {
            Column {
                Text(
                    "Выбери период тренировок",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(8.dp))
                TextButton(onClick = { picking = "from" }) {
                    Text("С ${Dates.format(fromDay)}")
                }
                TextButton(onClick = { picking = "to" }) {
                    Text("По ${Dates.format(toDay)}")
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onExport(fromDay, toDay) }) { Text("Выгрузить") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Отмена") }
        },
    )

    picking?.let { which ->
        val initial = if (which == "from") fromDay else toDay
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = epochDayToUtcMillis(initial),
        )
        DatePickerDialog(
            onDismissRequest = { picking = null },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { millis ->
                            val day = utcMillisToEpochDay(millis)
                            if (which == "from") fromDay = day else toDay = day
                        }
                        picking = null
                    },
                ) { Text("ОК") }
            },
            dismissButton = {
                TextButton(onClick = { picking = null }) { Text("Отмена") }
            },
        ) {
            DatePicker(state = pickerState)
        }
    }
}

private fun epochDayToUtcMillis(epochDay: Long): Long =
    Instant.ofEpochMilli(epochDay * 86_400_000)
        .atZone(ZoneId.of("UTC"))
        .toInstant()
        .toEpochMilli()

private fun utcMillisToEpochDay(millis: Long): Long =
    Instant.ofEpochMilli(millis)
        .atZone(ZoneId.of("UTC"))
        .toLocalDate()
        .toEpochDay()
