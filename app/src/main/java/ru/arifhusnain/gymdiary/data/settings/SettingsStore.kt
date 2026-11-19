package ru.arifhusnain.gymdiary.data.settings

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import ru.arifhusnain.gymdiary.data.backup.SettingsBackup
import ru.arifhusnain.gymdiary.data.model.EquipmentKind
import ru.arifhusnain.gymdiary.data.model.EquipmentPreset
import ru.arifhusnain.gymdiary.data.model.ThemeMode
import java.util.UUID

class SettingsStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    private val _equipment = MutableStateFlow(readEquipment())
    val equipment: StateFlow<List<EquipmentPreset>> = _equipment.asStateFlow()

    private val _defaultBarId = MutableStateFlow(readDefaultBarId())
    val defaultBarId: StateFlow<String> = _defaultBarId.asStateFlow()

    private val _barWeightKg = MutableStateFlow(currentBar().kg)
    val barWeightKg: StateFlow<Double> = _barWeightKg.asStateFlow()

    private val _themeMode = MutableStateFlow(readThemeMode())
    val themeMode: StateFlow<ThemeMode> = _themeMode.asStateFlow()

    private val _restDurationSec = MutableStateFlow(readRestDurationSec())
    val restDurationSec: StateFlow<Int> = _restDurationSec.asStateFlow()

    private val _restAlertEnabled = MutableStateFlow(prefs.getBoolean(KEY_REST_ALERT, true))
    val restAlertEnabled: StateFlow<Boolean> = _restAlertEnabled.asStateFlow()

    fun setThemeMode(mode: ThemeMode) {
        prefs.edit().putString(KEY_THEME_MODE, mode.name).apply()
        _themeMode.value = mode
    }

    fun setRestDurationSec(sec: Int) {
        val next = sec.coerceIn(5, 60 * 30)
        prefs.edit().putInt(KEY_REST_DURATION_SEC, next).apply()
        _restDurationSec.value = next
    }

    fun setRestAlertEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_REST_ALERT, enabled).apply()
        _restAlertEnabled.value = enabled
    }

    /** Per-workout «Показать выполненные» filter. Default: hide completed (false). */
    fun showCompletedFor(workoutId: String): Boolean =
        prefs.getBoolean(showCompletedKey(workoutId), false)

    fun setShowCompleted(workoutId: String, show: Boolean) {
        prefs.edit().putBoolean(showCompletedKey(workoutId), show).apply()
    }

    private fun showCompletedKey(workoutId: String): String = "show_completed_$workoutId"

    /** Last exercise opened on Progress / stats. Survives reopen. */
    fun progressSelectedExerciseId(): String? =
        prefs.getString(KEY_PROGRESS_EXERCISE, null)?.takeIf { it.isNotBlank() }

    fun setProgressSelectedExerciseId(id: String?) {
        prefs.edit().putString(KEY_PROGRESS_EXERCISE, id?.takeIf { it.isNotBlank() }).apply()
    }

    fun currentBar(): EquipmentPreset {
        val list = _equipment.value
        val bars = list.filter { it.kind == EquipmentKind.BAR }
        return bars.find { it.id == _defaultBarId.value }
            ?: bars.firstOrNull()
            ?: list.first()
    }

    fun snapshot(): SettingsBackup = SettingsBackup(
        defaultBarId = _defaultBarId.value,
        equipment = _equipment.value,
    )

    fun restore(backup: SettingsBackup) {
        val list = backup.equipment.ifEmpty { defaultEquipment() }
        persistEquipment(list, backup.defaultBarId)
    }

    fun persistEquipment(list: List<EquipmentPreset>, defaultBarId: String) {
        val next = list
            .map {
                it.copy(
                    name = it.name.trim(),
                    kg = if (it.kind == EquipmentKind.BAR) it.kg.coerceAtLeast(0.0) else 0.0,
                    pair = it.kind == EquipmentKind.OTHER && it.pair,
                )
            }
            .ifEmpty { defaultEquipment() }
        saveEquipment(next)
        val bars = next.filter { it.kind == EquipmentKind.BAR }
        val resolved = bars.find { it.id == defaultBarId }?.id
            ?: bars.firstOrNull()?.id
            ?: next.first().id
        prefs.edit().putString(KEY_DEFAULT_BAR, resolved).apply()
        _defaultBarId.value = resolved
        _barWeightKg.value = next.first { it.id == resolved }.kg
        prefs.edit().putFloat(KEY_BAR_KG, _barWeightKg.value.toFloat()).apply()
    }

    private fun saveEquipment(list: List<EquipmentPreset>) {
        val encoded = list.joinToString("\n") {
            val kgPart = if (it.kind == EquipmentKind.BAR) it.kg.toString() else ""
            "${it.id}\t$kgPart\t${it.name}\t${it.kind.name}\t${if (it.pair) 1 else 0}"
        }
        prefs.edit().putString(KEY_BARS, encoded).apply()
        _equipment.value = list
    }

    private fun readEquipment(): List<EquipmentPreset> {
        val raw = prefs.getString(KEY_BARS, null)
        if (raw.isNullOrBlank()) {
            val old = prefs.getFloat(KEY_BAR_KG, DEFAULT_BAR_KG).toDouble()
            val seeded = defaultEquipment().toMutableList()
            if (old != 20.0 && seeded.none { it.kg == old && it.kind == EquipmentKind.BAR }) {
                seeded.add(0, EquipmentPreset("bar-custom", "Гриф", old, EquipmentKind.BAR))
            }
            return seeded
        }
        return raw.lineSequence().mapNotNull { line ->
            val p = line.split('\t')
            if (p.isEmpty() || p[0].isBlank()) return@mapNotNull null
            val kind = p.getOrNull(3)?.let { rawKind ->
                runCatching { EquipmentKind.valueOf(rawKind) }.getOrNull()
            } ?: EquipmentKind.BAR
            val kg = if (kind == EquipmentKind.OTHER) {
                0.0
            } else {
                p.getOrNull(1)?.toDoubleOrNull() ?: return@mapNotNull null
            }
            val pair = p.getOrNull(4) == "1"
            EquipmentPreset(
                id = p[0],
                name = p.getOrElse(2) { "" },
                kg = kg,
                kind = kind,
                pair = pair && kind == EquipmentKind.OTHER,
            )
        }.toList().ifEmpty { defaultEquipment() }
    }

    private fun readDefaultBarId(): String {
        val saved = prefs.getString(KEY_DEFAULT_BAR, null)
        val bars = _equipment.value.filter { it.kind == EquipmentKind.BAR }
        return bars.find { it.id == saved }?.id ?: bars.firstOrNull()?.id ?: _equipment.value.first().id
    }

    private fun readThemeMode(): ThemeMode {
        val raw = prefs.getString(KEY_THEME_MODE, null) ?: return ThemeMode.SYSTEM
        return runCatching { ThemeMode.valueOf(raw) }.getOrDefault(ThemeMode.SYSTEM)
    }

    private fun readRestDurationSec(): Int =
        prefs.getInt(KEY_REST_DURATION_SEC, DEFAULT_REST_DURATION_SEC).coerceIn(5, 60 * 30)

    companion object {
        const val DEFAULT_BAR_KG = 20f
        const val DEFAULT_REST_DURATION_SEC = 90
        private const val PREFS = "gymdiary_settings"
        private const val KEY_BAR_KG = "bar_weight_kg"
        private const val KEY_BARS = "bar_presets"
        private const val KEY_DEFAULT_BAR = "default_bar_id"
        private const val KEY_THEME_MODE = "theme_mode"
        private const val KEY_REST_DURATION_SEC = "rest_duration_sec"
        private const val KEY_REST_ALERT = "rest_alert_enabled"
        private const val KEY_PROGRESS_EXERCISE = "progress_selected_exercise_id"

        fun defaultEquipment(): List<EquipmentPreset> = listOf(
            EquipmentPreset("bar-20", "Гриф", 20.0, EquipmentKind.BAR),
            EquipmentPreset("bar-10", "Гриф", 10.0, EquipmentKind.BAR),
        )

        fun newBar(): EquipmentPreset =
            EquipmentPreset(UUID.randomUUID().toString(), "Гриф", 20.0, EquipmentKind.BAR)

        fun newOther(): EquipmentPreset =
            EquipmentPreset(UUID.randomUUID().toString(), "Гиря", 0.0, EquipmentKind.OTHER, pair = false)
    }
}
