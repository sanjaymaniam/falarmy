package com.foss.clock.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        AlarmEntity::class,
        TimerPresetEntity::class,
        ActiveTimerEntity::class
    ],
    version = 1,
    exportSchema = true
)
abstract class ClockDatabase : RoomDatabase() {
    abstract fun alarmDao(): AlarmDao
    abstract fun timerDao(): TimerDao

    companion object {
        private const val DB_NAME = "falarmy_clock.db"

        fun create(deviceProtectedContext: Context): ClockDatabase =
            Room.databaseBuilder(
                deviceProtectedContext,
                ClockDatabase::class.java,
                DB_NAME
            ).build()
    }
}
