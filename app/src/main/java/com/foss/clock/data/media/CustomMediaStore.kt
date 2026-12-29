package com.foss.clock.data.media

import android.content.Context
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import android.provider.OpenableColumns
import com.foss.clock.app.deviceProtectedContext
import java.io.File
import java.util.UUID
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
data class CustomAudioTrack(
    val id: String,
    val title: String,
    val fileName: String,
    val addedAtMillis: Long = 0L
) {
    val uriToken: String get() = "$CUSTOM_AUDIO_PREFIX$fileName"

    companion object {
        const val CUSTOM_AUDIO_PREFIX = "custom:"
    }
}

/**
 * Stores imported custom alarm tunes (MP3/audio) and alarm cover photos in
 * Device Protected Storage so they remain accessible across reboots and during
 * Direct Boot without relying on ephemeral document URI permissions.
 */
object CustomMediaStore {
    private const val AUDIO_DIR_NAME = "custom_audio"
    private const val AUDIO_INDEX_FILE = "index.json"
    private const val COVER_DIR_NAME = "cover_photos"
    private const val MAX_COVER_DIMENSION_PX = 1440
    private const val COVER_JPEG_QUALITY = 85

    private val json = Json {
        prettyPrint = false
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun audioDir(context: Context): File =
        File(context.deviceProtectedContext().filesDir, AUDIO_DIR_NAME).apply { mkdirs() }

    fun coverPhotosDir(context: Context): File =
        File(context.deviceProtectedContext().filesDir, COVER_DIR_NAME).apply { mkdirs() }

    private fun audioIndexFile(context: Context): File =
        File(audioDir(context), AUDIO_INDEX_FILE)

    fun listAudioTracks(context: Context): List<CustomAudioTrack> {
        val dir = audioDir(context)
        val indexFile = audioIndexFile(context)
        if (!indexFile.exists()) return emptyList()
        return runCatching {
            val decoded = json.decodeFromString<List<CustomAudioTrack>>(indexFile.readText())
            val existing = decoded.filter { File(dir, it.fileName).exists() }
                .sortedByDescending { it.addedAtMillis }
            if (existing.size != decoded.size) {
                runCatching { indexFile.writeText(json.encodeToString(existing)) }
            }
            existing
        }.getOrDefault(emptyList())
    }

    fun getAudioTitleMap(context: Context): Map<String, String> =
        listAudioTracks(context).associate { it.uriToken to it.title }

    fun resolveAudioFile(context: Context, token: String): File? {
        if (!token.startsWith(CustomAudioTrack.CUSTOM_AUDIO_PREFIX)) return null
        val fileName = token.removePrefix(CustomAudioTrack.CUSTOM_AUDIO_PREFIX)
        if (fileName.isBlank() || fileName.contains('/') || fileName.contains('\\')) return null
        val file = File(audioDir(context), fileName)
        return file.takeIf { it.exists() && it.isFile }
    }

    fun importAudio(context: Context, sourceUri: Uri): Result<CustomAudioTrack> = runCatching {
        val resolver = context.contentResolver
        val rawName = queryDisplayName(context, sourceUri) ?: "Custom Tune.mp3"
        val title = stripAudioExtension(rawName).ifBlank { "Custom Tune" }
        val ext = extractExtension(rawName).ifBlank {
            mimeToExtension(resolver.getType(sourceUri))
        }
        val id = UUID.randomUUID().toString()
        val safeBase = sanitizeFileName(title).take(40).ifBlank { "tune" }
        val fileName = "${id.take(8)}_${safeBase}.$ext"
        val destFile = File(audioDir(context), fileName)

        val input = resolver.openInputStream(sourceUri)
            ?: error("Unable to open selected audio file")
        input.use { inStream ->
            destFile.outputStream().use { outStream ->
                inStream.copyTo(outStream)
            }
        }
        if (destFile.length() == 0L) {
            destFile.delete()
            error("Selected audio file is empty")
        }

        val track = CustomAudioTrack(
            id = id,
            title = title,
            fileName = fileName,
            addedAtMillis = System.currentTimeMillis()
        )
        val updated = listAudioTracks(context) + track
        audioIndexFile(context).writeText(json.encodeToString(updated))
        track
    }

    fun deleteAudioTrack(context: Context, token: String): Boolean {
        val tracks = listAudioTracks(context)
        val target = tracks.firstOrNull { it.uriToken == token } ?: return false
        val file = File(audioDir(context), target.fileName)
        if (file.exists()) {
            file.delete()
        }
        val remaining = tracks.filterNot { it.uriToken == token }
        audioIndexFile(context).writeText(json.encodeToString(remaining))
        return true
    }

    fun importCoverPhoto(context: Context, sourceUri: Uri): Result<String> = runCatching {
        val source = ImageDecoder.createSource(context.contentResolver, sourceUri)
        val bitmap = ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            val width = info.size.width
            val height = info.size.height
            val longest = maxOf(width, height)
            if (longest > MAX_COVER_DIMENSION_PX) {
                val scale = MAX_COVER_DIMENSION_PX.toFloat() / longest.toFloat()
                decoder.setTargetSize(
                    (width * scale).toInt().coerceAtLeast(1),
                    (height * scale).toInt().coerceAtLeast(1)
                )
            }
        }
        val fileName = "cover_${UUID.randomUUID()}.jpg"
        val destFile = File(coverPhotosDir(context), fileName)
        try {
            destFile.outputStream().use { outStream ->
                if (!bitmap.compress(Bitmap.CompressFormat.JPEG, COVER_JPEG_QUALITY, outStream)) {
                    error("Failed to save cover photo")
                }
            }
        } finally {
            bitmap.recycle()
        }
        destFile.absolutePath
    }

