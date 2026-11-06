package ru.arifhusnain.gymdiary.ui.reorder

import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import kotlin.math.abs

/**
 * Edit-mode list: ≡ handle is press-and-drag (no second long-press).
 * Enter this mode by long-pressing a block in the normal list.
 *
 * [onMove] must update [items] synchronously (local / VM state).
 */
@Composable
fun <T> DragReorderColumn(
    items: List<T>,
    keyOf: (T) -> String,
    onMove: (fromIndex: Int, toIndex: Int) -> Unit,
    modifier: Modifier = Modifier,
    onDraggingChange: (Boolean) -> Unit = {},
    itemContent: @Composable (
        item: T,
        index: Int,
        isDragging: Boolean,
        dragHandle: @Composable () -> Unit,
    ) -> Unit,
) {
    var draggingKey by remember { mutableStateOf<String?>(null) }
    var dragOffsetY by remember { mutableFloatStateOf(0f) }
    val heights = remember { mutableMapOf<String, Float>() }
    val scroll = rememberScrollState()
    val spacingPx = with(LocalDensity.current) { 12.dp.toPx() }
    val onDraggingChangeState = rememberUpdatedState(onDraggingChange)
    val onMoveState = rememberUpdatedState(onMove)
    val itemsRef = remember { mutableStateOf(items) }
    if (draggingKey == null) {
        itemsRef.value = items
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(scroll),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        items.forEachIndexed { index, item ->
            val itemKey = keyOf(item)
            key(itemKey) {
                val isDragging = itemKey == draggingKey
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .zIndex(if (isDragging) 1f else 0f)
                        .graphicsLayer {
                            translationY = if (isDragging) dragOffsetY else 0f
                            shadowElevation = if (isDragging) 12f else 0f
                            alpha = if (isDragging) 0.96f else 1f
                        }
                        .onGloballyPositioned { coords ->
                            heights[itemKey] = coords.size.height.toFloat()
                        },
                ) {
                    itemContent(item, index, isDragging) {
                        IconButton(
                            onClick = {},
                            modifier = Modifier.pointerInput(itemKey) {
                                detectDragGestures(
                                    onDragStart = {
                                        draggingKey = itemKey
                                        onDraggingChangeState.value(true)
                                        dragOffsetY = 0f
                                    },
                                    onDragEnd = {
                                        draggingKey = null
                                        onDraggingChangeState.value(false)
                                        dragOffsetY = 0f
                                    },
                                    onDragCancel = {
                                        draggingKey = null
                                        onDraggingChangeState.value(false)
                                        dragOffsetY = 0f
                                    },
                                    onDrag = { change, dragAmount ->
                                        change.consume()
                                        dragOffsetY += dragAmount.y
                                        while (true) {
                                            val current = itemsRef.value
                                            val from = current.indexOfFirst { keyOf(it) == itemKey }
                                            if (from < 0) break
                                            val neighbor = when {
                                                dragOffsetY > 0f && from < current.lastIndex -> from + 1
                                                dragOffsetY < 0f && from > 0 -> from - 1
                                                else -> break
                                            }
                                            val neighborKey = keyOf(current[neighbor])
                                            val step = (heights[neighborKey] ?: heights[itemKey] ?: break) +
                                                spacingPx
                                            if (abs(dragOffsetY) <= step * 0.55f) break
                                            dragOffsetY -= if (neighbor > from) step else -step
                                            val next = current.toMutableList()
                                            val moved = next.removeAt(from)
                                            next.add(neighbor, moved)
                                            itemsRef.value = next
                                            onMoveState.value(from, neighbor)
                                        }
                                    },
                                )
                            },
                        ) {
                            Icon(
                                Icons.Rounded.DragHandle,
                                contentDescription = "Перетащить",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }
}
