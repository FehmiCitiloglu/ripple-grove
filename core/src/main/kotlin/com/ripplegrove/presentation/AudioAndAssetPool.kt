package com.ripplegrove.presentation

import com.badlogic.gdx.Gdx
import com.badlogic.gdx.Audio
import com.badlogic.gdx.Files
import com.badlogic.gdx.audio.Music
import com.badlogic.gdx.audio.Sound
import com.badlogic.gdx.graphics.Pixmap
import com.badlogic.gdx.graphics.Texture
import com.badlogic.gdx.graphics.g2d.NinePatch
import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.utils.Disposable
import com.ripplegrove.progression.GraphicsQuality
import com.ripplegrove.progression.UserSettings
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.random.Random

/**
 * Pre-allocated particle pool to ensure zero garbage collection allocations inside the 60 FPS render loop.
 */
class ParticlePool(val capacity: Int = 128) {
    class Particle {
        var active: Boolean = false
        var x: Float = 0f
        var y: Float = 0f
        var vx: Float = 0f
        var vy: Float = 0f
        var radius: Float = 4f
        var life: Float = 0f
        var maxLife: Float = 1f
        var r: Float = 1f
        var g: Float = 1f
        var b: Float = 1f
        var isGlow: Boolean = false
    }

    val particles: Array<Particle> = Array(capacity) { Particle() }

    fun spawn(
        x: Float,
        y: Float,
        vx: Float,
        vy: Float,
        radius: Float,
        maxLife: Float,
        r: Float,
        g: Float,
        b: Float,
        isGlow: Boolean = false
    ) {
        for (i in 0 until capacity) {
            val slot = particles[i]
            if (!slot.active) {
                slot.active = true
                slot.x = x
                slot.y = y
                slot.vx = vx
                slot.vy = vy
                slot.radius = radius
                slot.life = 0f
                slot.maxLife = maxLife.coerceAtLeast(0.1f)
                slot.r = r
                slot.g = g
                slot.b = b
                slot.isGlow = isGlow
                return
            }
        }
    }

    fun update(dt: Float) {
        for (i in 0 until capacity) {
            val p = particles[i]
            if (!p.active) continue
            p.life += dt
            if (p.life >= p.maxLife) {
                p.active = false
            } else {
                p.x += p.vx * dt
                p.y += p.vy * dt
            }
        }
    }

    fun clear() {
        for (i in 0 until capacity) particles[i].active = false
    }
}

/**
 * Real-time zero-allocation frame-time and memory telemetry monitor.
 * Automatically adapts [GraphicsQuality.AUTO] and emits structured snapshots to logcat ("RipplePerf").
 */
class PerformanceMonitor {
    private val ringBuffer = FloatArray(120) { 16.6f }
    private val sortedScratch = FloatArray(120)
    private var writeIdx = 0
    private var sampleCount = 0
    private var logAccumulatorSec = 0f

    var avgFps: Float = 60f
        private set
    var p50Ms: Float = 16.6f
        private set
    var p95Ms: Float = 16.6f
        private set
    var p99Ms: Float = 16.6f
        private set
    var autoResolvedTier: GraphicsQuality = GraphicsQuality.HIGH
        private set

    fun recordFrame(rawDtSec: Float, configuredQuality: GraphicsQuality, reducedMotion: Boolean, screenName: String) {
        if (screenName == "SPLASH") return
        val frameMs = (rawDtSec * 1000f).coerceIn(1f, 250f)
        ringBuffer[writeIdx] = frameMs
        writeIdx = (writeIdx + 1) % ringBuffer.size
        if (sampleCount < ringBuffer.size) sampleCount++

        logAccumulatorSec += rawDtSec
        if (logAccumulatorSec >= 2.5f && sampleCount >= 30) {
            logAccumulatorSec = 0f
            computeMetrics()
            if (configuredQuality == GraphicsQuality.AUTO) {
                val medianFps = (1000f / p50Ms.coerceAtLeast(1f))
                autoResolvedTier = when {
                    reducedMotion -> GraphicsQuality.LOW
                    medianFps < 28f -> GraphicsQuality.LOW
                    medianFps < 45f -> GraphicsQuality.MEDIUM
                    else -> GraphicsQuality.HIGH
                }
            }
            val runtime = Runtime.getRuntime()
            val usedHeapKb = (runtime.totalMemory() - runtime.freeMemory()) / 1024L
            try {
                Gdx.app?.log(
                    "RipplePerf",
                    "screen=$screenName fps=${(avgFps * 10).toInt() / 10f} p50=${(p50Ms * 10).toInt() / 10f}ms " +
                        "p95=${(p95Ms * 10).toInt() / 10f}ms p99=${(p99Ms * 10).toInt() / 10f}ms " +
                        "heapKb=$usedHeapKb quality=${effectiveQuality(configuredQuality, reducedMotion)}"
                )
            } catch (_: Exception) {
            }
        }
    }

