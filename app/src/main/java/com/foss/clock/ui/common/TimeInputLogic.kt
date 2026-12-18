package com.foss.clock.ui.common

/**
 * Pure input logic for 2-digit bounded numeric time fields (hours, minutes, seconds).
 * Supports replace-on-first-keystroke after focus, range clamping, auto-advance detection,
 * blur zero-padding, and wrap-around stepping.
 */
object TwoDigitFieldLogic {

    data class EditResult(
        val text: String,
        val cursorOffset: Int,
        val replaceOnNextDigit: Boolean,
        val shouldAutoAdvance: Boolean
    )

    /**
     * Processes a text edit on a 2-digit numeric field.
     *
     * @param oldText Previous raw digit string in the field.
     * @param newRaw New raw string reported by the text field.
     * @param cursorPos Current cursor end index in [newRaw] (or -1 if unknown).
     * @param replaceOnNextDigit True if this is the first edit after gaining focus.
     * @param maxValue Inclusive upper bound for the field (e.g. 23, 12, 59, 99).
     * @param oldSelectionLength Number of selected characters in [oldText] before this edit.
     */
    fun processEdit(
        oldText: String,
        newRaw: String,
        cursorPos: Int,
        replaceOnNextDigit: Boolean,
        maxValue: Int,
        oldSelectionLength: Int = 0
    ): EditResult {
        val oldDigits = oldText.filter(Char::isDigit)
        val newDigits = newRaw.filter(Char::isDigit)

        // Selection/composition-only change (no text changed).
        if (newRaw == oldText) {
            return EditResult(
                text = oldDigits,
                cursorOffset = cursorPos.coerceIn(0, oldDigits.length),
                replaceOnNextDigit = replaceOnNextDigit,
                shouldAutoAdvance = false
            )
        }

        // Non-digit-only input (e.g., pressing '.' while the entire field is selected).
        if (newRaw.isNotEmpty() && newDigits.isEmpty()) {
            return EditResult(
                text = oldDigits,
                cursorOffset = oldDigits.length,
                replaceOnNextDigit = replaceOnNextDigit,
                shouldAutoAdvance = false
            )
        }

        // Only non-digit characters were added or removed (e.g., '.', ':', ',', '-', ' ').
        if (newDigits == oldDigits) {
            val separatorAdded = newRaw.length > oldText.length &&
                (newRaw.contains('.') || newRaw.contains(':'))
            val shouldAdvanceOnSeparator = separatorAdded &&
                !replaceOnNextDigit &&
                oldDigits.isNotEmpty()
            return EditResult(
                text = oldDigits,
                cursorOffset = oldDigits.length,
                replaceOnNextDigit = replaceOnNextDigit,
                shouldAutoAdvance = shouldAdvanceOnSeparator
            )
        }

        if (replaceOnNextDigit) {
            val hadFullSelection = oldDigits.isNotEmpty() && oldSelectionLength >= oldDigits.length
            val isBackspace = if (hadFullSelection) {
                newDigits.isEmpty()
            } else {
                val expectedAfterDelete = (oldDigits.length - oldSelectionLength.coerceAtLeast(1)).coerceAtLeast(0)
                newDigits.isEmpty() || (
                    oldDigits.isNotEmpty() &&
                        newDigits.length == expectedAfterDelete &&
                        (oldSelectionLength > 0 || newDigits == oldDigits.dropLast(1) || newDigits == oldDigits.drop(1))
                    )
            }
            if (isBackspace) {
                return EditResult(
                    text = "",
                    cursorOffset = 0,
                    replaceOnNextDigit = false,
                    shouldAutoAdvance = false
                )
            }

            val insertedDigits = when {
                hadFullSelection -> newDigits
                newDigits.length == 1 -> newDigits
                else -> extractInsertedDigits(oldDigits, newDigits, newRaw, cursorPos)
            }
            val limited = insertedDigits.take(2)
            val clampedText = clampTwoDigits(limited, maxValue)
            val shouldAdvance = clampedText.length == 2 ||
                (clampedText.length == 1 && (clampedText.toIntOrNull() ?: 0) > maxValue / 10)
            return EditResult(
                text = clampedText,
                cursorOffset = clampedText.length,
                replaceOnNextDigit = false,
                shouldAutoAdvance = shouldAdvance
            )
        }

        val isDeletion = newDigits.length < oldDigits.length
        val limited = newDigits.take(2)
        if (limited.isEmpty()) {
            return EditResult(
                text = "",
                cursorOffset = 0,
                replaceOnNextDigit = false,
                shouldAutoAdvance = false
            )
        }

        val clampedText = clampTwoDigits(limited, maxValue)
        val shouldAdvance = !isDeletion && (
            clampedText.length == 2 ||
                (clampedText.length == 1 && (clampedText.toIntOrNull() ?: 0) > maxValue / 10)
            )

        return EditResult(
            text = clampedText,
            cursorOffset = clampedText.length,
            replaceOnNextDigit = false,
            shouldAutoAdvance = shouldAdvance
        )
    }

