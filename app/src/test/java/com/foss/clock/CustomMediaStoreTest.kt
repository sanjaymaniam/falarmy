package com.foss.clock

import android.content.Context
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import com.foss.clock.data.media.CustomMediaStore
import com.foss.clock.domain.alarm.BundledAlarmSounds
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class CustomMediaStoreTest {

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        CustomMediaStore.audioDir(context).deleteRecursively()
        CustomMediaStore.coverPhotosDir(context).deleteRecursively()
    }

    @Test
    fun helpers_stripExtensionAndSanitize() {
        assertEquals("My Wakeup Song", CustomMediaStore.stripAudioExtension("My Wakeup Song.mp3"))
        assertEquals("Track 01", CustomMediaStore.stripAudioExtension("Track 01"))
        assertEquals("mp3", CustomMediaStore.extractExtension("morning.MP3"))
        assertEquals("my_wakeup_song", CustomMediaStore.sanitizeFileName("My Wakeup Song!@#"))
    }

    @Test
    fun importListResolveDelete_customAudioRoundTrip() {
        val tempSource = File.createTempFile("test_tune", ".mp3", context.cacheDir).apply {
            writeBytes(byteArrayOf(1, 2, 3, 4, 5))
        }
        try {
            val result = CustomMediaStore.importAudio(context, Uri.fromFile(tempSource))
            assertTrue(result.isSuccess)
            val track = result.getOrThrow()

            val listed = CustomMediaStore.listAudioTracks(context)
            assertEquals(1, listed.size)
            assertEquals(track.uriToken, listed.first().uriToken)

            val resolvedFile = CustomMediaStore.resolveAudioFile(context, track.uriToken)
            assertNotNull(resolvedFile)
            assertEquals(5L, resolvedFile!!.length())

            val playbackUri = BundledAlarmSounds.resolvePlaybackUri(context, track.uriToken)
            assertEquals("file", playbackUri.scheme)
            assertEquals(resolvedFile.absolutePath, playbackUri.path)

            assertTrue(CustomMediaStore.deleteAudioTrack(context, track.uriToken))
            assertNull(CustomMediaStore.resolveAudioFile(context, track.uriToken))
            assertFalse(CustomMediaStore.deleteAudioTrack(context, track.uriToken))
        } finally {
            tempSource.delete()
        }
    }

    @Test
    fun resolveAudioFile_rejectsPathTraversal() {
        assertNull(CustomMediaStore.resolveAudioFile(context, "custom:../secret.mp3"))
        assertNull(CustomMediaStore.resolveAudioFile(context, "custom:sub/track.mp3"))
        assertNull(CustomMediaStore.resolveAudioFile(context, "bundled:sparks"))
    }

    @Test
    fun listAudioTracks_prunesExternallyDeletedEntriesFromIndex() {
        val tempSource = File.createTempFile("external_del", ".mp3", context.cacheDir).apply {
            writeBytes(byteArrayOf(1, 2, 3))
        }
        try {
            val track = CustomMediaStore.importAudio(context, Uri.fromFile(tempSource)).getOrThrow()
            val backingFile = CustomMediaStore.resolveAudioFile(context, track.uriToken)
            assertNotNull(backingFile)

            assertTrue(backingFile!!.delete())
            assertTrue(CustomMediaStore.listAudioTracks(context).isEmpty())

            val indexFile = File(CustomMediaStore.audioDir(context), "index.json")
            assertEquals("[]", indexFile.readText().trim())
        } finally {
            tempSource.delete()
        }
    }

    @Test
    fun resolvePlaybackUri_skipsDeletedCustomTrackInRandomSelection() {
        val missingCustom = "custom:does_not_exist.mp3"
        val selection = "random:$missingCustom|bundled:sparks"
        repeat(20) { seed ->
            val resolved = BundledAlarmSounds.resolvePlaybackUri(
                context,
                selection,
                kotlin.random.Random(seed)
            )
            assertEquals("android.resource", resolved.scheme)
            assertTrue(resolved.toString().endsWith("/${R.raw.sparks}"))
        }
    }
}
