package com.foss.clock

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.foss.clock.data.db.ClockDatabase
import com.foss.clock.data.db.TimerPresetEntity
import com.foss.clock.domain.timer.PresetManager
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class PresetManagerTest {

    private lateinit var database: ClockDatabase
    private lateinit var presetManager: PresetManager

    @Before
    fun setUp() {
        database = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            ClockDatabase::class.java
        ).allowMainThreadQueries().build()
        presetManager = PresetManager(database.timerDao())
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun ensureDefaultsSeeded_seedsOnceAndIsIdempotent() = runTest {
        presetManager.ensureDefaultsSeeded()
        val first = presetManager.presets.first()
        assertEquals(listOf(10 * 60_000L, 15 * 60_000L, 30 * 60_000L), first.map { it.durationMillis })

        presetManager.ensureDefaultsSeeded()
        val second = presetManager.presets.first()
        assertEquals(3, second.size)
    }

    @Test
    fun saveAndDeletePreset_updatesDatabase() = runTest {
        val id = presetManager.savePreset(
            TimerPresetEntity(label = "Tea", durationMillis = 180_000L, sortOrder = 0)
        )
        val saved = presetManager.presets.first().single()
        assertEquals(id, saved.id)
        assertEquals("Tea", saved.label)

        presetManager.deletePreset(saved)
        assertEquals(0, presetManager.presets.first().size)
    }
}
