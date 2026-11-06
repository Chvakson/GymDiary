package ru.arifhusnain.gymdiary.ui.reorder

import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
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
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex

/**
 * Vertical list with a modern drag-handle reorder:
 * long-press the ≡ handle, then drag the block past neighbors.
 *
 * [onMove] must update [items] synchronously (local / VM state) so the next
 * drag sample sees the new order under the finger.
 */
@Composable
fun <T> DragReorderColumn(
    items: List<T>,
    keyOf: (T) -> String,
    onMove: (fromIndex: Int, toIndex: Int) -> Unit,
    modifier: Modifier = Modifier,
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
    // Latest list for the active pointerInput coroutine (must not restart mid-drag).
    val itemsRef = remember { mutableStateOf(items) }
    itemsRef.value = items

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(scroll),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        items.forEachIndexed { index, item ->
            val key = keyOf(item)
            val isDragging = key == draggingKey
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
                        heights[key] = coords.size.height.toFloat()
                    },
            ) {
                itemContent(item, index, isDragging) {
                    IconButton(
                        onClick = {},
                        modifier = Modifier.pointerInput(key) {
                            detectDragGesturesAfterLongPress(
                                onDragStart = {
                                    draggingKey = key
                                    dragOffsetY = 0f
                                },
                                onDragEnd = {
                                    draggingKey = null
                                    dragOffsetY = 0f
                                },
                                onDragCancel = {
                                    draggingKey = null
                                    dragOffsetY = 0f
                                },
                                onDrag = { change, dragAmount ->
                                    change.consume()
                                    val current = itemsRef.value
                                    val from = current.indexOfFirst { keyOf(it) == key }
                                    if (from < 0) return@detectDragGesturesAfterLongPress
                                    dragOffsetY += dragAmount.y
                                    val neighbor = when {
                                        dragOffsetY > 0f && from < current.lastIndex -> from + 1
                                        dragOffsetY < 0f && from > 0 -> from - 1
                                        else -> return@detectDragGesturesAfterLongPress
                                    }
                                    val neighborKey = keyOf(current[neighbor])
                                    val neighborH = heights[neighborKey]
                                        ?: heights[key]
                                        ?: return@detectDragGesturesAfterLongPress
                                    if (kotlin.math.abs(dragOffsetY) > neighborH * 0.55f) {
                                        val signed = if (neighbor > from) neighborH else -neighborH
                                        dragOffsetY -= signed
                                        onMove(from, neighbor)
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