    fun deleteCoverPhoto(path: String?) {
        if (path.isNullOrBlank()) return
        runCatching {
            val file = File(path)
            if (file.exists()) file.delete()
        }
    }

    fun decodeCoverPhoto(path: String?, maxDimensionPx: Int = MAX_COVER_DIMENSION_PX): Bitmap? {
        if (path.isNullOrBlank()) return null
        val file = File(path)
        if (!file.exists() || !file.isFile) return null
        return runCatching {
            val source = ImageDecoder.createSource(file)
            ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                val longest = maxOf(info.size.width, info.size.height)
                if (longest > maxDimensionPx) {
                    val scale = maxDimensionPx.toFloat() / longest.toFloat()
                    decoder.setTargetSize(
                        (info.size.width * scale).toInt().coerceAtLeast(1),
                        (info.size.height * scale).toInt().coerceAtLeast(1)
                    )
                }
            }
        }.getOrNull()
    }

    private fun queryDisplayName(context: Context, uri: Uri): String? =
        runCatching {
            context.contentResolver.query(
                uri,
                arrayOf(OpenableColumns.DISPLAY_NAME),
                null,
                null,
                null
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (index >= 0) cursor.getString(index) else null
                } else {
                    null
                }
            }
        }.getOrNull()

    internal fun stripAudioExtension(rawName: String): String {
        val trimmed = rawName.trim()
        val dot = trimmed.lastIndexOf('.')
        return if (dot > 0) trimmed.substring(0, dot).trim() else trimmed
    }

    internal fun extractExtension(rawName: String): String {
        val trimmed = rawName.trim()
        val dot = trimmed.lastIndexOf('.')
        if (dot < 0 || dot == trimmed.lastIndex) return ""
        return trimmed.substring(dot + 1).lowercase().filter { it.isLetterOrDigit() }.take(8)
    }

    internal fun sanitizeFileName(raw: String): String =
        raw.lowercase()
            .replace(Regex("[^a-z0-9]+"), "_")
            .trim('_')

    private fun mimeToExtension(mimeType: String?): String = when (mimeType?.lowercase()) {
        "audio/mpeg", "audio/mp3" -> "mp3"
        "audio/wav", "audio/x-wav" -> "wav"
        "audio/ogg" -> "ogg"
        "audio/mp4", "audio/m4a", "audio/aac" -> "m4a"
        "audio/flac" -> "flac"
        else -> "mp3"
    }
}
