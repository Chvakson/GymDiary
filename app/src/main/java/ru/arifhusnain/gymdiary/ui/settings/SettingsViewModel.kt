package ru.arifhusnain.gymdiary.ui.settings

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import ru.arifhusnain.gymdiary.data.model.EquipmentKind
import ru.arifhusnain.gymdiary.data.model.EquipmentPreset
import ru.arifhusnain.gymdiary.data.model.ThemeMode
import ru.arifhusnain.gymdiary.data.settings.SettingsStore

class SettingsViewModel(
    private val settings: SettingsStore,
) : ViewModel() {
    private val _drafts = MutableStateFlow(settings.equipment.value)
    val drafts = _drafts.asStateFlow()

    private val _defaultId = MutableStateFlow(settings.defaultBarId.value)
    val defaultId = _defaultId.asStateFlow()

    val themeMode = settings.themeMode
    val restAlertEnabled = settings.restAlertEnabled

    private val _saved = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val saved = _saved.asSharedFlow()

    fun reloadFromStore() {
        _drafts.value = settings.equipment.value
        _defaultId.value = settings.defaultBarId.value
    }

    fun setThemeMode(mode: ThemeMode) {
        settings.setThemeMode(mode)
    }

    fun setRestAlertEnabled(enabled: Boolean) {
        settings.setRestAlertEnabled(enabled)
    }

    fun setDefault(id: String) {
        if (_drafts.value.none { it.id == id && it.kind == EquipmentKind.BAR }) return
        _defaultId.value = id
    }

    fun updateDraft(item: EquipmentPreset) {
        _drafts.value = _drafts.value.map { if (it.id == item.id) item else it }
    }

    fun addBar() {
        val item = SettingsStore.newBar()
        _drafts.value = _drafts.value + item
        if (_drafts.value.none { it.kind == EquipmentKind.BAR && it.id == _defaultId.value }) {
            _defaultId.value = item.id
        }
    }

    fun addOther() {
        _drafts.value = _drafts.value + SettingsStore.newOther()
    }

    fun remove(id: String) {
        val target = _drafts.value.find { it.id == id } ?: return
        val bars = _drafts.value.filter { it.kind == EquipmentKind.BAR }
        if (target.kind == EquipmentKind.BAR && bars.size <= 1) return
        val next = _drafts.value.filter { it.id != id }
        if (next.isEmpty()) return
        _drafts.value = next
        if (_defaultId.value == id) {
            _defaultId.value = next.first { it.kind == EquipmentKind.BAR }.id
        }
    }

    fun save() {
        settings.persistEquipment(_drafts.value, _defaultId.value)
        _drafts.value = settings.equipment.value
        _defaultId.value = settings.defaultBarId.value
        _saved.tryEmit(Unit)
    }
}