    private fun clampTwoDigits(limited: String, maxValue: Int): String {
        val parsed = limited.toIntOrNull() ?: 0
        return if (limited.length == 2 && parsed > maxValue) {
            maxValue.toString().padStart(2, '0')
        } else {
            limited
        }
    }

    private fun extractInsertedDigits(
        oldDigits: String,
        newDigits: String,
        newRaw: String,
        cursorPos: Int
    ): String {
        var prefix = 0
        val minLen = minOf(oldDigits.length, newDigits.length)
        while (prefix < minLen && oldDigits[prefix] == newDigits[prefix]) {
            prefix++
        }
        var suffix = 0
        while (
            suffix < minLen - prefix &&
            oldDigits[oldDigits.length - 1 - suffix] == newDigits[newDigits.length - 1 - suffix]
        ) {
            suffix++
        }
        val diff = newDigits.substring(prefix, newDigits.length - suffix)
        if (diff.isNotEmpty()) return diff

        if (cursorPos in 1..newRaw.length) {
            val atCursor = newRaw[cursorPos - 1]
            if (atCursor.isDigit()) return atCursor.toString()
        }
        return newDigits.takeLast(1)
    }

    /**
     * Formats and clamps a field value when focus leaves the field.
     */
    fun formatOnBlur(text: String, minValue: Int, maxValue: Int, fallbackValue: Int): String {
        val parsed = text.toIntOrNull() ?: fallbackValue
        return parsed.coerceIn(minValue, maxValue).toString().padStart(2, '0')
    }

    /**
     * Steps the current value by [delta] (+1 or -1) with wrap-around within [minValue]..[maxValue].
     */
    fun step(text: String, delta: Int, minValue: Int, maxValue: Int): String {
        val rangeSize = maxValue - minValue + 1
        val current = (text.toIntOrNull() ?: minValue).coerceIn(minValue, maxValue)
        val offset = ((current - minValue + delta) % rangeSize + rangeSize) % rangeSize
        return (minValue + offset).toString().padStart(2, '0')
    }
}

/**
 * Right-to-left ("microwave" style) 6-digit HH:MM:SS keypad state.
 * The first digit tap replaces any pre-populated initial value so users never have to
 * manually clear the existing duration first.
 */
data class MicrowaveTimeState(
    val digits: String = "",
    val hasEdited: Boolean = false
) {
    fun appendDigit(digit: Int): MicrowaveTimeState {
        require(digit in 0..9)
        if (!hasEdited) {
            return MicrowaveTimeState(
                digits = if (digit == 0) "" else digit.toString(),
                hasEdited = true
            )
        }
        if (digits.length >= 6) return this
        if (digits.isEmpty() && digit == 0) return this
        return copy(digits = digits + digit.toString())
    }

    fun backspace(): MicrowaveTimeState {
        if (digits.isEmpty()) return copy(hasEdited = true)
        return MicrowaveTimeState(
            digits = digits.dropLast(1),
            hasEdited = true
        )
    }

    fun clear(): MicrowaveTimeState = MicrowaveTimeState(digits = "", hasEdited = true)

    fun paddedDigits(): String = digits.padStart(6, '0')

    fun rawHms(): Triple<Int, Int, Int> {
        val padded = paddedDigits()
        return Triple(
            padded.substring(0, 2).toInt(),
            padded.substring(2, 4).toInt(),
            padded.substring(4, 6).toInt()
        )
    }

    /**
     * Normalizes entered digits into valid (hours 0..99, minutes 0..59, seconds 0..59),
     * e.g. 00:00:90 becomes 00:01:30.
     */
    fun normalizedHms(): Triple<Int, Int, Int> {
        val (h, m, s) = rawHms()
        val totalSeconds = (h * 3600) + (m * 60) + s
        val normH = (totalSeconds / 3600).coerceIn(0, 99)
        val normM = (totalSeconds % 3600) / 60
        val normS = totalSeconds % 60
        return Triple(normH, normM, normS)
    }

    companion object {
        fun fromHms(hours: Int, minutes: Int, seconds: Int): MicrowaveTimeState {
            val raw = String.format(
                "%02d%02d%02d",
                hours.coerceIn(0, 99),
                minutes.coerceIn(0, 59),
                seconds.coerceIn(0, 59)
            ).trimStart('0')
            return MicrowaveTimeState(digits = raw, hasEdited = false)
        }
    }
}
