package ru.arifhusnain.gymdiary.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusManager
import androidx.compose.ui.focus.onFocusEvent
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.changedToUp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.SoftwareKeyboardController
import kotlinx.coroutines.launch

fun hideIme(focusManager: FocusManager, keyboard: SoftwareKeyboardController?) {
    focusManager.clearFocus()
    keyboard?.hide()
}

@Composable
fun Modifier.hideImeOnUserScroll(): Modifier {
    val focusManager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    return pointerInput(focusManager, keyboard) {
        val slop = viewConfiguration.touchSlop
        awaitEachGesture {
            awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            var distance = 0f
            var hidden = false
            while (true) {
                val event = awaitPointerEvent(PointerEventPass.Initial)
                val change = event.changes.firstOrNull() ?: break
                distance += (change.position - change.previousPosition).getDistance()
                if (!hidden && distance > slop) {
                    hidden = true
                    hideIme(focusManager, keyboard)
                }
                if (event.changes.all { it.changedToUp() || !it.pressed }) break
            }
        }
    }
}

fun Modifier.hideImeOnTapOutside(
    focusManager: FocusManager,
    keyboard: SoftwareKeyboardController?,
): Modifier = pointerInput(focusManager, keyboard) {
    val slop = viewConfiguration.touchSlop
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = true, pass = PointerEventPass.Final)
        var distance = 0f
        while (true) {
            val event = awaitPointerEvent(PointerEventPass.Final)
            val change = event.changes.firstOrNull { it.id == down.id } ?: break
            distance += (change.position - change.previousPosition).getDistance()
            if (change.changedToUp() || !change.pressed) {
                if (distance <= slop) hideIme(focusManager, keyboard)
                break
            }
        }
    }
}

@Composable
fun rememberHideImeActions(): KeyboardActions {
    val focusManager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    return remember(focusManager, keyboard) {
        KeyboardActions(
            onDone = { hideIme(focusManager, keyboard) },
            onNext = { hideIme(focusManager, keyboard) },
            onGo = { hideIme(focusManager, keyboard) },
            onSearch = { hideIme(focusManager, keyboard) },
            onSend = { hideIme(focusManager, keyboard) },
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun Modifier.bringIntoViewWhenFocused(): Modifier {
    val requester = remember { BringIntoViewRequester() }
    val scope = rememberCoroutineScope()
    return this
        .bringIntoViewRequester(requester)
        .onFocusEvent { state ->
            if (state.isFocused) {
                scope.launch { requester.bringIntoView() }
            }
        }
}
