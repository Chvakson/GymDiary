package ru.arifhusnain.gymdiary.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import ru.arifhusnain.gymdiary.data.model.EquipmentKind
import ru.arifhusnain.gymdiary.data.model.EquipmentPreset

/** Remembers last equipment category across set + exercise default pickers. */
object EquipmentCategoryMemory {
    @Volatile
    var lastKind: EquipmentKind = EquipmentKind.BAR
}

/**
 * Equipment dropdown with top filter buttons «Гриф» / «Остальное».
 * Shows only the active category’s items. Defaults to [preferredKind], else last used, else Гриф.
 */
@Composable
fun EquipmentCategoryDropdown(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    equipment: List<EquipmentPreset>,
    preferredKind: EquipmentKind? = null,
    leadingContent: @Composable ColumnScope.() -> Unit = {},
    onPick: (EquipmentPreset) -> Unit,
) {
    val bars = remember(equipment) { equipment.filter { it.kind == EquipmentKind.BAR } }
    val others = remember(equipment) { equipment.filter { it.kind == EquipmentKind.OTHER } }
    var category by remember { mutableStateOf(EquipmentCategoryMemory.lastKind) }

    LaunchedEffect(expanded, preferredKind, equipment) {
        if (!expanded) return@LaunchedEffect
        category = resolveEquipmentCategory(
            preferred = preferredKind,
            last = EquipmentCategoryMemory.lastKind,
            hasBars = bars.isNotEmpty(),
            hasOthers = others.isNotEmpty(),
        )
    }

    DropdownMenu(expanded = expanded, onDismissRequest = onDismissRequest) {
        leadingContent()
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            FilterChip(
                selected = category == EquipmentKind.BAR,
                onClick = {
                    category = EquipmentKind.BAR
                    EquipmentCategoryMemory.lastKind = EquipmentKind.BAR
                },
                enabled = bars.isNotEmpty(),
                label = { Text("Гриф", maxLines = 1, softWrap = false) },
            )
            FilterChip(
                selected = category == EquipmentKind.OTHER,
                onClick = {
                    category = EquipmentKind.OTHER
                    EquipmentCategoryMemory.lastKind = EquipmentKind.OTHER
                },
                enabled = others.isNotEmpty(),
                label = { Text("Остальное", maxLines = 1, softWrap = false) },
            )
        }
        val visible = if (category == EquipmentKind.BAR) bars else others
        if (visible.isEmpty()) {
            DropdownMenuItem(
                text = {
                    Text(
                        "Нет снарядов",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                },
                onClick = {},
                enabled = false,
            )
        } else {
            visible.forEach { item ->
                DropdownMenuItem(
                    text = {
                        Text(
                            item.chipLabel(),
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                    onClick = {
                        EquipmentCategoryMemory.lastKind = item.kind
                        onPick(item)
                    },
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 2.dp),
                )
            }
        }
    }
}

internal fun resolveEquipmentCategory(
    preferred: EquipmentKind?,
    last: EquipmentKind,
    hasBars: Boolean,
    hasOthers: Boolean,
): EquipmentKind {
    fun usable(kind: EquipmentKind): Boolean = when (kind) {
        EquipmentKind.BAR -> hasBars
        EquipmentKind.OTHER -> hasOthers
    }
    if (preferred != null && usable(preferred)) return preferred
    if (usable(last)) return last
    if (hasBars) return EquipmentKind.BAR
    if (hasOthers) return EquipmentKind.OTHER
    return EquipmentKind.BAR
}
