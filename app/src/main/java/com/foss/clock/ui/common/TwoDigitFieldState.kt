package com.foss.clock.ui.common

import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue

/**
 * Compose state holder for 2-digit numeric time fields backed by [TwoDigitFieldLogic].
 *
 * Keeps [TextFieldValue] (including selection and IME composition) in synchronous snapshot state
 * so rapid edits and synchronous focus transitions (such as auto-advance triggering blur in the
 * same callback) never read a stale composable parameter.
 */
@Stable
class TwoDigitFieldState(
    initialValue: String
) {
    var textFieldValue by mutableStateOf(
        TextFieldValue(
            text = initialValue,
            selection = TextRange(initialValue.length)
        )
    )
        private set

    var isFocused by mutableStateOf(false)
        private set

    private var replaceOnNextDigit = false
    private var lastReportedValue = initialValue

    /**
     * Synchronizes state when the parent updates the field externally (e.g., step buttons or
     * 12h/24h toggle), while ignoring unchanged values during unrelated recompositions.
     */
    fun syncExternalValue(externalValue: String) {
        if (externalValue == lastReportedValue) return
        lastReportedValue = externalValue
        if (externalValue != textFieldValue.text) {
            textFieldValue = TextFieldValue(
                text = externalValue,
                selection = if (isFocused) {
                    TextRange(0, externalValue.length)
                } else {
                    TextRange(externalValue.length)
                }
            )
            if (isFocused) {
                replaceOnNextDigit = true
            }
        }
    }

    fun onValueChange(
        newTfv: TextFieldValue,
        maxValue: Int,
        onCommit: (String) -> Unit,
        onAutoAdvance: () -> Unit
    ) {
        val current = textFieldValue
        // Preserve selection/composition-only updates without modifying text or consuming replace mode.
        if (newTfv.text == current.text) {
            textFieldValue = newTfv
            return
        }

        val result = TwoDigitFieldLogic.processEdit(
            oldText = current.text,
            newRaw = newTfv.text,
            cursorPos = newTfv.selection.end,
            replaceOnNextDigit = replaceOnNextDigit,
            maxValue = maxValue,
            oldSelectionLength = current.selection.length
        )

        replaceOnNextDigit = result.replaceOnNextDigit

        val nextSelection = if (
            result.text == current.text &&
            result.replaceOnNextDigit &&
            !current.selection.collapsed
        ) {
            current.selection
        } else {
            TextRange(result.cursorOffset.coerceIn(0, result.text.length))
        }
        val nextComposition = if (result.text == newTfv.text) newTfv.composition else null

        textFieldValue = TextFieldValue(
            text = result.text,
            selection = nextSelection,
            composition = nextComposition
        )

        if (result.text != lastReportedValue) {
            lastReportedValue = result.text
            onCommit(result.text)
        }

        if (result.shouldAutoAdvance) {
            onAutoAdvance()
        }
    }

    fun onFocusChanged(
        focused: Boolean,
        minValue: Int,
        maxValue: Int,
        fallbackValue: Int,
        onCommit: (String) -> Unit
    ) {
        if (focused && !isFocused) {
            isFocused = true
            replaceOnNextDigit = true
            val currentText = textFieldValue.text
            textFieldValue = TextFieldValue(
                text = currentText,
                selection = TextRange(0, currentText.length)
            )
        } else if (!focused && isFocused) {
            isFocused = false
            replaceOnNextDigit = false
            // Read from textFieldValue rather than a potentially stale composable parameter.
            val formatted = TwoDigitFieldLogic.formatOnBlur(
                text = textFieldValue.text,
                minValue = minValue,
                maxValue = maxValue,
                fallbackValue = fallbackValue
            )
            textFieldValue = TextFieldValue(
                text = formatted,
                selection = TextRange(formatted.length)
            )
            if (formatted != lastReportedValue) {
                lastReportedValue = formatted
                onCommit(formatted)
            }
        }
    }
}

@Composable
fun rememberTwoDigitFieldState(value: String): TwoDigitFieldState {
    val state = remember { TwoDigitFieldState(value) }
    SideEffect {
        state.syncExternalValue(value)
    }
    return state
}
