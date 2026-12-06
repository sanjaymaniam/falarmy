package com.foss.clock.data.backup

import kotlinx.serialization.json.Json

/**
 * JSON serializer for Storage Access Framework backup/restore of alarms,
 * timer presets, and user preferences (Phase 5).
 */
object BackupSerializer {
    val json: Json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }
}
