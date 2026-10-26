package com.ripplegrove.testing

import com.badlogic.gdx.Audio
import com.badlogic.gdx.Files
import com.badlogic.gdx.audio.AudioDevice
import com.badlogic.gdx.audio.AudioRecorder
import com.badlogic.gdx.audio.Music
import com.badlogic.gdx.audio.Sound
import com.badlogic.gdx.backends.headless.HeadlessFiles
import com.badlogic.gdx.files.FileHandle
import com.ripplegrove.presentation.AudioAndAssetPool
import com.ripplegrove.progression.UserSettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AudioPlaybackTest {
    private val settings = UserSettings(soundVolume = 1f, musicVolume = 1f)
    private val files = object : Files by HeadlessFiles() {
        override fun internal(path: String): FileHandle = object : FileHandle(path) {
            override fun exists(): Boolean = true
        }
    }

    @Test
    fun `all streamed layers start silently and reach their mix after one second`() {
        val audio = FakeAudio()
        val pool = AudioAndAssetPool()
        pool.loadAudio(audio, files)
        pool.syncAmbience(settings, true)

        for (music in audio.music.values) {
            assertTrue(music.playing)
            assertTrue(music.loopEnabled)
            assertEquals(listOf(0f), music.startVolumes)
            assertEquals(0f, music.outputVolume, 0f)
        }
        pool.updateAudio(0.5f)
        assertEquals(0.175f, audio.track("forest_ambience").outputVolume, 0.0001f)
        assertEquals(0.125f, audio.track("grove_music").outputVolume, 0.0001f)
        assertEquals(0.11f, audio.track("water_flow").outputVolume, 0.0001f)
        pool.updateAudio(0.5f)
        assertEquals(0.35f, audio.track("forest_ambience").outputVolume, 0.0001f)
        assertEquals(0.25f, audio.track("grove_music").outputVolume, 0.0001f)
        assertEquals(0.22f, audio.track("water_flow").outputVolume, 0.0001f)
        pool.updateAudio(10f)
        assertEquals(0.22f, audio.track("water_flow").outputVolume, 0.0001f)
    }

    @Test
    fun `music and effects settings remain independent and muting is immediate`() {
        val audio = FakeAudio()
        val pool = AudioAndAssetPool()
        pool.loadAudio(audio, files)
        pool.syncAmbience(settings, true)
        pool.updateAudio(1f)

        pool.syncAmbience(settings.copy(musicEnabled = false), true)
        assertFalse(audio.track("forest_ambience").playing)
        assertFalse(audio.track("grove_music").playing)
        assertEquals(0f, audio.track("grove_music").outputVolume, 0f)
        assertTrue(audio.track("water_flow").playing)
        pool.playUiTap(settings.copy(musicEnabled = false))
        assertEquals(1, audio.effect("ui_tap").plays.size)

        pool.syncAmbience(settings.copy(soundEnabled = false), true)
        assertTrue(audio.track("forest_ambience").playing)
        assertTrue(audio.track("grove_music").playing)
        assertFalse(audio.track("water_flow").playing)
        assertTrue(audio.effect("ui_tap").stops > 0)
        pool.playUiTap(settings.copy(soundEnabled = false))
        assertEquals(1, audio.effect("ui_tap").plays.size)

        pool.syncAmbience(settings.copy(soundVolume = 0f, musicVolume = 0f), true)
        pool.playUiTap(settings.copy(soundVolume = 0f))
        assertEquals(1, audio.effect("ui_tap").plays.size)
        assertTrue(audio.music.values.none { it.playing })
    }

    @Test
    fun `leaving gameplay fades water while preserving the nature and music bed`() {
        val audio = FakeAudio()
        val pool = AudioAndAssetPool()
        pool.loadAudio(audio, files)
        pool.syncAmbience(settings, true)
        pool.updateAudio(1f)
        pool.syncAmbience(settings, false)
        assertTrue(audio.track("water_flow").playing)
        pool.updateAudio(0.5f)
        assertEquals(0.11f, audio.track("water_flow").outputVolume, 0.0001f)
        pool.updateAudio(0.5f)
        assertFalse(audio.track("water_flow").playing)
        assertEquals(0f, audio.track("water_flow").outputVolume, 0f)
        assertEquals(0.35f, audio.track("forest_ambience").outputVolume, 0.0001f)
        assertEquals(0.25f, audio.track("grove_music").outputVolume, 0.0001f)
    }

    @Test
    fun `leaving gameplay before the first fade tick still pauses the silent water stream`() {
        val audio = FakeAudio()
        val pool = AudioAndAssetPool()
        pool.loadAudio(audio, files)
        pool.syncAmbience(settings, true)
        pool.syncAmbience(settings, false)
        pool.updateAudio(1f)
        assertFalse(audio.track("water_flow").playing)
        assertTrue(audio.track("grove_music").playing)
    }

    @Test
    fun `background pause stops effects and loops and resume fades from silence`() {
        val audio = FakeAudio()
        val pool = AudioAndAssetPool()
        pool.loadAudio(audio, files)
        pool.syncAmbience(settings, true)
        pool.updateAudio(1f)
        pool.playVictoryChime(settings)
        pool.pauseAllAudio()
        pool.updateAudio(1f)
        pool.playVictoryChime(settings)

        assertTrue(audio.music.values.none { it.playing })
        assertTrue(audio.music.values.all { it.outputVolume == 0f })
        assertTrue(audio.sounds.values.all { it.stops > 0 })
        assertEquals(1, audio.effect("victory_chime").plays.size)

        pool.syncAmbience(settings, true)
        assertTrue(audio.music.values.all { it.playing && it.outputVolume == 0f })
        assertTrue(audio.music.values.all { it.startVolumes == listOf(0f, 0f) })
        pool.updateAudio(0.5f)
        assertEquals(0.125f, audio.track("grove_music").outputVolume, 0.0001f)
        pool.dispose()
        assertTrue(audio.music.values.all { it.disposed && !it.playing })
        assertTrue(audio.sounds.values.all { it.disposed })
    }

    @Test
    fun `one failed sound and music file do not prevent remaining assets from loading`() {
        val audio = FakeAudio(setOf("audio/ring_click.wav", "audio/forest_ambience.ogg"))
        val pool = AudioAndAssetPool()
        pool.loadAudio(audio, files)
        pool.syncAmbience(settings, true)
        pool.playRingClick(settings)
        pool.playUiTap(settings)
        pool.playVictoryChime(settings)
        pool.updateAudio(1f)

        assertEquals(5, audio.sounds.size)
        assertEquals(2, audio.music.size)
        assertEquals(1, audio.effect("ui_tap").plays.size)
        assertEquals(1, audio.effect("victory_chime").plays.size)
        assertTrue(audio.track("grove_music").playing)
        assertTrue(audio.track("water_flow").playing)
    }

    @Test
    fun `rapid channel and bloom events cannot stack and melodic effects retain pitch`() {
        var now = 0L
        val audio = FakeAudio()
        val pool = AudioAndAssetPool { now }
        pool.loadAudio(audio, files)
        pool.playChannelConnect(settings)
        now += 50_000_000L
        pool.playChannelConnect(settings)
        pool.playPlantBloom(settings)
        assertEquals(1, audio.effect("channel_connect").plays.size)
        assertTrue(audio.effect("plant_bloom").plays.isEmpty())

        now += 150_000_000L
        pool.playPlantBloom(settings)
        assertEquals(1, audio.effect("plant_bloom").plays.size)
        assertTrue(audio.effect("channel_connect").stops >= 2)
        pool.playPetalReward(settings)
        pool.playVictoryChime(settings)
        for (name in listOf("channel_connect", "plant_bloom", "petal_reward", "victory_chime")) {
            assertTrue(audio.effect(name).plays.all { it.pitch == 1f })
        }
    }

    private class FakeAudio(private val failures: Set<String> = emptySet()) : Audio {
        val sounds = linkedMapOf<String, FakeSound>()
        val music = linkedMapOf<String, FakeMusic>()
        fun track(name: String) = music.getValue("audio/$name.ogg")
        fun effect(name: String) = sounds.getValue("audio/$name.wav")
        override fun newSound(file: FileHandle): Sound {
            check(file.path() !in failures) { "Test decoder failure" }
            return FakeSound().also { sounds[file.path()] = it }
        }
        override fun newMusic(file: FileHandle): Music {
            check(file.path() !in failures) { "Test decoder failure" }
            return FakeMusic().also { music[file.path()] = it }
        }
        override fun newAudioDevice(sampleRate: Int, isMono: Boolean): AudioDevice = error("Unused")
        override fun newAudioRecorder(sampleRate: Int, isMono: Boolean): AudioRecorder = error("Unused")
        override fun switchOutputDevice(device: String?): Boolean = false
        override fun getAvailableOutputDevices(): Array<String> = emptyArray()
        override fun dispose() = Unit
    }

    private class FakeMusic : Music {
        var playing = false
        var loopEnabled = false
        var outputVolume = 1f
        var disposed = false
        val startVolumes = mutableListOf<Float>()
        override fun play() { startVolumes += outputVolume; playing = true }
        override fun pause() { playing = false }
        override fun stop() { playing = false }
        override fun isPlaying() = playing
        override fun setLooping(isLooping: Boolean) { loopEnabled = isLooping }
        override fun isLooping() = loopEnabled
        override fun setVolume(volume: Float) { outputVolume = volume }
        override fun getVolume() = outputVolume
        override fun setPan(pan: Float, volume: Float) { outputVolume = volume }
        override fun setPosition(position: Float) = Unit
        override fun getPosition() = 0f
        override fun setOnCompletionListener(listener: Music.OnCompletionListener?) = Unit
        override fun dispose() { disposed = true; playing = false }
    }

    private class FakeSound : Sound {
        data class Playback(val volume: Float, val pitch: Float)
        val plays = mutableListOf<Playback>()
        var stops = 0
        var disposed = false
        override fun play() = play(1f)
        override fun play(volume: Float) = play(volume, 1f, 0f)
        override fun play(volume: Float, pitch: Float, pan: Float): Long {
            plays += Playback(volume, pitch)
            return plays.size.toLong()
        }
        override fun loop() = play()
        override fun loop(volume: Float) = play(volume)
        override fun loop(volume: Float, pitch: Float, pan: Float) = play(volume, pitch, pan)
        override fun stop() { stops++ }
        override fun pause() = Unit
        override fun resume() = Unit
        override fun dispose() { disposed = true }
        override fun stop(soundId: Long) = stop()
        override fun pause(soundId: Long) = Unit
        override fun resume(soundId: Long) = Unit
        override fun setLooping(soundId: Long, looping: Boolean) = Unit
        override fun setPitch(soundId: Long, pitch: Float) = Unit
        override fun setVolume(soundId: Long, volume: Float) = Unit
        override fun setPan(soundId: Long, pan: Float, volume: Float) = Unit
    }
}