    private fun computeMetrics() {
        val count = sampleCount
        var sumMs = 0f
        for (i in 0 until count) {
            val v = ringBuffer[i]
            sortedScratch[i] = v
            sumMs += v
        }
        sortedScratch.sort(0, count)
        val meanMs = (sumMs / count).coerceAtLeast(1f)
        avgFps = (1000f / meanMs).coerceIn(1f, 120f)
        p50Ms = sortedScratch[(count * 0.50f).toInt().coerceIn(0, count - 1)]
        p95Ms = sortedScratch[(count * 0.95f).toInt().coerceIn(0, count - 1)]
        p99Ms = sortedScratch[(count * 0.99f).toInt().coerceIn(0, count - 1)]
    }

    fun effectiveQuality(configured: GraphicsQuality, reducedMotion: Boolean): GraphicsQuality {
        if (reducedMotion) return GraphicsQuality.LOW
        return if (configured == GraphicsQuality.AUTO) autoResolvedTier else configured
    }
}

/**
 * Manages loaded Blender 3D textures, procedural anti-aliased NinePatch UI/circle textures,
 * and locally bundled sound effects, nature recordings, and ambient music.
 */
class AudioAndAssetPool(private val nanoTime: () -> Long = System::nanoTime) : Disposable {

    private val textures = HashMap<String, Texture>()
    private val generatedTextures = ArrayList<Texture>()

    var cardNinePatch: NinePatch? = null
        private set
    var pillNinePatch: NinePatch? = null
        private set
    var softCircleRegion: TextureRegion? = null
        private set
    var softGlowRegion: TextureRegion? = null
        private set
    var whitePixelRegion: TextureRegion? = null
        private set

    private var ringClickSound: Sound? = null
    private var uiTapSound: Sound? = null
    private var channelConnectSound: Sound? = null
    private var plantBloomSound: Sound? = null
    private var petalRewardSound: Sound? = null
    private var victoryChimeSound: Sound? = null
    private class MusicLayer(val path: String, val gain: Float) {
        var music: Music? = null
        var volume = 0f
        var targetVolume = 0f
        var fadeStartVolume = 0f
        var fadeElapsed = 0f
    }

    private val forestAmbience = MusicLayer("audio/forest_ambience.ogg", 0.35f)
    private val groveMusic = MusicLayer("audio/grove_music.ogg", 0.25f)
    private val waterFlow = MusicLayer("audio/water_flow.ogg", 0.22f)
    private val musicLayers = arrayOf(forestAmbience, groveMusic, waterFlow)
    private var audioPaused = false
    private var lastNatureFeedbackNanos: Long? = null

    fun loadAll() {
        val spritePaths = listOf(
            "sprites/island_base_diorama.png",
            "sprites/spring_fountain.png",
            "sprites/tree_pine_dormant.png",
            "sprites/tree_pine_bloom.png",
            "sprites/tree_sakura_dormant.png",
            "sprites/tree_sakura_bloom.png",
            "sprites/flower_lotus_dormant.png",
            "sprites/flower_lotus_bloom.png",
            "sprites/mushroom_cluster_dormant.png",
            "sprites/mushroom_cluster_bloom.png",
            "sprites/crystal_spire_dormant.png",
            "sprites/crystal_spire_bloom.png",
            "sprites/decorative_rock.png",
            "sprites/grass_tuft.png",
            "sprites/flower_bush.png",
            "sprites/cloud_puff.png",
            "sprites/creature_butterfly.png",
            "sprites/hand_cursor.png",
            "sprites/icon_petal.png",
            "sprites/icon_star_filled.png",
            "sprites/icon_star_empty.png",
            "sprites/icon_hint.png"
        )
        for (path in spritePaths) {
            try {
                if (Gdx.files.internal(path).exists()) {
                    val tex = Texture(Gdx.files.internal(path), true)
                    tex.setFilter(Texture.TextureFilter.MipMapLinearLinear, Texture.TextureFilter.Linear)
                    textures[path] = tex
                }
            } catch (_: Exception) {
            }
        }

        buildProceduralUiAndGlowTextures()

        loadAudio()
    }

