package com.foss.clock

import com.foss.clock.data.db.AlarmEntity
import com.foss.clock.ui.alarm.findNextAvailableAlarmTime
import org.junit.Assert.assertEquals
import org.junit.Test

class AlarmDuplicateTimeTest {

    @Test
    fun `picks five minutes later when free`() {
        val existing = listOf(AlarmEntity(id = 1, hour = 7, minute = 0))
        assertEquals(7 to 5, findNextAvailableAlarmTime(7, 0, existing))
    }

    @Test
    fun `skips already taken five minute increments`() {
        val existing = listOf(
            AlarmEntity(id = 1, hour = 7, minute = 0),
            AlarmEntity(id = 2, hour = 7, minute = 5),
            AlarmEntity(id = 3, hour = 7, minute = 10)
        )
        assertEquals(7 to 15, findNextAvailableAlarmTime(7, 0, existing))
    }

    @Test
    fun `wraps past midnight`() {
        val existing = listOf(AlarmEntity(id = 1, hour = 23, minute = 58))
        assertEquals(0 to 3, findNextAvailableAlarmTime(23, 58, existing))
    }

    @Test
    fun `falls back to one minute increment if all five minute slots are taken`() {
        val existing = (0 until 1440 step 5).mapIndexed { index, total ->
            AlarmEntity(id = index.toLong() + 1, hour = total / 60, minute = total % 60)
        }
        assertEquals(7 to 1, findNextAvailableAlarmTime(7, 0, existing))
    }
}
