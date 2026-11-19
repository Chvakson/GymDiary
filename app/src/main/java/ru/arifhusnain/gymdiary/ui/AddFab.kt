package ru.arifhusnain.gymdiary.ui

import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material3.FabPosition
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/** Shared Scaffold FAB slot for diary lists (Упражнения / Тренировки / Шаблоны). */
val AddFabPosition = FabPosition.End

@Composable
fun AddFab(
    onClick: () -> Unit,
    contentDescription: String,
    modifier: Modifier = Modifier,
) {
    FloatingActionButton(
        onClick = onClick,
        shape = CircleShape,
        modifier = modifier.size(56.dp),
    ) {
        Icon(Icons.Outlined.Add, contentDescription = contentDescription)
    }
}