    internal fun loadAudio(audio: Audio = Gdx.audio, files: Files = Gdx.files) {
        ringClickSound = loadSoundSafe(audio, files, "audio/ring_click.wav")
        uiTapSound = loadSoundSafe(audio, files, "audio/ui_tap.wav")
        channelConnectSound = loadSoundSafe(audio, files, "audio/channel_connect.wav")
        plantBloomSound = loadSoundSafe(audio, files, "audio/plant_bloom.wav")
        petalRewardSound = loadSoundSafe(audio, files, "audio/petal_reward.wav")
        victoryChimeSound = loadSoundSafe(audio, files, "audio/victory_chime.wav")
        for (layer in musicLayers) {
            layer.music = loadMusicSafe(audio, files, layer.path)
        }
    }

    /**
     * Generates anti-aliased rounded card NinePatches, soft circles, and radial glows in memory once at startup.
     * This allows SpriteBatch to render all UI cards, buttons, shadows, halos, and particles in a single batch!
     */
    private fun buildProceduralUiAndGlowTextures() {
        try {
            // 1. Solid white 4x4 pixel for bars & lines
            val whitePm = Pixmap(4, 4, Pixmap.Format.RGBA8888)
            whitePm.setColor(1f, 1f, 1f, 1f)
            whitePm.fill()
            val whiteTex = Texture(whitePm)
            whitePm.dispose()
            generatedTextures.add(whiteTex)
            whitePixelRegion = TextureRegion(whiteTex)

            // 2. Rounded Card Texture (96x96, corner radius 22px, with subtle top highlight and inner rim)
            val cardTex = createRoundedBoxTexture(96, 96, 22f)
            generatedTextures.add(cardTex)
            cardNinePatch = NinePatch(cardTex, 26, 26, 26, 26)

            // 3. Rounded Pill Texture (96x64, corner radius 26px)
            val pillTex = createRoundedBoxTexture(96, 64, 26f)
            generatedTextures.add(pillTex)
            pillNinePatch = NinePatch(pillTex, 28, 28, 22, 22)

            // 4. Anti-aliased Soft Circle Texture (128x128)
            val circleSize = 128
            val circlePm = Pixmap(circleSize, circleSize, Pixmap.Format.RGBA8888)
            val center = (circleSize - 1) * 0.5f
            val maxR = center - 1.5f
            for (y in 0 until circleSize) {
                for (x in 0 until circleSize) {
                    val d = hypot(x - center, y - center)
                    val alpha = ((maxR - d) / 1.8f).coerceIn(0f, 1f)
                    if (alpha > 0f) {
                        circlePm.setColor(1f, 1f, 1f, alpha)
                        circlePm.drawPixel(x, y)
                    }
                }
            }
            val circleTex = Texture(circlePm, true)
            circlePm.dispose()
            circleTex.setFilter(Texture.TextureFilter.MipMapLinearLinear, Texture.TextureFilter.Linear)
            generatedTextures.add(circleTex)
            softCircleRegion = TextureRegion(circleTex)

            // 5. Soft Radial Glow Texture (128x128)
            val glowSize = 128
            val glowPm = Pixmap(glowSize, glowSize, Pixmap.Format.RGBA8888)
            for (y in 0 until glowSize) {
                for (x in 0 until glowSize) {
                    val d = hypot(x - center, y - center) / maxR
                    if (d < 1f) {
                        val falloff = (1f - d) * (1f - d)
                        glowPm.setColor(1f, 1f, 1f, falloff)
                        glowPm.drawPixel(x, y)
                    }
                }
            }
            val glowTex = Texture(glowPm, true)
            glowPm.dispose()
            glowTex.setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear)
            generatedTextures.add(glowTex)
            softGlowRegion = TextureRegion(glowTex)
        } catch (_: Exception) {
        }
    }

    private fun createRoundedBoxTexture(w: Int, h: Int, radius: Float): Texture {
        val pm = Pixmap(w, h, Pixmap.Format.RGBA8888)
        for (y in 0 until h) {
            for (x in 0 until w) {
                val sdf = roundedBoxSdf(x + 0.5f, y + 0.5f, w.toFloat(), h.toFloat(), radius)
                val alpha = (0.8f - sdf).coerceIn(0f, 1f)
                if (alpha > 0f) {
                    // Add subtle vertical sheen + crisp 2px inner highlight rim at the top edge
                    val isRim = sdf > -2.4f
                    val topBias = 1f - (y.toFloat() / h.toFloat()) * 0.14f
                    val brightness = if (isRim && y < h / 2) 1.0f else topBias.coerceIn(0.84f, 0.98f)
                    pm.setColor(brightness, brightness, brightness, alpha)
                    pm.drawPixel(x, y)
                }
            }
        }
        val tex = Texture(pm)
        pm.dispose()
        tex.setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear)
        return tex
    }

    private fun roundedBoxSdf(px: Float, py: Float, w: Float, h: Float, r: Float): Float {
        val cx = w * 0.5f
        val cy = h * 0.5f
        val bx = cx - r - 1.5f
        val by = cy - r - 1.5f
        val dx = kotlin.math.abs(px - cx) - bx
        val dy = kotlin.math.abs(py - cy) - by
        val outside = hypot(max(dx, 0f), max(dy, 0f))
        val inside = min(max(dx, dy), 0f)
        return outside + inside - r
    }

    private fun loadSoundSafe(audio: Audio, files: Files, path: String): Sound? = try {
        val file = files.internal(path)
        check(file.exists()) { "Audio asset missing" }
        audio.newSound(file)
    } catch (error: Exception) {
        Gdx.app?.error("RippleAudio", "Unable to load $path", error)
        null
    }

    private fun loadMusicSafe(audio: Audio, files: Files, path: String): Music? {
        var music: Music? = null
        return try {
            val file = files.internal(path)
            check(file.exists()) { "Audio asset missing" }
            music = audio.newMusic(file)
            music.volume = 0f
            music.isLooping = true
            music
        } catch (error: Exception) {
            runCatching { music?.dispose() }
            Gdx.app?.error("RippleAudio", "Unable to load $path", error)
            null
        }
    }

    fun getTexture(path: String): Texture? = textures[path]

    fun syncAmbience(settings: UserSettings, inActiveGameplay: Boolean) {
        audioPaused = false
        val musicEnabled = settings.musicEnabled && settings.musicVolume > 0.01f
        val soundEnabled = settings.soundEnabled && settings.soundVolume > 0.01f
        syncLayer(forestAmbience, if (musicEnabled) settings.musicVolume else 0f, !musicEnabled)
        syncLayer(groveMusic, if (musicEnabled) settings.musicVolume else 0f, !musicEnabled)
        syncLayer(waterFlow, if (soundEnabled && inActiveGameplay) settings.soundVolume else 0f, !soundEnabled)
        if (!soundEnabled) stopSoundEffects()
    }

    private fun syncLayer(layer: MusicLayer, volume: Float, immediately: Boolean) {
        val music = layer.music ?: return
        try {
            if (immediately) {
                pauseLayer(layer)
                return
            }
            val target = volume.coerceIn(0f, 1f) * layer.gain
            if (target == 0f && layer.volume == 0f) {
                pauseLayer(layer)
                return
            }
            if (target > 0f && !music.isPlaying) {
                layer.volume = 0f
                music.volume = 0f
                music.play()
            }
            if (layer.targetVolume != target || (layer.volume == 0f && target > 0f)) {
                layer.fadeStartVolume = layer.volume
                layer.fadeElapsed = 0f
                layer.targetVolume = target
            }
        } catch (error: Exception) {
            Gdx.app?.error("RippleAudio", "Unable to synchronize ${layer.path}", error)
        }
    }

    /** Smooth one-second transitions; explicit mute and application pause remain immediate. */
    fun updateAudio(dt: Float) {
        if (audioPaused || !dt.isFinite() || dt <= 0f) return
        for (layer in musicLayers) {
            val music = layer.music ?: continue
            if (layer.volume == layer.targetVolume) continue
            try {
                layer.fadeElapsed = (layer.fadeElapsed + dt).coerceAtMost(1f)
                layer.volume = if (layer.fadeElapsed == 1f) layer.targetVolume else
                    layer.fadeStartVolume + (layer.targetVolume - layer.fadeStartVolume) * layer.fadeElapsed
                music.volume = layer.volume
                if (layer.volume == 0f && layer.targetVolume == 0f) music.pause()
            } catch (error: Exception) {
                Gdx.app?.error("RippleAudio", "Unable to fade ${layer.path}", error)
            }
        }
    }

    fun pauseAllAudio() {
        audioPaused = true
        for (layer in musicLayers) pauseLayer(layer)
        stopSoundEffects()
        lastNatureFeedbackNanos = null
    }

    private fun pauseLayer(layer: MusicLayer) {
        layer.volume = 0f
        layer.targetVolume = 0f
        layer.fadeStartVolume = 0f
        layer.fadeElapsed = 0f
        try {
            layer.music?.volume = 0f
            layer.music?.pause()
        } catch (error: Exception) {
            Gdx.app?.error("RippleAudio", "Unable to pause ${layer.path}", error)
        }
    }

    private fun stopSoundEffects() {
        runCatching { ringClickSound?.stop() }
        runCatching { uiTapSound?.stop() }
        runCatching { channelConnectSound?.stop() }
        runCatching { plantBloomSound?.stop() }
        runCatching { petalRewardSound?.stop() }
        runCatching { victoryChimeSound?.stop() }
    }

    private fun canPlaySound(settings: UserSettings): Boolean =
        !audioPaused && settings.soundEnabled && settings.soundVolume > 0.01f

    private fun allowNatureFeedback(): Boolean {
        val now = nanoTime()
        val last = lastNatureFeedbackNanos
        if (last != null && now - last < 180_000_000L) return false
        lastNatureFeedbackNanos = now
        // Multiple plant/channel events during a drag should not accumulate long musical tails.
        channelConnectSound?.stop()
        plantBloomSound?.stop()
        return true
    }

    fun playRingClick(settings: UserSettings) {
        if (!canPlaySound(settings)) return
        val pitch = 0.98f + Random.nextFloat() * 0.04f
        ringClickSound?.play(settings.soundVolume.coerceIn(0f, 1f) * 0.48f, pitch, 0f)
    }

    fun playUiTap(settings: UserSettings) {
        if (!canPlaySound(settings)) return
        val pitch = 0.99f + Random.nextFloat() * 0.02f
        uiTapSound?.play(settings.soundVolume.coerceIn(0f, 1f) * 0.42f, pitch, 0f)
    }

    fun playChannelConnect(settings: UserSettings) {
        if (!canPlaySound(settings) || channelConnectSound == null || !allowNatureFeedback()) return
        channelConnectSound?.play(settings.soundVolume.coerceIn(0f, 1f) * 0.55f, 1f, 0f)
    }

    fun playPlantBloom(settings: UserSettings) {
        if (!canPlaySound(settings) || plantBloomSound == null || !allowNatureFeedback()) return
        plantBloomSound?.play(settings.soundVolume.coerceIn(0f, 1f) * 0.58f, 1f, 0f)
    }

    fun playPetalReward(settings: UserSettings) {
        if (!canPlaySound(settings)) return
        petalRewardSound?.play(settings.soundVolume.coerceIn(0f, 1f) * 0.60f, 1.0f, 0f)
    }

    fun playVictoryChime(settings: UserSettings) {
        if (!canPlaySound(settings)) return
        victoryChimeSound?.play(settings.soundVolume.coerceIn(0f, 1f) * 0.65f, 1.0f, 0f)
    }

    override fun dispose() {
        pauseAllAudio()
        textures.values.forEach { runCatching { it.dispose() } }
        textures.clear()
        generatedTextures.forEach { runCatching { it.dispose() } }
        generatedTextures.clear()
        runCatching { ringClickSound?.dispose() }
        runCatching { uiTapSound?.dispose() }
        runCatching { channelConnectSound?.dispose() }
        runCatching { plantBloomSound?.dispose() }
        runCatching { petalRewardSound?.dispose() }
        runCatching { victoryChimeSound?.dispose() }
        musicLayers.forEach { layer -> runCatching { layer.music?.dispose() } }
    }
}
