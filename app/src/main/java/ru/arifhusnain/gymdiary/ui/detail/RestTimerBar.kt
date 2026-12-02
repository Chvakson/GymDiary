package ru.arifhusnain.gymdiary.ui.detail

import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import ru.arifhusnain.gymdiary.ui.CompactOutlinedTextField

@Composable
fun RestTimerBar(
    state: RestTimerUiState,
    alertEnabled: Boolean,
    onToggleCollapsed: () -> Unit,
    onPauseResume: () -> Unit,
    onAdjustSec: (Int) -> Unit,
    onStop: () -> Unit,
    onPickDurationSec: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (!state.active) return

    var customOpen by remember { mutableStateOf(false) }
    var customText by remember { mutableStateOf(state.durationSec.toString()) }
    val context = LocalContext.current

    LaunchedEffect(state.finishedPulse) {
        if (state.finishedPulse == 0L || !alertEnabled) return@LaunchedEffect
        runCatching {
            val tone = ToneGenerator(AudioManager.STREAM_NOTIFICATION, 80)
            tone.startTone(ToneGenerator.TONE_PROP_ACK, 200)
            kotlinx.coroutines.delay(220)
            tone.release()
        }
        runCatching {
            val vibrator = if (Build.VERSION.SDK_INT >= 31) {
                context.getSystemService(VibratorManager::class.java)?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Vibrator::class.java)
            }
            if (vibrator == null || !vibrator.hasVibrator()) return@runCatching
            if (Build.VERSION.SDK_INT >= 26) {
                vibrator.vibrate(
                    VibrationEffect.createOneShot(220, VibrationEffect.DEFAULT_AMPLITUDE),
                )
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(220)
            }
        }
    }

    if (state.collapsed) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.secondaryContainer,
            tonalElevation = 3.dp,
            shadowElevation = 4.dp,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = modifier
                .padding(12.dp)
                .clickable(onClick = onToggleCollapsed),
        ) {
            Text(
                "отдых ${formatRest(state.remainingMs)}",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            )
        }
        return
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 4.dp,
        shadowElevation = 6.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp),
    ) {
        Column(Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggleCollapsed),
            ) {
                Text(
                    formatRest(state.remainingMs),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = onPauseResume) {
                    if (state.running) {
                        Icon(Icons.Outlined.Pause, contentDescription = "Пауза")
                    } else {
                        Icon(Icons.Outlined.PlayArrow, contentDescription = "Продолжить")
                    }
                }
                IconButton(onClick = { onAdjustSec(-15) }) {
                    Icon(Icons.Outlined.Remove, contentDescription = "−15 сек")
                }
                Text("15", style = MaterialTheme.typography.labelMedium)
                IconButton(onClick = { onAdjustSec(15) }) {
                    Icon(Icons.Outlined.Add, contentDescription = "+15 сек")
                }
                IconButton(onClick = onStop) {
                    Icon(Icons.Outlined.Close, contentDescription = "Стоп")
                }
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                listOf(60, 90, 120).forEach { sec ->
                    FilterChip(
                        selected = state.durationSec == sec,
                        onClick = { onPickDurationSec(sec) },
                        label = { Text("${sec}с", maxLines = 1, softWrap = false) },
                    )
                }
                FilterChip(
                    selected = state.durationSec !in listOf(60, 90, 120),
                    onClick = {
                        customText = state.durationSec.toString()
                        customOpen = true
                    },
                    label = { Text("своё", maxLines = 1, softWrap = false) },
                )
                Spacer(Modifier.weight(1f))
                Text(
                    "свернуть",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.clickable(onClick = onToggleCollapsed),
                )
            }
        }
    }

    if (customOpen) {
        AlertDialog(
            onDismissRequest = { customOpen = false },
            title = { Text("Отдых, сек") },
            text = {
                CompactOutlinedTextField(
                    value = customText,
                    onValueChange = { customText = it.filter { ch -> ch.isDigit() }.take(4) },
                    label = { Text("секунды") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        customText.toIntOrNull()?.let { onPickDurationSec(it) }
                        customOpen = false
                    },
                ) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { customOpen = false }) { Text("Отмена") }
            },
        )
    }
}

fun formatRest(ms: Long): String {
    val totalSec = ((ms + 999L) / 1000L).coerceAtLeast(0L)
    val m = totalSec / 60L
    val s = totalSec % 60L
    return "%d:%02d".format(m, s)
}
