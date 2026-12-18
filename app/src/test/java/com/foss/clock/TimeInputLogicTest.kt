package com.foss.clock

import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import com.foss.clock.ui.common.MicrowaveTimeState
import com.foss.clock.ui.common.TwoDigitFieldLogic
import com.foss.clock.ui.common.TwoDigitFieldState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TimeInputLogicTest {

    @Test
    fun `first digit after focus replaces existing two-digit value when IME appends`() {
        val result = TwoDigitFieldLogic.processEdit(
            oldText = "07",
            newRaw = "079",
            cursorPos = 3,
            replaceOnNextDigit = true,
            maxValue = 23
        )
        assertEquals("9", result.text)
        assertEquals(1, result.cursorOffset)
        assertFalse(result.replaceOnNextDigit)
        assertTrue(result.shouldAutoAdvance)
    }

    @Test
    fun `first digit after focus replaces existing value when IME prepends`() {
        val result = TwoDigitFieldLogic.processEdit(
            oldText = "10",
            newRaw = "510",
            cursorPos = 1,
            replaceOnNextDigit = true,
            maxValue = 59
        )
        assertEquals("5", result.text)
        assertEquals(1, result.cursorOffset)
        assertFalse(result.replaceOnNextDigit)
        assertFalse(result.shouldAutoAdvance)
    }

    @Test
    fun `first digit after focus handles IME select-all replacement`() {
        val result = TwoDigitFieldLogic.processEdit(
            oldText = "07",
            newRaw = "1",
            cursorPos = 1,
            replaceOnNextDigit = true,
            maxValue = 23
        )
        assertEquals("1", result.text)
        assertFalse(result.shouldAutoAdvance)
    }

    @Test
    fun `backspace on freshly focused field clears it`() {
        val result = TwoDigitFieldLogic.processEdit(
            oldText = "07",
            newRaw = "0",
            cursorPos = 1,
            replaceOnNextDigit = true,
            maxValue = 23
        )
        assertEquals("", result.text)
        assertEquals(0, result.cursorOffset)
        assertFalse(result.replaceOnNextDigit)
        assertFalse(result.shouldAutoAdvance)
    }

    @Test
    fun `second digit advances and clamps to maxValue`() {
        val valid = TwoDigitFieldLogic.processEdit(
            oldText = "1",
            newRaw = "18",
            cursorPos = 2,
            replaceOnNextDigit = false,
            maxValue = 23
        )
        assertEquals("18", valid.text)
        assertTrue(valid.shouldAutoAdvance)

        val clamped = TwoDigitFieldLogic.processEdit(
            oldText = "2",
            newRaw = "29",
            cursorPos = 2,
            replaceOnNextDigit = false,
            maxValue = 23
        )
        assertEquals("23", clamped.text)
        assertTrue(clamped.shouldAutoAdvance)
    }

    @Test
    fun `auto advance threshold matches 12h, 24h, minute, and timer hour ranges`() {
        // 12h: 1 waits, 2 advances
        assertFalse(TwoDigitFieldLogic.processEdit("", "1", 1, false, 12).shouldAutoAdvance)
        assertTrue(TwoDigitFieldLogic.processEdit("", "2", 1, false, 12).shouldAutoAdvance)

        // 24h: 2 waits, 3 advances
        assertFalse(TwoDigitFieldLogic.processEdit("", "2", 1, false, 23).shouldAutoAdvance)
        assertTrue(TwoDigitFieldLogic.processEdit("", "3", 1, false, 23).shouldAutoAdvance)

        // Minutes/Seconds: 5 waits, 6 advances
        assertFalse(TwoDigitFieldLogic.processEdit("", "5", 1, false, 59).shouldAutoAdvance)
        assertTrue(TwoDigitFieldLogic.processEdit("", "6", 1, false, 59).shouldAutoAdvance)

        // Timer hours (0..99): 9 waits for second digit
        assertFalse(TwoDigitFieldLogic.processEdit("", "9", 1, false, 99).shouldAutoAdvance)
        assertTrue(TwoDigitFieldLogic.processEdit("9", "99", 2, false, 99).shouldAutoAdvance)
    }

    @Test
    fun `formatOnBlur pads single digits and clamps out of range`() {
        assertEquals("07", TwoDigitFieldLogic.formatOnBlur("7", 0, 23, 0))
        assertEquals("01", TwoDigitFieldLogic.formatOnBlur("0", 1, 12, 12))
        assertEquals("12", TwoDigitFieldLogic.formatOnBlur("", 1, 12, 12))
        assertEquals("00", TwoDigitFieldLogic.formatOnBlur("", 0, 59, 0))
    }

    @Test
    fun `step wraps around cleanly for 24h, 12h, and minutes`() {
        assertEquals("00", TwoDigitFieldLogic.step("23", +1, 0, 23))
        assertEquals("23", TwoDigitFieldLogic.step("00", -1, 0, 23))
        assertEquals("01", TwoDigitFieldLogic.step("12", +1, 1, 12))
        assertEquals("12", TwoDigitFieldLogic.step("01", -1, 1, 12))
        assertEquals("59", TwoDigitFieldLogic.step("00", -1, 0, 59))
    }

    @Test
    fun `selection-only change does not mutate value or clear replace mode`() {
        val result = TwoDigitFieldLogic.processEdit(
            oldText = "07",
            newRaw = "07",
            cursorPos = 2,
            replaceOnNextDigit = true,
            maxValue = 12,
            oldSelectionLength = 2
        )
        assertEquals("07", result.text)
        assertTrue(result.replaceOnNextDigit)
        assertFalse(result.shouldAutoAdvance)
    }

    @Test
    fun `typing same leading or trailing digit over full selection is not treated as backspace`() {
        val leading = TwoDigitFieldLogic.processEdit(
            oldText = "07",
            newRaw = "0",
            cursorPos = 1,
            replaceOnNextDigit = true,
            maxValue = 12,
            oldSelectionLength = 2
        )
        assertEquals("0", leading.text)
        assertFalse(leading.replaceOnNextDigit)
        assertFalse(leading.shouldAutoAdvance)

        val trailing = TwoDigitFieldLogic.processEdit(
            oldText = "07",
            newRaw = "7",
            cursorPos = 1,
            replaceOnNextDigit = true,
            maxValue = 12,
            oldSelectionLength = 2
        )
        assertEquals("7", trailing.text)
        assertFalse(trailing.replaceOnNextDigit)
        assertTrue(trailing.shouldAutoAdvance)

        val backspaceAllSelected = TwoDigitFieldLogic.processEdit(
            oldText = "07",
            newRaw = "",
            cursorPos = 0,
            replaceOnNextDigit = true,
            maxValue = 12,
            oldSelectionLength = 2
        )
        assertEquals("", backspaceAllSelected.text)
        assertFalse(backspaceAllSelected.replaceOnNextDigit)
    }

    @Test
    fun `non-digit separator ignored when replaceOnNextDigit is true and advances after user digit`() {
        // '.' while freshly focused and all-selected (e.g., typing 6.30 after 6 auto-advances)
        val ignoredSelected = TwoDigitFieldLogic.processEdit(
            oldText = "00",
            newRaw = ".",
            cursorPos = 1,
            replaceOnNextDigit = true,
            maxValue = 59,
            oldSelectionLength = 2
        )
        assertEquals("00", ignoredSelected.text)
        assertTrue(ignoredSelected.replaceOnNextDigit)
        assertFalse(ignoredSelected.shouldAutoAdvance)

        // '.' appended while freshly focused with collapsed cursor
        val ignoredCollapsed = TwoDigitFieldLogic.processEdit(
            oldText = "00",
            newRaw = "00.",
            cursorPos = 3,
            replaceOnNextDigit = true,
            maxValue = 59,
            oldSelectionLength = 0
        )
        assertEquals("00", ignoredCollapsed.text)
        assertTrue(ignoredCollapsed.replaceOnNextDigit)
        assertFalse(ignoredCollapsed.shouldAutoAdvance)

        // '.' after typing '1' in hour advances to minute (e.g., 1.30)
        val advanceOnDot = TwoDigitFieldLogic.processEdit(
            oldText = "1",
            newRaw = "1.",
            cursorPos = 2,
            replaceOnNextDigit = false,
            maxValue = 12
        )
        assertEquals("1", advanceOnDot.text)
        assertFalse(advanceOnDot.replaceOnNextDigit)
        assertTrue(advanceOnDot.shouldAutoAdvance)
    }

    @Test
    fun `deleting a digit never triggers auto-advance`() {
        val result = TwoDigitFieldLogic.processEdit(
            oldText = "65",
            newRaw = "6",
            cursorPos = 1,
            replaceOnNextDigit = false,
            maxValue = 59
        )
        assertEquals("6", result.text)
        assertFalse(result.shouldAutoAdvance)
    }

    @Test
    fun `typing 6 3 0 and 6 dot 3 0 with synchronous auto-advance blur yields 06 30`() {
        var committedHour = "07"
        var committedMinute = "00"
        val hourState = TwoDigitFieldState(committedHour)
        val minuteState = TwoDigitFieldState(committedMinute)

        fun blurHour() = hourState.onFocusChanged(false, 1, 12, 12) { committedHour = it }
        fun focusHour() = hourState.onFocusChanged(true, 1, 12, 12) { committedHour = it }
        fun blurMinute() = minuteState.onFocusChanged(false, 0, 59, 0) { committedMinute = it }
        fun focusMinute() = minuteState.onFocusChanged(true, 0, 59, 0) { committedMinute = it }

        // Focus hour; simulate tap collapsing selection to end before typing
        focusHour()
        hourState.onValueChange(TextFieldValue("07", TextRange(2)), 12, { committedHour = it }) {
            blurHour(); focusMinute()
        }
        assertEquals("07", committedHour)

        // Type '6' -> synchronously blurs hour to "06" and focuses minute with selection 0..2
        hourState.onValueChange(TextFieldValue("076", TextRange(3)), 12, { committedHour = it }) {
            blurHour(); focusMinute()
        }
        assertEquals("06", committedHour)
        assertTrue(minuteState.isFocused)
        assertEquals(TextRange(0, 2), minuteState.textFieldValue.selection)

        // Optional '.' pressed while minute is freshly selected -> ignored, keeps replace mode
        minuteState.onValueChange(TextFieldValue(".", TextRange(1)), 59, { committedMinute = it }) {
            blurMinute()
        }
        assertEquals("00", minuteState.textFieldValue.text)
        assertEquals(TextRange(0, 2), minuteState.textFieldValue.selection)

        // Type '3' -> replaces "00" with "3", does not advance
        minuteState.onValueChange(TextFieldValue("3", TextRange(1)), 59, { committedMinute = it }) {
            blurMinute()
        }
        assertEquals("3", committedMinute)
        assertTrue(minuteState.isFocused)

        // Type '0' -> becomes "30", synchronously blurs minute and stays "30" (NOT "03"!)
        minuteState.onValueChange(TextFieldValue("30", TextRange(2)), 59, { committedMinute = it }) {
            blurMinute()
        }
        assertEquals("30", committedMinute)
        assertEquals("30", minuteState.textFieldValue.text)
        assertFalse(minuteState.isFocused)
    }

    @Test
    fun `typing 30 into minute already holding 30 with full selection keeps 30`() {
        var committedMinute = "30"
        val minuteState = TwoDigitFieldState(committedMinute)
        fun blurMinute() = minuteState.onFocusChanged(false, 0, 59, 0) { committedMinute = it }

        minuteState.onFocusChanged(true, 0, 59, 0) { committedMinute = it }
        assertEquals(TextRange(0, 2), minuteState.textFieldValue.selection)

        // Type '3' over selected "30" -> must NOT be misclassified as backspace
        minuteState.onValueChange(TextFieldValue("3", TextRange(1)), 59, { committedMinute = it }) {
            blurMinute()
        }
        assertEquals("3", committedMinute)

        // Type '0' -> "30"
        minuteState.onValueChange(TextFieldValue("30", TextRange(2)), 59, { committedMinute = it }) {
            blurMinute()
        }
        assertEquals("30", committedMinute)
    }

    @Test
    fun `external value updates sync while preserving unaffected state`() {
        val state = TwoDigitFieldState("07")
        state.syncExternalValue("07")
        assertEquals("07", state.textFieldValue.text)

        state.syncExternalValue("08")
        assertEquals("08", state.textFieldValue.text)
    }

    @Test
    fun `microwave state replaces initial duration on first digit tap`() {
        val initial = MicrowaveTimeState.fromHms(hours = 0, minutes = 10, seconds = 0)
        assertEquals(Triple(0, 10, 0), initial.rawHms())

        val afterFirst = initial.appendDigit(5)
        assertEquals(Triple(0, 0, 5), afterFirst.rawHms())

        val afterSequence = afterFirst.appendDigit(3).appendDigit(0)
        assertEquals(Triple(0, 5, 30), afterSequence.rawHms())
    }

    @Test
    fun `microwave state shifts up to 6 digits and ignores extra digits`() {
        var state = MicrowaveTimeState()
        listOf(1, 2, 3, 4, 5, 6, 7).forEach { state = state.appendDigit(it) }
        assertEquals("123456", state.paddedDigits())
        assertEquals(Triple(12, 34, 56), state.rawHms())
    }

    @Test
    fun `microwave state normalizes overflow seconds and minutes on confirm`() {
        val state = MicrowaveTimeState().appendDigit(9).appendDigit(0)
        assertEquals(Triple(0, 0, 90), state.rawHms())
        assertEquals(Triple(0, 1, 30), state.normalizedHms())
    }

    @Test
    fun `microwave state backspace and clear work as expected`() {
        val state = MicrowaveTimeState.fromHms(0, 15, 30)
            .backspace()
        assertEquals(Triple(0, 1, 53), state.rawHms())

        val cleared = state.clear()
        assertEquals(Triple(0, 0, 0), cleared.rawHms())
    }
}
