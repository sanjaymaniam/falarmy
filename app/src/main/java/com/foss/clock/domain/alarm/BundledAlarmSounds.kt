package com.foss.clock.domain.alarm

import android.content.Context
import android.media.RingtoneManager
import android.net.Uri
import androidx.annotation.RawRes
import com.foss.clock.R
import com.foss.clock.data.media.CustomAudioTrack
import com.foss.clock.data.media.CustomMediaStore
import kotlin.random.Random

data class BundledSound(
    val id: String,
    val title: String,
    val artist: String,
    val license: String,
    val creditUrl: String,
    @RawRes val resId: Int
) {
    val uriToken: String get() = "$BUNDLED_PREFIX$id"

    companion object {
        const val BUNDLED_PREFIX = "bundled:"
    }
}

data class SoundSelection(
    val isRandom: Boolean,
    val uris: List<String>
)

/**
 * Bundled Creative Commons alarm tracks (from Chosic) plus multi-select / random
 * URI encoding compatible with [com.foss.clock.data.db.AlarmEntity.ringtoneUri].
 */
object BundledAlarmSounds {

    private const val RANDOM_PREFIX = "random:"

    val tracks: List<BundledSound> = listOf(
        BundledSound(
            id = "forever_young",
            title = "Forever Young",
            artist = "AudioCoffee",
            license = "CC BY-SA 3.0",
            creditUrl = "https://www.audiocoffee.net/",
            resId = R.raw.forever_young
        ),
        BundledSound(
            id = "sparks",
            title = "Sparks",
            artist = "Chaël",
            license = "CC BY 3.0",
            creditUrl = "http://chael-music.com/",
            resId = R.raw.sparks
        ),
        BundledSound(
            id = "sea_breeze",
            title = "Sea Breeze",
            artist = "Roa",
            license = "CC BY 3.0",
            creditUrl = "https://roa-music.com",
            resId = R.raw.sea_breeze
        ),
        BundledSound(
            id = "glow",
            title = "Glow",
            artist = "Scott Buckley",
            license = "CC BY 4.0",
            creditUrl = "https://www.scottbuckley.com.au",
            resId = R.raw.glow
        ),
        BundledSound(
            id = "cooking",
            title = "Cooking",
            artist = "Alex-Productions",
            license = "CC BY 3.0",
            creditUrl = "https://onsound.eu/",
            resId = R.raw.cooking
        ),
        BundledSound(
            id = "morning_coffee",
            title = "Morning Coffee",
            artist = "Sakura Girl",
            license = "CC BY 3.0",
            creditUrl = "https://soundcloud.com/sakuragirl_official",
            resId = R.raw.morning_coffee
        )
    )

    fun findByToken(token: String): BundledSound? {
        if (!token.startsWith(BundledSound.BUNDLED_PREFIX)) return null
        val id = token.removePrefix(BundledSound.BUNDLED_PREFIX)
        return tracks.firstOrNull { it.id == id }
    }

    fun parseSelection(ringtoneUri: String?): SoundSelection {
        if (ringtoneUri.isNullOrBlank()) {
            return SoundSelection(isRandom = false, uris = emptyList())
        }
        if (ringtoneUri.startsWith(RANDOM_PREFIX)) {
            val items = ringtoneUri
                .removePrefix(RANDOM_PREFIX)
                .split("|")
                .filter { it.isNotBlank() }
            return SoundSelection(isRandom = true, uris = items)
        }
        return SoundSelection(isRandom = false, uris = listOf(ringtoneUri))
    }

    fun encodeSelection(uris: List<String>, isRandom: Boolean): String? {
        val cleaned = uris.filter { it.isNotBlank() }.distinct()
        if (cleaned.isEmpty()) return null
        return if (isRandom || cleaned.size > 1) {
            "$RANDOM_PREFIX${cleaned.joinToString("|")}"
        } else {
            cleaned.first()
        }
    }

    fun describeSelection(
        ringtoneUri: String?,
        customTitles: Map<String, String> = emptyMap()
    ): String {
        val selection = parseSelection(ringtoneUri)
        if (selection.uris.isEmpty()) return "Default Alarm Sound"
        if (selection.isRandom || selection.uris.size > 1) {
            return "Random (${selection.uris.size} sounds)"
        }
        val single = selection.uris.first()
        val bundled = findByToken(single)
        if (bundled != null) {
            return "${bundled.title} - ${bundled.artist}"
        }
        customTitles[single]?.let { return it }
        if (single.startsWith(CustomAudioTrack.CUSTOM_AUDIO_PREFIX)) {
            return "Missing custom tune (using default)"
        }
        return "Custom Audio File"
    }

    fun pickToken(ringtoneUri: String?, random: Random = Random.Default): String? {
        val selection = parseSelection(ringtoneUri)
        if (selection.uris.isEmpty()) return null
        return if (selection.isRandom || selection.uris.size > 1) {
            selection.uris[random.nextInt(selection.uris.size)]
        } else {
            selection.uris.first()
        }
    }

    fun removeToken(ringtoneUri: String?, tokenToRemove: String): String? {
        val selection = parseSelection(ringtoneUri)
        if (tokenToRemove !in selection.uris) return ringtoneUri
        return encodeSelection(
            selection.uris.filterNot { it == tokenToRemove },
            isRandom = selection.isRandom
        )
    }

    fun resolvePlaybackUri(context: Context, ringtoneUri: String?, random: Random = Random.Default): Uri {
        val selection = parseSelection(ringtoneUri)
        val available = selection.uris.filter { token ->
            if (token.startsWith(CustomAudioTrack.CUSTOM_AUDIO_PREFIX)) {
                CustomMediaStore.resolveAudioFile(context, token) != null
            } else {
                true
            }
        }
        val picked = if (available.isEmpty()) {
            null
        } else if (selection.isRandom || available.size > 1) {
            available[random.nextInt(available.size)]
        } else {
            available.first()
        }
        if (picked != null) {
            val bundled = findByToken(picked)
            if (bundled != null) {
                return Uri.parse("android.resource://${context.packageName}/${bundled.resId}")
            }
            if (picked.startsWith(CustomAudioTrack.CUSTOM_AUDIO_PREFIX)) {
                val file = CustomMediaStore.resolveAudioFile(context, picked)
                if (file != null) {
                    return Uri.fromFile(file)
                }
            } else {
                return Uri.parse(picked)
            }
        }
        return RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
    }
}
