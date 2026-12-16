package com.foss.clock.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        AlarmEntity::class,
        TimerPresetEntity::class,
        ActiveTimerEntity::class
    ],
    version = 2,
    exportSchema = true
)
abstract class ClockDatabase : RoomDatabase() {
    abstract fun alarmDao(): AlarmDao
    abstract fun timerDao(): TimerDao

    companion object {
        private const val DB_NAME = "falarmy_clock.db"

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE alarms ADD COLUMN speakTimeIntervalSeconds INTEGER NOT NULL DEFAULT 0"
                )
            }
        }

        fun create(deviceProtectedContext: Context): ClockDatabase =
            Room.databaseBuilder(
                deviceProtectedContext,
                ClockDatabase::class.java,
                DB_NAME
            )
                .addMigrations(MIGRATION_1_2)
                .build()
    }
}
