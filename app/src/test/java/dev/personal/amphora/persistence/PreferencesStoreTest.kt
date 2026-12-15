//
//  PreferencesStoreTest.kt
//  app
//
//  The preferences file's contract: what the app writes must come back
//  when it reads. (The app module's @Serializable classes need the
//  kotlinx-serialization compiler plugin — without a generated
//  serializer every save fails at runtime and is silently swallowed,
//  so the file never appears. These tests are the guard for that.)
//

package dev.personal.amphora.persistence

import java.io.File
import java.nio.file.Files
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PreferencesStoreTest {

    private val directory: File = Files.createTempDirectory("amphora-prefs").toFile()
    private val store = PreferencesStore(directory)

    @Test
    fun aFreshFileHasTheDefaults() {
        val loaded = store.load()
        assertEquals(null, loaded.lastStationId)
        assertEquals(null, loaded.playbackVolume)
        assertTrue(loaded.stationOrder.isEmpty)
    }

    @Test
    fun aSavedPreferenceSurvivesARestart() {
        store.save(store.load().copy(lastStationId = "42"))
        // A new store reads the same file — the preference is remembered.
        assertEquals("42", PreferencesStore(directory).load().lastStationId)
    }

    @Test
    fun theFileIsActuallyWritten() {
        store.save(store.load().copy(playbackVolume = 0.5f))
        val file = File(directory, PreferencesStore.fileName)
        assertTrue("the preferences file must exist", file.exists())
        assertTrue(file.readText().contains("playbackVolume"))
    }

    @Test
    fun theOtherPreferencesAreUntouched() {
        store.save(
            store.load().copy(
                lastStationId = "42",
                playbackVolume = 0.5f,
                scrobbleMinDuration = 45,
            ),
        )
        val loaded = PreferencesStore(directory).load()
        assertEquals("42", loaded.lastStationId)
        assertEquals(0.5f, loaded.playbackVolume!!, 0.0001f)
        assertEquals(45, loaded.scrobbleMinDuration)
    }

    @Test
    fun anUnreadableFileFallsBackToTheDefaults() {
        File(directory, PreferencesStore.fileName).writeText("{ not json")
        val loaded = store.load()
        assertEquals(null, loaded.lastStationId)
    }

    @Test
    fun aFreshFileHasNoFlightPreference() {
        // No preference means the flight is on — the behaviour before
        // the switch existed.
        assertNull(store.load().artworkFlightEnabled)
    }

    @Test
    fun onIsStoredAsNoPreference() {
        assertNull(artworkFlightPreference(enabled = true))
    }

    @Test
    fun offIsStoredAsFalse() {
        assertEquals(false, artworkFlightPreference(enabled = false))
    }

    @Test
    fun theFlightSurvivesARestart() {
        store.save(store.load().copy(artworkFlightEnabled = false))
        // A new store reads the same file — the switch is remembered.
        assertEquals(false, PreferencesStore(directory).load().artworkFlightEnabled)
    }

    @Test
    fun turningItBackOnClearsTheStoredPreference() {
        store.save(store.load().copy(artworkFlightEnabled = false))
        store.save(store.load().copy(artworkFlightEnabled = artworkFlightPreference(true)))
        assertNull(PreferencesStore(directory).load().artworkFlightEnabled)
    }
}
