package com.ripplegrove.presentation

import com.badlogic.gdx.ApplicationAdapter
import com.badlogic.gdx.Gdx
import com.badlogic.gdx.Input
import com.badlogic.gdx.InputAdapter
import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.GL20
import com.badlogic.gdx.graphics.OrthographicCamera
import com.badlogic.gdx.graphics.g2d.BitmapFont
import com.badlogic.gdx.graphics.g2d.GlyphLayout
import com.badlogic.gdx.graphics.g2d.SpriteBatch
import com.badlogic.gdx.graphics.glutils.ShapeRenderer
import com.badlogic.gdx.math.MathUtils
import com.badlogic.gdx.math.Rectangle
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Align
import com.badlogic.gdx.utils.viewport.ExtendViewport
import com.ripplegrove.core.*
import com.ripplegrove.levels.LevelRepository
import com.ripplegrove.levels.PuzzleSolver
import com.ripplegrove.monetization.*
import com.ripplegrove.progression.*
import java.time.LocalDate
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.sin

enum class ScreenId {
    SPLASH,
    MAIN_MENU,
    REGION_MAP,
    LEVEL_SELECT,
    PLAY,
    SANCTUARY_GARDEN,
    DISCOVERY_JOURNAL,
    COSMETICS,
    DAILY_CHALLENGE,
    SETTINGS_PRIVACY,
    PRIVACY_POLICY
}

enum class ButtonStyle {
    PRIMARY_HERO,
    FEATURE_CARD,
    COMPACT_CARD,
    HUD_PILL,
    SECONDARY_PILL,
    LEVEL_NODE,
    JOURNAL_CARD
}

data class UiButton(
    val id: String,
    val bounds: Rectangle,
    val label: String,
    val subLabel: String? = null,
    val bgColor: Color,
    val accentColor: Color = DesignTokens.freshGrass,
    val enabled: Boolean = true,
    val style: ButtonStyle = ButtonStyle.FEATURE_CARD,
    val iconPath: String? = null,
    val progressRatio: Float = -1f,
    val starCount: Int = -1,
    val action: () -> Unit
)

/**
 * Main libGDX game application for Ripple Grove 2.0 — Living Rings.
 * Features zero-allocation render loops, batched NinePatch rounded UI cards,
 * miniature terrain rings, animated directional water streams, 5-stage plant growth,
 * interactive hand-guided onboarding, and real-time performance telemetry.
 */
class RippleGroveGame(
    val saveManager: SaveManager,
    val adCoordinator: RewardedAdCoordinator,
    val haptics: HapticFeedbackController = NoOpHapticController,
    val analytics: AnalyticsService = LocalDiagnosticsAnalytics { saveManager.state.settings.analyticsOptIn }
) : ApplicationAdapter() {

    private lateinit var camera: OrthographicCamera
    private lateinit var viewport: ExtendViewport
    private lateinit var shapeRenderer: ShapeRenderer
    private lateinit var batch: SpriteBatch

    // Multi-tier cohesive typography system
    private lateinit var displayFont: BitmapFont
    private lateinit var titleFont: BitmapFont
    private lateinit var sectionFont: BitmapFont
    private lateinit var bodyFont: BitmapFont
    private lateinit var captionFont: BitmapFont
    private val glyphLayout = GlyphLayout()

    val assets = AudioAndAssetPool()
    val perfMonitor = PerformanceMonitor()
    private val particles = ParticlePool(128)

    // Pre-allocated scratch colors to guarantee zero heap allocations inside render()
    private val tmpColor1 = Color()
    private val tmpColor2 = Color()
    private val tmpColor3 = Color()
    private val tmpWaterColor = Color()
    private val tmpFoamColor = Color()
    private val tmpRingColor = Color()

    // Safe-area insets in virtual units (updated by Android WindowInsets or defaults)
    var safeTopInsetVirtual: Float = DesignTokens.SAFE_TOP_DEFAULT
    var safeBottomInsetVirtual: Float = DesignTokens.SAFE_BOTTOM_DEFAULT

    var currentScreen: ScreenId = ScreenId.SPLASH
        private set

    var selectedRegion: BiomeRegion = BiomeRegion.FIRST_SPRING
        private set

    var activeSession: PuzzleSession? = null
        private set

    private var lastCompletionOutcome: LevelCompletionOutcome? = null
    private var proceduralPoolCounter: Int = 1
    private var privacyPolicyPages: List<String> = emptyList()
    private var privacyPolicyPage: Int = 0
    private val plantBurstTriggered = BooleanArray(8)
    private var focusedPlantIndex: Int = -1

    private var stateTime: Float = 0f
    private var splashTimer: Float = 0f
    private var toastMessage: String? = null
    private var toastTimer: Float = 0f

    private val activeButtons = ArrayList<UiButton>(32)
    private val touchWorld = Vector2()

    // Pointer-aware ring drag state machine
    private var activePointerId: Int = -1
    private var dragActiveRing: Int = -1
    private var dragStartWorldX: Float = 0f
    private var dragStartWorldY: Float = 0f
    private var dragPrevAngleDeg: Float = 0f
    private var dragTotalDeltaDeg: Float = 0f

    // Island center coordinates dynamically adapt to tall portrait aspect ratios
    private val islandCenterX: Float get() = viewport.worldWidth * 0.5f
    private val islandCenterY: Float get() = viewport.worldHeight * 0.50f

    private fun loadFontTier(path: String, fallbackPath: String, scale: Float): BitmapFont {
        val primary = Gdx.files.internal(path)
        val fallback = Gdx.files.internal(fallbackPath)
        val font = when {
            primary.exists() -> BitmapFont(primary)
            fallback.exists() -> BitmapFont(fallback)
            else -> BitmapFont()
        }
        font.region.texture.setFilter(
            com.badlogic.gdx.graphics.Texture.TextureFilter.Linear,
            com.badlogic.gdx.graphics.Texture.TextureFilter.Linear
        )
        font.data.setScale(scale)
        return font
    }

    override fun create() {
        camera = OrthographicCamera()
        viewport = ExtendViewport(720f, 1280f, camera)
        viewport.apply(true)

        shapeRenderer = ShapeRenderer()
        batch = SpriteBatch(1000)

        displayFont = loadFontTier("fonts/ripple_display.fnt", "fonts/ripple_font.fnt", 0.92f)
        titleFont = loadFontTier("fonts/ripple_display.fnt", "fonts/ripple_font.fnt", 0.72f)
        sectionFont = loadFontTier("fonts/ripple_display.fnt", "fonts/ripple_font.fnt", 0.56f)
        bodyFont = loadFontTier("fonts/ripple_body.fnt", "fonts/ripple_font.fnt", 0.86f)
        captionFont = loadFontTier("fonts/ripple_body.fnt", "fonts/ripple_font.fnt", 0.72f)

        assets.loadAll()
        haptics.isEnabled = saveManager.state.settings.hapticsEnabled
        analytics.logEvent("session_start")

        Gdx.input.setCatchKey(Input.Keys.BACK, true)
        Gdx.input.inputProcessor = createInputAdapter()
    }

    override fun resize(width: Int, height: Int) {
        viewport.update(width, height, true)
    }

    override fun pause() {
        saveManager.persist()
        assets.pauseAllAudio()
    }

    override fun resume() {
        assets.syncAmbience(saveManager.state.settings, currentScreen == ScreenId.PLAY)
    }

    override fun dispose() {
        saveManager.persist()
        assets.dispose()
        runCatching { shapeRenderer.dispose() }
        runCatching { batch.dispose() }
        runCatching { displayFont.dispose() }
        runCatching { titleFont.dispose() }
        runCatching { sectionFont.dispose() }
        runCatching { bodyFont.dispose() }
        runCatching { captionFont.dispose() }
    }

    fun navigateTo(screen: ScreenId) {
        currentScreen = screen
        focusedPlantIndex = -1
        dragActiveRing = -1
        activePointerId = -1
        particles.clear()
        assets.syncAmbience(saveManager.state.settings, screen == ScreenId.PLAY)
    }

    fun startLevel(level: LevelDefinition) {
        selectedRegion = level.region
        activeSession = PuzzleSession(level)
        lastCompletionOutcome = null
        for (i in plantBurstTriggered.indices) plantBurstTriggered[i] = false
        navigateTo(ScreenId.PLAY)
        analytics.logEvent("level_attempt", mapOf("levelId" to level.id.toString(), "region" to level.region.id))
    }

    private fun resetCurrentLevel(session: PuzzleSession) {
        session.reset()
        focusedPlantIndex = -1
        lastCompletionOutcome = null
        for (i in plantBurstTriggered.indices) plantBurstTriggered[i] = false
    }

    private fun recordVictoryIfNeeded(session: PuzzleSession): LevelCompletionOutcome {
        lastCompletionOutcome?.let { return it }
        val stars = session.calculateStarsEarned()
        val epochDay = LocalDate.now().toEpochDay()
        val recorded = saveManager.recordLevelCompleted(
            level = session.level,
            movesUsed = session.moveCount,
            starsEarned = stars,
            usedHints = session.hintsUsedCount > 0,
            epochDay = epochDay
        )
        lastCompletionOutcome = recorded
        analytics.logEvent(
            "level_complete",
            mapOf(
                "levelId" to session.level.id.toString(),
                "moves" to session.moveCount.toString(),
                "stars" to stars.toString()
            )
        )
        return recorded
    }

    private fun tr(key: String): String =
        Localization.get(key, saveManager.state.settings.languageCode)

    private fun showToast(text: String) {
        toastMessage = text
        toastTimer = 2.8f
    }

    override fun render() {
        val rawDt = Gdx.graphics.deltaTime
        val dt = rawDt.coerceIn(0f, 0.05f)
        assets.updateAudio(dt)
        val settings = saveManager.state.settings
        perfMonitor.recordFrame(rawDt, settings.graphicsQuality, settings.reducedMotion, currentScreen.name)
        val quality = perfMonitor.effectiveQuality(settings.graphicsQuality, settings.reducedMotion)

        stateTime += if (settings.reducedMotion) dt * 0.25f else dt

        if (toastTimer > 0f) {
            toastTimer -= dt
            if (toastTimer <= 0f) toastMessage = null
        }

        particles.update(dt)
        activeButtons.clear()

        val palette = BiomeThemes.forRegion(selectedRegion)
        Gdx.gl.glClearColor(palette.skyTop.r, palette.skyTop.g, palette.skyTop.b, 1f)
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT)

        camera.update()
        shapeRenderer.projectionMatrix = camera.combined
        batch.projectionMatrix = camera.combined

        // Paint rich sky gradient background in a single filled quad
        Gdx.gl.glEnable(GL20.GL_BLEND)
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA)
        shapeRenderer.begin(ShapeRenderer.ShapeType.Filled)
        shapeRenderer.rect(
            0f, 0f, viewport.worldWidth, viewport.worldHeight,
            palette.skyBottom, palette.skyBottom, palette.skyTop, palette.skyTop
        )
        shapeRenderer.end()

        when (currentScreen) {
            ScreenId.SPLASH -> {
                splashTimer += dt
                renderSplashScreen()
                if (splashTimer >= 1.6f) {
                    navigateTo(ScreenId.MAIN_MENU)
                }
            }
            ScreenId.MAIN_MENU -> renderMainMenuScreen(quality)
            ScreenId.REGION_MAP -> renderRegionMapScreen()
            ScreenId.LEVEL_SELECT -> renderLevelSelectScreen()
            ScreenId.PLAY -> renderPlayScreen(dt, quality)
            ScreenId.SANCTUARY_GARDEN -> renderSanctuaryScreen()
            ScreenId.DISCOVERY_JOURNAL -> renderJournalScreen()
            ScreenId.COSMETICS -> renderCosmeticsScreen()
            ScreenId.DAILY_CHALLENGE -> renderDailyChallengeScreen()
            ScreenId.SETTINGS_PRIVACY -> renderSettingsScreen()
            ScreenId.PRIVACY_POLICY -> renderPrivacyPolicyScreen()
        }

        renderButtonsAndToast()
    }

    // =========================================================================
    // SPLASH & MAIN MENU (HERO FLOATING ISLAND + HIERARCHICAL NAVIGATION DECK)
    // =========================================================================

    private fun renderSplashScreen() {
        val cx = viewport.worldWidth * 0.5f
        val cy = viewport.worldHeight * 0.54f

        batch.begin()
        // Soft water glow halos using pre-baked radial glow texture
        assets.softGlowRegion?.let { glow ->
            for (i in 3 downTo 1) {
                val pulse = if (saveManager.state.settings.reducedMotion) 0f else sin(stateTime * 2.5f - i * 0.6f) * 12f
                val r = i * 115f + pulse
                batch.setColor(0.26f, 0.80f, 0.82f, 0.22f)
                batch.draw(glow, cx - r, cy - r, r * 2f, r * 2f)
            }
        }
        batch.setColor(Color.WHITE)
        assets.getTexture("sprites/island_base_diorama.png")?.let { tex ->
            batch.draw(tex, cx - 210f, cy - 210f, 420f, 420f)
        }
        assets.getTexture("sprites/spring_fountain.png")?.let { tex ->
            batch.draw(tex, cx - 72f, cy - 64f, 144f, 144f)
        }
        assets.getTexture("sprites/tree_sakura_bloom.png")?.let { tex ->
            batch.draw(tex, cx - 155f, cy + 25f, 104f, 104f)
        }
        assets.getTexture("sprites/tree_pine_bloom.png")?.let { tex ->
            batch.draw(tex, cx + 55f, cy + 25f, 104f, 104f)
        }
        assets.getTexture("sprites/flower_lotus_bloom.png")?.let { tex ->
            batch.draw(tex, cx - 48f, cy - 155f, 96f, 96f)
        }

        drawCenteredText(displayFont, tr("app_title"), cx, cy - 255f, DesignTokens.creamText)
        drawCenteredText(titleFont, tr("app_subtitle"), cx, cy - 305f, DesignTokens.goldAccent)
        drawCenteredText(bodyFont, tr("splash_touch"), cx, 140f, DesignTokens.creamSubtle)
        batch.end()
    }

    private fun renderMainMenuScreen(quality: GraphicsQuality) {
        val state = saveManager.state
        val w = viewport.worldWidth
        val h = viewport.worldHeight
        val safeTop = safeTopInsetVirtual
        val safeBottom = safeBottomInsetVirtual
        val reducedMotion = state.settings.reducedMotion

        // Calculate responsive vertical anchors so tall 20:9 displays and compact 16:9 displays both look balanced
        val topBarY = h - safeTop - 54f
        val navDeckTopY = safeBottom + 332f
        val heroCenterY = ((topBarY - 95f) + navDeckTopY) * 0.5f + 42f
        val heroCenterX = w * 0.5f

        // Spawn gentle ambient golden pollen particles around the hero island on MEDIUM/HIGH quality
        if (!reducedMotion && quality != GraphicsQuality.LOW && MathUtils.randomBoolean(0.18f)) {
            val ang = MathUtils.random(0f, MathUtils.PI2)
            val dist = MathUtils.random(40f, 210f)
            particles.spawn(
                x = heroCenterX + cos(ang) * dist,
                y = heroCenterY + sin(ang) * dist * 0.8f,
                vx = MathUtils.random(-12f, 12f),
                vy = MathUtils.random(14f, 32f),
                radius = MathUtils.random(5f, 10f),
                maxLife = MathUtils.random(1.4f, 2.6f),
                r = DesignTokens.goldAccent.r,
                g = DesignTokens.goldAccent.g,
                b = DesignTokens.goldAccent.b,
                isGlow = true
            )
        }

        batch.begin()

        // 1. Drifting atmospheric clouds in sky
        assets.getTexture("sprites/cloud_puff.png")?.let { cloud ->
            val drift1 = if (reducedMotion) 110f else ((stateTime * 14f) % (w + 260f)) - 130f
            val drift2 = if (reducedMotion) w - 180f else ((w * 0.6f + stateTime * 9f) % (w + 260f)) - 130f
            batch.setColor(1f, 1f, 1f, 0.32f)
            batch.draw(cloud, drift1, heroCenterY + 150f, 190f, 115f)
            batch.setColor(1f, 1f, 1f, 0.24f)
            batch.draw(cloud, drift2, heroCenterY + 95f, 150f, 92f)
        }

        // 2. Top Resource Counter Pill (Petals, Hints, Total Stars)
        assets.pillNinePatch?.let { pill ->
            batch.setColor(DesignTokens.shadowDark)
            pill.draw(batch, 28f, topBarY - 5f, 412f, 54f)
            batch.setColor(DesignTokens.forestCard)
            pill.draw(batch, 28f, topBarY, 412f, 54f)
        }
        batch.setColor(Color.WHITE)
        assets.getTexture("sprites/icon_petal.png")?.let { tex ->
            batch.draw(tex, 42f, topBarY + 9f, 36f, 36f)
        }
        drawLeftText(bodyFont, "${state.flowerPetals}", 84f, topBarY + 28f, DesignTokens.creamText)

        assets.getTexture("sprites/icon_hint.png")?.let { tex ->
            batch.draw(tex, 178f, topBarY + 9f, 36f, 36f)
        }
        drawLeftText(bodyFont, "${state.hintTokens}", 220f, topBarY + 28f, DesignTokens.creamText)

        assets.getTexture("sprites/icon_star_filled.png")?.let { tex ->
            batch.draw(tex, 304f, topBarY + 9f, 36f, 36f)
        }
        drawLeftText(bodyFont, "${state.totalStarsEarned}", 346f, topBarY + 28f, DesignTokens.goldAccent)

        // 3. Hero Title Banner above floating island
        val titleY = topBarY - 42f
        drawCenteredText(displayFont, tr("app_title"), heroCenterX, titleY, DesignTokens.creamText)
        drawCenteredText(sectionFont, tr("app_subtitle"), heroCenterX, titleY - 42f, DesignTokens.goldAccent)

        // 4. Animated Hero Floating Island Diorama
        val hoverOffset = if (reducedMotion) 0f else sin(stateTime * 1.6f) * 6f
        val iy = heroCenterY + hoverOffset
        val islandSize = 476f

        // Ambient turquoise lagoon glow behind island
        assets.softGlowRegion?.let { glow ->
            val pulse = if (reducedMotion) 0f else sin(stateTime * 2.2f) * 14f
            val glowR = 265f + pulse
            batch.setColor(DesignTokens.waterTurquoise.r, DesignTokens.waterTurquoise.g, DesignTokens.waterTurquoise.b, 0.28f)
            batch.draw(glow, heroCenterX - glowR, iy - glowR * 0.85f, glowR * 2f, glowR * 1.7f)
        }

        // Sculpted 3D island cliff & grass crown
        batch.setColor(Color.WHITE)
        assets.getTexture("sprites/island_base_diorama.png")?.let { tex ->
            batch.draw(tex, heroCenterX - islandSize * 0.5f, iy - islandSize * 0.5f, islandSize, islandSize)
        }

        // Concentric water rings & shimmering channels on the hero island
        assets.softCircleRegion?.let { circ ->
            batch.setColor(DesignTokens.warmSand.r, DesignTokens.warmSand.g, DesignTokens.warmSand.b, 0.55f)
            batch.draw(circ, heroCenterX - 142f, iy - 124f, 284f, 258f)
            batch.setColor(DesignTokens.freshGrass.r, DesignTokens.freshGrass.g, DesignTokens.freshGrass.b, 0.92f)
            batch.draw(circ, heroCenterX - 126f, iy - 110f, 252f, 228f)
            batch.setColor(DesignTokens.waterTurquoise.r, DesignTokens.waterTurquoise.g, DesignTokens.waterTurquoise.b, 0.95f)
            batch.draw(circ, heroCenterX - 68f, iy - 58f, 136f, 126f)
            // Flowing water stream toward front waterfall
            val streamPulse = if (reducedMotion) 1f else 0.85f + 0.15f * sin(stateTime * 4f)
            batch.setColor(DesignTokens.waterTurquoise.r, DesignTokens.waterTurquoise.g, DesignTokens.waterTurquoise.b, streamPulse)
            batch.draw(circ, heroCenterX - 18f, iy - 178f, 36f, 132f)
            batch.setColor(DesignTokens.waterFoam.r, DesignTokens.waterFoam.g, DesignTokens.waterFoam.b, 0.85f)
            val dropY = iy - 75f - ((stateTime * 48f) % 85f)
            batch.draw(circ, heroCenterX - 9f, dropY, 18f, 18f)
        }

        batch.setColor(Color.WHITE)
        val treeSway = if (reducedMotion) 0f else sin(stateTime * 2.1f) * 3.5f
        assets.getTexture("sprites/decorative_rock.png")?.let { tex ->
            batch.draw(tex, heroCenterX - 175f, iy - 45f, 78f, 78f)
            batch.draw(tex, heroCenterX + 102f, iy - 55f, 70f, 70f)
        }
        assets.getTexture("sprites/grass_tuft.png")?.let { tex ->
            batch.draw(tex, heroCenterX - 132f, iy - 116f, 54f, 54f)
            batch.draw(tex, heroCenterX + 80f, iy - 114f, 54f, 54f)
        }
        assets.getTexture("sprites/flower_bush.png")?.let { tex ->
            batch.draw(tex, heroCenterX - 102f, iy + 60f, 64f, 64f)
            batch.draw(tex, heroCenterX + 46f, iy - 124f, 60f, 60f)
        }
        assets.getTexture("sprites/tree_pine_bloom.png")?.let { tex ->
            batch.draw(tex, heroCenterX - 156f + treeSway, iy + 4f, 114f, 114f)
        }
        assets.getTexture("sprites/tree_sakura_bloom.png")?.let { tex ->
            batch.draw(tex, heroCenterX + 46f - treeSway, iy + 8f, 118f, 118f)
        }
        assets.getTexture("sprites/spring_fountain.png")?.let { tex ->
            batch.draw(tex, heroCenterX - 58f, iy - 50f, 116f, 116f)
        }
        assets.getTexture("sprites/flower_lotus_bloom.png")?.let { tex ->
            batch.draw(tex, heroCenterX - 44f, iy - 150f, 88f, 88f)
        }
        assets.getTexture("sprites/creature_butterfly.png")?.let { tex ->
            val b1x = heroCenterX + cos(stateTime * 1.5f) * 124f
            val b1y = iy + 32f + sin(stateTime * 2.3f) * 54f
            val b2x = heroCenterX - cos(stateTime * 1.2f + 1.8f) * 102f
            val b2y = iy - 20f + sin(stateTime * 1.9f + 1.2f) * 46f
            batch.draw(tex, b1x - 22f, b1y - 22f, 44f, 44f)
            batch.draw(tex, b2x - 19f, b2y - 19f, 38f, 38f)
        }

        // Render ambient particles on Main Menu
        drawParticlesInBatch()
        batch.end()

        // 5. Top-Right Language Switcher Quick Pill
        val langLabel = if (state.settings.languageCode == "tr") "TR / EN" else "EN / TR"
        addButton(
            id = "btn_lang",
            x = w - 164f,
            y = topBarY,
            w = 136f,
            h = 54f,
            label = langLabel,
            bgColor = DesignTokens.forestElevated,
            accentColor = DesignTokens.goldAccent,
            style = ButtonStyle.HUD_PILL
        ) {
            val nextLang = if (saveManager.state.settings.languageCode == "tr") "en" else "tr"
            saveManager.updateSettings { it.copy(languageCode = nextLang) }
        }

        // 6. Prominent Hero "Continue Journey / Start Journey" CTA Button
        val nextLevelId = state.highestUnlockedLevel.coerceIn(1, LevelRepository.TOTAL_CAMPAIGN_LEVELS)
        val playTitle = if (state.completedLevels.isEmpty()) tr("menu_play_start") else tr("menu_play")
        val nextLevelRegion = LevelRepository.getCampaignLevel(nextLevelId).region
        val playSub = "${tr(nextLevelRegion.titleKey)}  •  #${nextLevelId}"

        val playBtnY = navDeckTopY - 82f
        addButton(
            id = "menu_play",
            x = 32f,
            y = playBtnY,
            w = w - 64f,
            h = 94f,
            label = playTitle,
            subLabel = playSub,
            bgColor = Color(0.18f, 0.62f, 0.44f, 1f),
            accentColor = DesignTokens.goldAccent,
            style = ButtonStyle.PRIMARY_HERO,
            iconPath = "sprites/tree_pine_bloom.png"
        ) {
            startLevel(LevelRepository.getCampaignLevel(nextLevelId))
        }

        // 7. Secondary Row: 2 Rich Feature Cards (World Biomes & Daily Island)
        val row2Y = playBtnY - 122f
        val halfCardW = (w - 80f) * 0.5f
        addButton(
            id = "menu_regions",
            x = 32f,
            y = row2Y,
            w = halfCardW,
            h = 106f,
            label = tr("menu_regions"),
            subLabel = tr("menu_regions_sub"),
            bgColor = DesignTokens.forestSurface,
            accentColor = DesignTokens.freshGrass,
            style = ButtonStyle.FEATURE_CARD,
            iconPath = "sprites/tree_sakura_bloom.png"
        ) {
            navigateTo(ScreenId.REGION_MAP)
        }

        addButton(
            id = "menu_daily",
            x = 32f + halfCardW + 16f,
            y = row2Y,
            w = halfCardW,
            h = 106f,
            label = tr("menu_daily"),
            subLabel = tr("menu_daily_sub"),
            bgColor = Color(0.16f, 0.44f, 0.48f, 1f),
            accentColor = DesignTokens.waterTurquoise,
            style = ButtonStyle.FEATURE_CARD,
            iconPath = "sprites/spring_fountain.png"
        ) {
            navigateTo(ScreenId.DAILY_CHALLENGE)
        }

        // 8. Tertiary Row: 4 Compact Icon-and-Label Dock Cards (Sanctuary, Journal, Themes, Settings)
        val dockY = safeBottom + 16f
        val dockGap = 14f
        val dockW = (w - 64f - dockGap * 3f) / 4f
        val dockH = 98f

        val dockItems = listOf(
            Triple("menu_sanctuary", tr("menu_sanctuary"), "sprites/flower_lotus_bloom.png") to ScreenId.SANCTUARY_GARDEN,
            Triple("menu_journal", tr("menu_journal"), "sprites/creature_butterfly.png") to ScreenId.DISCOVERY_JOURNAL,
            Triple("menu_cosmetics", tr("menu_cosmetics"), "sprites/crystal_spire_bloom.png") to ScreenId.COSMETICS,
            Triple("menu_settings", tr("menu_settings"), "sprites/flower_bush.png") to ScreenId.SETTINGS_PRIVACY
        )

        for ((idx, pair) in dockItems.withIndex()) {
            val (meta, targetScreen) = pair
            val (btnId, label, icon) = meta
            val dx = 32f + idx * (dockW + dockGap)
            addButton(
                id = btnId,
                x = dx,
                y = dockY,
                w = dockW,
                h = dockH,
                label = label,
                bgColor = DesignTokens.forestCard,
                accentColor = DesignTokens.warmSand,
                style = ButtonStyle.COMPACT_CARD,
                iconPath = icon
            ) {
                navigateTo(targetScreen)
            }
        }
    }

    // =========================================================================
    // ILLUSTRATED WORLD BIOMES & WINDING LEVEL SELECTION PATH
    // =========================================================================

    private fun renderRegionMapScreen() {
        val w = viewport.worldWidth
        val h = viewport.worldHeight
        val headerBottomY = renderHeaderBar(tr("menu_regions")) { navigateTo(ScreenId.MAIN_MENU) }

        val availH = headerBottomY - safeBottomInsetVirtual - 24f
        val cardGap = 18f
        val cardH = ((availH - cardGap * 5f) / 6f).coerceIn(106f, 158f)
        var y = headerBottomY - cardH - 14f

        for (region in BiomeRegion.entries) {
            val unlocked = saveManager.isRegionUnlocked(region)
            val regionLevels = LevelRepository.getLevelsForRegion(region)
            val completedInRegion = regionLevels.count { saveManager.state.completedLevels.containsKey(it.id) }
            val starsInRegion = regionLevels.sumOf { saveManager.state.completedLevels[it.id]?.starsEarned ?: 0 }
            val progressRatio = completedInRegion.toFloat() / regionLevels.size.toFloat()

            val sub = if (unlocked) {
                "${tr(region.subtitleKey)}   •   ★ $starsInRegion/30   ($completedInRegion/10)"
            } else {
                "${tr("region_locked")} (${saveManager.state.completedLevels.size}/${region.requiredCompletedLevels})"
            }
            val pal = BiomeThemes.forRegion(region)
            val bg = if (unlocked) {
                Color(
                    (pal.skyBottom.r + 0.10f).coerceAtMost(1f),
                    (pal.skyBottom.g + 0.16f).coerceAtMost(1f),
                    (pal.skyBottom.b + 0.14f).coerceAtMost(1f),
                    0.96f
                )
            } else {
                Color(0.14f, 0.22f, 0.20f, 0.85f)
            }

            addButton(
                id = "region_${region.id}",
                x = 32f,
                y = y,
                w = w - 64f,
                h = cardH,
                label = tr(region.titleKey),
                subLabel = sub,
                bgColor = bg,
                accentColor = if (unlocked) pal.cardAccent else Color(0.45f, 0.52f, 0.50f, 1f),
                enabled = unlocked,
                style = ButtonStyle.FEATURE_CARD,
                iconPath = pal.iconSprite,
                progressRatio = if (unlocked) progressRatio else -1f
            ) {
                selectedRegion = region
                navigateTo(ScreenId.LEVEL_SELECT)
            }
            y -= (cardH + cardGap)
        }
    }

    private fun renderLevelSelectScreen() {
        val w = viewport.worldWidth
        val h = viewport.worldHeight
        val pal = BiomeThemes.forRegion(selectedRegion)
        val headerBottomY = renderHeaderBar(tr(selectedRegion.titleKey)) { navigateTo(ScreenId.REGION_MAP) }

        val levels = LevelRepository.getLevelsForRegion(selectedRegion)
        val endlessCardH = 92f
        val endlessCardY = safeBottomInsetVirtual + 16f
        val pathTopY = headerBottomY - 62f
        val pathBottomY = endlessCardY + endlessCardH + 74f
        val stepY = (pathTopY - pathBottomY) / 4f

        // Compute winding path node centers (2 nodes per row snaking gracefully down the valley)
        val nodeCenters = Array(levels.size) { idx ->
            val row = idx / 2
            val isEvenRow = (row % 2 == 0)
            val colInRow = idx % 2
            val leftX = w * 0.28f
            val rightX = w * 0.72f
            val nx = if (isEvenRow) {
                if (colInRow == 0) leftX else rightX
            } else {
                if (colInRow == 0) rightX else leftX
            }
            val ny = pathTopY - row * stepY
            Vector2(nx, ny)
        }

        // Draw winding turquoise stream & stepping stones connecting the 10 island nodes
        shapeRenderer.begin(ShapeRenderer.ShapeType.Filled)
        for (i in 0 until nodeCenters.size - 1) {
            val a = nodeCenters[i]
            val b = nodeCenters[i + 1]
            val unlockedEdge = saveManager.isLevelUnlocked(levels[i + 1].id)
            shapeRenderer.color = if (unlockedEdge) pal.waterPrimary else pal.dryChannelTrough
            shapeRenderer.rectLine(a.x, a.y, b.x, b.y, 12f)
            if (unlockedEdge) {
                shapeRenderer.color = pal.waterFoam
                shapeRenderer.circle((a.x + b.x) * 0.5f, (a.y + b.y) * 0.5f, 5f, 12)
            }
        }
        shapeRenderer.end()

        // Decorate valley margins with 3D biome flora
        batch.begin()
        assets.getTexture(pal.iconSprite)?.let { tex ->
            batch.draw(tex, 26f, pathTopY - stepY * 1.5f - 36f, 76f, 76f)
            batch.draw(tex, w - 102f, pathTopY - stepY * 2.5f - 36f, 76f, 76f)
        }
        assets.getTexture("sprites/grass_tuft.png")?.let { tex ->
            batch.draw(tex, w - 92f, pathTopY - stepY * 0.5f - 24f, 52f, 52f)
            batch.draw(tex, 34f, pathTopY - stepY * 3.5f - 24f, 52f, 52f)
        }
        batch.end()

        // Add circular island level nodes
        val nodeSize = 104f
        for ((index, lvl) in levels.withIndex()) {
            val center = nodeCenters[index]
            val unlocked = saveManager.isLevelUnlocked(lvl.id)
            val rec = saveManager.state.completedLevels[lvl.id]
            val stars = rec?.starsEarned ?: 0

            val bg = when {
                rec != null -> DesignTokens.freshGrass
                unlocked -> DesignTokens.waterTurquoise
                else -> Color(0.22f, 0.30f, 0.28f, 0.9f)
            }
            val sub = when {
                rec != null -> "${tr("hud_par")} ${lvl.parMoves}"
                unlocked -> "${tr("hud_par")} ${lvl.parMoves}"
                else -> ""
            }

            addButton(
                id = "lvl_${lvl.id}",
                x = center.x - nodeSize * 0.5f,
                y = center.y - nodeSize * 0.5f,
                w = nodeSize,
                h = nodeSize,
                label = "#${lvl.id}",
                subLabel = sub,
                bgColor = bg,
                accentColor = if (unlocked && rec == null) DesignTokens.goldAccent else DesignTokens.warmSand,
                enabled = unlocked,
                style = ButtonStyle.LEVEL_NODE,
                starCount = if (rec != null) stars else if (unlocked) 0 else -1
            ) {
                startLevel(lvl)
            }
        }

        // Featured Endless Procedural Grove Portal Card at bottom
        addButton(
            id = "btn_procedural_pool",
            x = 32f,
            y = endlessCardY,
            w = w - 64f,
            h = endlessCardH,
            label = tr("btn_endless"),
            subLabel = "${tr("btn_endless_sub")}  •  Seed #${777000 + proceduralPoolCounter}",
            bgColor = Color(0.18f, 0.46f, 0.52f, 1f),
            accentColor = DesignTokens.waterTurquoise,
            style = ButtonStyle.FEATURE_CARD,
            iconPath = "sprites/spring_fountain.png"
        ) {
            val procLevel = LevelRepository.getProceduralPoolLevel(proceduralPoolCounter++, selectedRegion)
            startLevel(procLevel)
        }
    }

    // =========================================================================
    // ACTIVE GAMEPLAY RENDERER (TERRAIN RINGS, ANIMATED WATER & 5-STAGE FLORA)
    // =========================================================================

    private fun renderPlayScreen(dt: Float, quality: GraphicsQuality) {
        val session = activeSession ?: return
        val level = session.level
        val settings = saveManager.state.settings
        session.update(dt, settings.reducedMotion)

        // Ensure level completion is persisted immediately when victory triggers
        if (session.victoryTriggered && lastCompletionOutcome == null) {
            recordVictoryIfNeeded(session)
        }

        val w = viewport.worldWidth
        val h = viewport.worldHeight
        val palette = BiomeThemes.forRegion(level.region)
        val sim = session.simulation
        val highContrast = settings.highContrastMode

        // Selected cosmetics (using pre-allocated scratch colors)
        val ringCosmetic = CosmeticItem.entries.find { it.id == saveManager.state.selectedRingCosmetic }
            ?: CosmeticItem.ANCIENT_STONE
        val waterCosmetic = CosmeticItem.entries.find { it.id == saveManager.state.selectedWaterCosmetic }
            ?: CosmeticItem.PURE_SPRING

        tmpWaterColor.set(
            ((waterCosmetic.primaryColorHex shr 16) and 0xFF) / 255f,
            ((waterCosmetic.primaryColorHex shr 8) and 0xFF) / 255f,
            (waterCosmetic.primaryColorHex and 0xFF) / 255f,
            1f
        )
        tmpFoamColor.set(
            ((waterCosmetic.accentColorHex shr 16) and 0xFF) / 255f,
            ((waterCosmetic.accentColorHex shr 8) and 0xFF) / 255f,
            (waterCosmetic.accentColorHex and 0xFF) / 255f,
            1f
        )
        tmpRingColor.set(
            ((ringCosmetic.primaryColorHex shr 16) and 0xFF) / 255f,
            ((ringCosmetic.primaryColorHex shr 8) and 0xFF) / 255f,
            (ringCosmetic.primaryColorHex and 0xFF) / 255f,
            1f
        )

        val irrigatedRatio = if (level.plants.isEmpty()) 0f else {
            sim.wateredPlantIds.size.toFloat() / level.plants.size.toFloat()
        }
        tmpColor1.set(palette.drySoil).lerp(palette.fertileGrass, irrigatedRatio)

        val cx = islandCenterX
        val cy = islandCenterY
        val victoryZoom = if (session.victoryTriggered && !settings.reducedMotion) {
            1f + 0.03f * sin(min(session.victoryTimer * 2.2f, MathUtils.PI))
        } else 1f
        val maxIslandRadius = 292f * victoryZoom

        // 1. Render Sculpted 3D Floating Island Cliff Base & Ambient Water Glow in SpriteBatch
        batch.begin()
        assets.softGlowRegion?.let { glow ->
            for (i in 1..2) {
                val rippleR = maxIslandRadius + 24f + ((stateTime * 22f + i * 32f) % 68f)
                val alpha = (1f - ((rippleR - maxIslandRadius) / 96f)).coerceIn(0f, 0.25f)
                batch.setColor(tmpWaterColor.r, tmpWaterColor.g, tmpWaterColor.b, alpha)
                batch.draw(glow, cx - rippleR, cy - rippleR, rippleR * 2f, rippleR * 2f)
            }
        }
        batch.setColor(Color.WHITE)
        assets.getTexture("sprites/island_base_diorama.png")?.let { tex ->
            val baseSize = (maxIslandRadius + 46f) * 2f
            batch.draw(tex, cx - baseSize * 0.5f, cy - baseSize * 0.52f, baseSize, baseSize)
        }
        batch.end()

        // 2. Render Miniature Terrain Rings & Multi-Layer Water Channels
        Gdx.gl.glEnable(GL20.GL_BLEND)
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA)
        shapeRenderer.begin(ShapeRenderer.ShapeType.Filled)

        // Inner island meadow surface
        shapeRenderer.color = tmpColor1
        shapeRenderer.circle(cx, cy, maxIslandRadius - 12f, 44)

        val ringCount = session.ringCount
        val innerSpringRadius = 56f * victoryZoom
        val outerRingBoundary = 236f * victoryZoom
        val ringBandWidth = (outerRingBoundary - innerSpringRadius) / ringCount.toFloat()
        val channelBankWidth = if (highContrast) 22f else 18f
        val channelTroughWidth = if (highContrast) 15f else 12f
        val channelWaterWidth = if (highContrast) 13f else 10f

        val isTutorialLevel1 = (level.id == 1 && !session.victoryTriggered && session.moveCount == 0)

        for (r in ringCount - 1 downTo 0) {
            val outerR = innerSpringRadius + (r + 1) * ringBandWidth - 3.5f
            val innerR = innerSpringRadius + r * ringBandWidth + 3.5f
            val midR = (innerR + outerR) * 0.5f

            // Calculate how watered this specific ring is so its terrain greens organically!
            var wateredCountOnRing = 0
            for (sec in 0 until session.sectorCount) {
                if (sim.wateredNodes.containsKey(NodeCoord(r, sec))) wateredCountOnRing++
            }
            val ringHydration = (wateredCountOnRing.toFloat() / 2f).coerceIn(0f, 1f)

            val isSelectedOrHinted = (r == session.activeDraggedRing || r == session.lastHintedRing || (isTutorialLevel1 && r == 1))

            // Outer grass/gold rim bevel
            if (isSelectedOrHinted) {
                val pulse = if (settings.reducedMotion) 0.8f else 0.55f + 0.35f * sin(stateTime * 5f)
                tmpColor2.set(DesignTokens.goldAccent).lerp(DesignTokens.creamText, pulse * 0.5f)
                shapeRenderer.color = tmpColor2
                shapeRenderer.circle(cx, cy, outerR + 3.5f, 44)
            } else {
                tmpColor2.set(DesignTokens.warmSand).lerp(DesignTokens.freshGrass, ringHydration)
                shapeRenderer.color = tmpColor2
                shapeRenderer.circle(cx, cy, outerR + 1.8f, 44)
            }

            // Ring terrain body (transitions from warm sandstone/soil to mossy green as channels connect)
            tmpColor2.set(tmpRingColor)
            if (r % 2 == 1) tmpColor2.mul(0.90f, 0.90f, 0.90f, 1f)
            tmpColor2.lerp(palette.fertileGrass, ringHydration * 0.58f)
            if (isSelectedOrHinted) {
                tmpColor2.lerp(DesignTokens.goldAccent, 0.24f)
            }
            shapeRenderer.color = tmpColor2
            shapeRenderer.circle(cx, cy, outerR - 2f, 44)

            // Carve inner ring separator gap with dark stone bevel
            shapeRenderer.color = palette.dryChannelTrough
            shapeRenderer.circle(cx, cy, innerR + 1.5f, 40)
            shapeRenderer.color = tmpColor1
            shapeRenderer.circle(cx, cy, innerR - 1f, 40)

            // Draw channel segments and terrain pebbles on ring r
            val visualAngleOffset = session.visualAnglesDeg[r]
            val degPerSector = session.degreesPerSector
            val ringDef = level.rings[r]

            for (localSec in 0 until session.sectorCount) {
                val seg = ringDef.segments[localSec]
                val sectorAngleDeg = localSec * degPerSector + visualAngleOffset
                val rad = Math.toRadians((90.0 - sectorAngleDeg))
                val cosA = cos(rad).toFloat()
                val sinA = sin(rad).toFloat()
                val midX = cx + cosA * midR
                val midY = cy + sinA * midR

                if (seg.isEmpty) {
                    // Deterministic miniature terrain details (mossy pebbles & grass patches) on non-channel sectors
                    val hash = ((level.seed.toInt() xor (r * 31 + localSec * 17)) and 0x7FFFFFFF)
                    if (hash % 3 == 0 && quality != GraphicsQuality.LOW) {
                        shapeRenderer.color = DesignTokens.lushMoss
                        shapeRenderer.circle(midX, midY, 5.5f, 8)
                        shapeRenderer.color = DesignTokens.warmSand
                        shapeRenderer.circle(midX + 3f, midY + 2f, 3.5f, 6)
                    }
                    continue
                }

                val worldSec = ((localSec + session.currentRotations[r]) % session.sectorCount + session.sectorCount) % session.sectorCount
                val nodeDepth = sim.wateredNodes[NodeCoord(r, worldSec)]
                val isWatered = nodeDepth != null && session.visualWaterDepthProgress >= nodeDepth.toFloat() - 0.5f

                // Choose inactive channel tint (distinguishes dry vs conditional gate vs lunar channel)
                tmpColor3.set(
                    when {
                        seg.isConditionalGate && !sim.crystalGateActivated -> DesignTokens.softLavender
                        seg.isLunarChannel -> Color(0.24f, 0.44f, 0.62f, 1f)
                        else -> palette.dryChannelTrough
                    }
                )

                // Draw radial inward port with sandstone bank + carved trough + flowing water + ripple droplet
                if (seg.hasInnerPort) {
                    val inX = cx + cosA * innerR
                    val inY = cy + sinA * innerR
                    shapeRenderer.color = DesignTokens.warmSand
                    shapeRenderer.rectLine(inX, inY, midX, midY, channelBankWidth)
                    shapeRenderer.color = tmpColor3
                    shapeRenderer.rectLine(inX, inY, midX, midY, channelTroughWidth)
                    if (isWatered) {
                        shapeRenderer.color = tmpWaterColor
                        shapeRenderer.rectLine(inX, inY, midX, midY, channelWaterWidth)
                        if (!settings.reducedMotion) {
                            val flowT = (stateTime * 2.2f + r * 0.3f) % 1f
                            val fx = MathUtils.lerp(inX, midX, flowT)
                            val fy = MathUtils.lerp(inY, midY, flowT)
                            shapeRenderer.color = tmpFoamColor
                            shapeRenderer.circle(fx, fy, 3.8f, 8)
                        }
                    }
                }

                // Draw radial outward port
                if (seg.hasOuterPort) {
                    val outX = cx + cosA * outerR
                    val outY = cy + sinA * outerR
                    shapeRenderer.color = DesignTokens.warmSand
                    shapeRenderer.rectLine(midX, midY, outX, outY, channelBankWidth)
                    shapeRenderer.color = tmpColor3
                    shapeRenderer.rectLine(midX, midY, outX, outY, channelTroughWidth)
                    if (isWatered) {
                        shapeRenderer.color = tmpWaterColor
                        shapeRenderer.rectLine(midX, midY, outX, outY, channelWaterWidth)
                        if (!settings.reducedMotion) {
                            val flowT = (stateTime * 2.2f + r * 0.3f + 0.5f) % 1f
                            val fx = MathUtils.lerp(midX, outX, flowT)
                            val fy = MathUtils.lerp(midY, outY, flowT)
                            shapeRenderer.color = tmpFoamColor
                            shapeRenderer.circle(fx, fy, 3.8f, 8)
                        }
                    }
                }

                // Draw lateral Clockwise half-arc
                if (seg.connectsCw) {
                    drawRingArcSegment(
                        cx, cy, midR,
                        sectorAngleDeg,
                        sectorAngleDeg + degPerSector * 0.52f,
                        channelBankWidth,
                        channelTroughWidth,
                        channelWaterWidth,
                        tmpColor3,
                        if (isWatered) tmpWaterColor else null,
                        if (isWatered && !settings.reducedMotion) tmpFoamColor else null
                    )
                }

                // Draw lateral Counter-Clockwise half-arc
                if (seg.connectsCcw) {
                    drawRingArcSegment(
                        cx, cy, midR,
                        sectorAngleDeg - degPerSector * 0.52f,
                        sectorAngleDeg,
                        channelBankWidth,
                        channelTroughWidth,
                        channelWaterWidth,
                        tmpColor3,
                        if (isWatered) tmpWaterColor else null,
                        if (isWatered && !settings.reducedMotion) tmpFoamColor else null
                    )
                }

                // Center junction pool on segment
                shapeRenderer.color = DesignTokens.warmSand
                shapeRenderer.circle(midX, midY, if (isWatered) 10.5f else 8.5f, 14)
                shapeRenderer.color = if (isWatered) tmpWaterColor else tmpColor3
                shapeRenderer.circle(midX, midY, if (isWatered) 8.5f else 6.5f, 14)
                if (isWatered) {
                    shapeRenderer.color = tmpFoamColor
                    shapeRenderer.circle(midX, midY, 4.2f, 10)
                }

                // Crystal Resonator / Conditional Gate / Wind badge
                if (seg.isCrystalResonator) {
                    shapeRenderer.color = if (sim.crystalGateActivated) DesignTokens.softLavender else Color(0.48f, 0.32f, 0.72f, 1f)
                    shapeRenderer.circle(midX, midY, 11.5f, 6)
                } else if (seg.isConditionalGate) {
                    shapeRenderer.color = if (sim.crystalGateActivated) tmpFoamColor else Color(0.85f, 0.35f, 0.65f, 1f)
                    shapeRenderer.circle(midX, midY, 10f, 4)
                } else if (seg.hasWindPollination) {
                    shapeRenderer.color = DesignTokens.goldAccent
                    shapeRenderer.circle(midX, midY, 9.5f, 10)
                }
            }
        }

        // 3. Central Spring Pool & Output Nozzles
        shapeRenderer.color = DesignTokens.warmSand
        shapeRenderer.circle(cx, cy, innerSpringRadius + 3f, 32)
        shapeRenderer.color = tmpWaterColor
        shapeRenderer.circle(cx, cy, innerSpringRadius - 5f, 32)
        shapeRenderer.color = tmpFoamColor
        shapeRenderer.circle(cx, cy, innerSpringRadius - 18f, 24)

        for (springSec in level.springOutputSectors) {
            val angleDeg = springSec * session.degreesPerSector
            val rad = Math.toRadians((90.0 - angleDeg))
            val cosA = cos(rad).toFloat()
            val sinA = sin(rad).toFloat()
            val sx = cx + cosA * (innerSpringRadius - 10f)
            val sy = cy + sinA * (innerSpringRadius - 10f)
            val ex = cx + cosA * (innerSpringRadius + 6f)
            val ey = cy + sinA * (innerSpringRadius + 6f)
            shapeRenderer.color = DesignTokens.warmSand
            shapeRenderer.rectLine(sx, sy, ex, ey, 16f)
            shapeRenderer.color = tmpFoamColor
            shapeRenderer.rectLine(sx, sy, ex, ey, 10f)
        }

        // 4. Staged Plant Restoration Pads around Outer Shoreline
        for ((pIdx, plant) in level.plants.withIndex()) {
            val angleDeg = plant.worldSector * session.degreesPerSector
            val rad = Math.toRadians((90.0 - angleDeg))
            val cosA = cos(rad).toFloat()
            val sinA = sin(rad).toFloat()
            val px = PlantTargetLayout.plantX(cx, plant.worldSector, session.sectorCount, victoryZoom)
            val py = PlantTargetLayout.plantY(cy, plant.worldSector, session.sectorCount, victoryZoom)
            val rimX = cx + cosA * outerRingBoundary
            val rimY = cy + sinA * outerRingBoundary

            val bloom = session.plantBloomProgress[pIdx]
            val isWatered = plant.id in sim.wateredPlantIds

            // Stage 1: Water arrives visibly in the root conduit
            shapeRenderer.color = DesignTokens.warmSand
            shapeRenderer.rectLine(rimX, rimY, px, py, 15f)
            shapeRenderer.color = if (bloom > 0.05f) tmpWaterColor else palette.dryChannelTrough
            shapeRenderer.rectLine(rimX, rimY, px, py, 10f)

            // A consistent target rim separates irrigation goals from shoreline decoration.
            shapeRenderer.color = if (pIdx == focusedPlantIndex) DesignTokens.creamText
                else if (isWatered) DesignTokens.waterTurquoise else DesignTokens.goldAccent
            shapeRenderer.circle(px, py, PlantTargetLayout.PAD_RADIUS + if (pIdx == focusedPlantIndex) 6f else 3f, 32)

            // Stage 2: Soil darkens from dry sand to moist earth
            val soilStage = (bloom / 0.35f).coerceIn(0f, 1f)
            tmpColor2.set(palette.drySoil).lerp(DesignTokens.dryEarth, soilStage)
            shapeRenderer.color = tmpColor2
            shapeRenderer.circle(px, py, PlantTargetLayout.PAD_RADIUS + bloom * 2f, 32)

            // Stage 3: Fresh grass grows outward
            if (bloom > 0.22f) {
                val grassStage = ((bloom - 0.22f) / 0.45f).coerceIn(0f, 1f)
                shapeRenderer.color = palette.fertileGrass
                shapeRenderer.circle(px, py, 31f * grassStage, 24)
            }

            // Stage 4: Glowing aqua root ring
            if (bloom > 0.10f) {
                shapeRenderer.color = tmpFoamColor
                shapeRenderer.circle(px, py, 16f * bloom, 18)
            }

            // Stage 5: Trigger one-shot celebration particle burst when plant reaches full bloom
            if (bloom >= 0.75f && pIdx < plantBurstTriggered.size && !plantBurstTriggered[pIdx]) {
                plantBurstTriggered[pIdx] = true
                spawnCelebrationParticles(px, py, if (quality == GraphicsQuality.LOW) 6 else 14)
            } else if (bloom < 0.2f && pIdx < plantBurstTriggered.size) {
                plantBurstTriggered[pIdx] = false
            }
        }
        shapeRenderer.end()

        // 5. Render 3D Blender Diorama Sprites (Shoreline Props, Central Fountain, Staged Plants, Butterflies, Tutorial Hand)
        batch.begin()

        // Deterministic shoreline decorations on sectors without plants (zero-allocation indexed check)
        for (sec in 0 until session.sectorCount) {
            var hasPlant = false
            for (pIdx in 0 until level.plants.size) {
                if (level.plants[pIdx].worldSector == sec) {
                    hasPlant = true
                    break
                }
            }
            if (hasPlant) continue
            val hash = ((level.seed.toInt() xor (sec * 53)) and 0x7FFFFFFF)
            if (hash % 2 == 0) {
                val angleDeg = sec * session.degreesPerSector
                val rad = Math.toRadians((90.0 - angleDeg))
                val dx = cx + cos(rad).toFloat() * (outerRingBoundary + 26f * victoryZoom)
                val dy = cy + sin(rad).toFloat() * (outerRingBoundary + 26f * victoryZoom)
                val propPath = when (hash % 3) {
                    0 -> "sprites/grass_tuft.png"
                    1 -> "sprites/decorative_rock.png"
                    else -> "sprites/flower_bush.png"
                }
                assets.getTexture(propPath)?.let { tex ->
                    val sz = (36f + irrigatedRatio * 6f) * victoryZoom
                    batch.setColor(1f, 1f, 1f, 0.70f)
                    batch.draw(tex, dx - sz * 0.5f, dy - sz * 0.5f, sz, sz)
                    batch.setColor(Color.WHITE)
                }
            }
        }

        // Central 3D Spring Fountain
        assets.getTexture("sprites/spring_fountain.png")?.let { tex ->
            val fSize = 94f * victoryZoom
            batch.draw(tex, cx - fSize * 0.5f, cy - fSize * 0.5f, fSize, fSize)
        }

        // Staged 3D Plant Growth & Butterflies
        for ((pIdx, plant) in level.plants.withIndex()) {
            val px = PlantTargetLayout.plantX(cx, plant.worldSector, session.sectorCount, victoryZoom)
            val py = PlantTargetLayout.plantY(cy, plant.worldSector, session.sectorCount, victoryZoom)
            val bloom = session.plantBloomProgress[pIdx]
            val sway = if (settings.reducedMotion) 0f else sin(stateTime * 2.8f + pIdx) * 3f

            // Stage 3/4: Sprout grass tufts & flower bush around watered plant
            if (bloom > 0.35f) {
                val tuftScale = ((bloom - 0.35f) / 0.65f).coerceIn(0f, 1f) * 44f
                assets.getTexture("sprites/grass_tuft.png")?.let { tex ->
                    batch.draw(tex, px - 28f - tuftScale * 0.5f, py - 18f - tuftScale * 0.5f, tuftScale, tuftScale)
                }
            }
            if (bloom > 0.60f) {
                val bushScale = ((bloom - 0.60f) / 0.40f).coerceIn(0f, 1f) * 42f
                assets.getTexture("sprites/flower_bush.png")?.let { tex ->
                    batch.draw(tex, px + 22f - bushScale * 0.5f, py - 16f - bushScale * 0.5f, bushScale, bushScale)
                }
            }

            // Main plant sprite with smooth elastic bloom scale
            val spritePath = if (bloom >= 0.45f) plant.species.bloomSprite else plant.species.dormantSprite
            val elasticBounce = if (!settings.reducedMotion && bloom > 0.45f && bloom < 0.95f) sin((bloom - 0.45f) * 2f * MathUtils.PI) * 8f else 0f
            val focusScale = if (!session.victoryTriggered && pIdx == focusedPlantIndex) 1.08f else 1f
            val scale = (112f + bloom * 16f + elasticBounce) * victoryZoom * focusScale

            assets.getTexture(spritePath)?.let { tex ->
                batch.draw(tex, px - scale * 0.5f + sway, py - scale * 0.45f, scale, scale)
            }

            // Stage 5: Orbiting butterfly on restored plants
            if (bloom >= 0.82f) {
                assets.getTexture("sprites/creature_butterfly.png")?.let { bTex ->
                    val orbitA = stateTime * 2.4f + pIdx * 1.7f
                    val bx = px + cos(orbitA) * 28f
                    val by = py + 26f + sin(orbitA * 1.5f) * 14f
                    batch.draw(bTex, bx - 18f, by - 18f, 36f, 36f)
                }
            }
        }

        // Persistent shape cues remain readable without color or animation.
        batch.end()
        shapeRenderer.begin(ShapeRenderer.ShapeType.Filled)
        for ((pIdx, plant) in level.plants.withIndex()) {
            val bx = PlantTargetLayout.badgeX(cx, plant.worldSector, session.sectorCount, victoryZoom)
            val by = PlantTargetLayout.badgeY(cy, plant.worldSector, session.sectorCount, victoryZoom)
            val watered = plant.id in sim.wateredPlantIds
            val accent = if (watered) DesignTokens.waterTurquoise else DesignTokens.goldAccent
            shapeRenderer.color = if (pIdx == focusedPlantIndex) DesignTokens.creamText else accent
            shapeRenderer.circle(bx, by, PlantTargetLayout.BADGE_RADIUS + 3f, 24)
            shapeRenderer.color = DesignTokens.forestCard
            shapeRenderer.circle(bx, by, PlantTargetLayout.BADGE_RADIUS, 24)
            shapeRenderer.color = accent
            if (watered) {
                shapeRenderer.rectLine(bx - 7f, by, bx - 2f, by - 5f, 3.5f)
                shapeRenderer.rectLine(bx - 2f, by - 5f, bx + 8f, by + 6f, 3.5f)
            } else {
                shapeRenderer.circle(bx, by - 3f, 6f, 16)
                shapeRenderer.triangle(bx - 5.5f, by - 1f, bx + 5.5f, by - 1f, bx, by + 9f)
            }
            if (plant.isOptionalBonus) {
                // A small sparkle distinguishes bonus targets from required targets.
                shapeRenderer.rectLine(bx + 14f, by + 7f, bx + 14f, by + 17f, 2f)
                shapeRenderer.rectLine(bx + 9f, by + 12f, bx + 19f, by + 12f, 2f)
            }
        }
        shapeRenderer.end()
        batch.begin()

        // Batched particles
        drawParticlesInBatch()

        // 6. Interactive Guided Tutorial Hand Gesture (Section 6)
        if (isTutorialLevel1) {
            assets.getTexture("sprites/hand_cursor.png")?.let { handTex ->
                // Animate translucent hand sweeping from sector 7 (315 deg) clockwise toward sector 0 (360 deg)
                val sweepT = (stateTime * 0.85f) % 1f
                val angleDeg = MathUtils.lerp(315f, 360f, sweepT)
                val rad = Math.toRadians((90.0 - angleDeg))
                val rMid = innerSpringRadius + 1.5f * ringBandWidth
                val hx = cx + cos(rad).toFloat() * rMid
                val hy = cy + sin(rad).toFloat() * rMid

                assets.softGlowRegion?.let { glow ->
                    batch.setColor(DesignTokens.goldAccent.r, DesignTokens.goldAccent.g, DesignTokens.goldAccent.b, 0.45f)
                    batch.draw(glow, hx - 44f, hy - 44f, 88f, 88f)
                }
                batch.setColor(1f, 1f, 1f, 0.92f)
                batch.draw(handTex, hx - 24f, hy - 58f, 68f, 68f)
                batch.setColor(Color.WHITE)
            }
        }

        // 7. Compact Polished Gameplay HUD (Section 5.1)
        val topY = h - safeTopInsetVirtual - 54f
        val levelLabel = when {
            level.isDailyChallenge -> tr("menu_daily")
            level.isProcedural -> "Endless #${level.id - 1000}"
            else -> "${tr(level.region.titleKey)}  •  #${level.id}"
        }

        // Center Title Pill
        assets.pillNinePatch?.let { pill ->
            batch.setColor(DesignTokens.forestCard)
            pill.draw(batch, w * 0.5f - 178f, topY, 356f, 52f)
        }
        drawCenteredText(sectionFont, levelLabel, w * 0.5f, topY + 26f, DesignTokens.creamText)

        // Sub-Header Counter Pill (Moves / Par | Petals | Hints)
        val subHudY = topY - 58f
        assets.pillNinePatch?.let { pill ->
            batch.setColor(0.08f, 0.24f, 0.20f, 0.88f)
            pill.draw(batch, w * 0.5f - 280f, subHudY, 560f, 46f)
        }
        drawCenteredText(
            captionFont,
            "${tr("hud_moves")}: ${session.moveCount} (${tr("hud_par")} ${level.parMoves})    •    " +
                "${tr("hud_petals")}: ${saveManager.state.flowerPetals}    •    ${tr("hud_hints")}: ${saveManager.state.hintTokens}",
            w * 0.5f,
            subHudY + 23f,
            DesignTokens.goldAccent
        )

        // Contextual Tutorial / Region Mechanic Banner (dismissed once victory triggers)
        if (!session.victoryTriggered) {
            val tutKey = if (isTutorialLevel1) "tut_step1_prompt" else level.tutorialKey
            if (tutKey != null) {
                val bannerY = subHudY - 72f
                assets.cardNinePatch?.let { card ->
                    batch.setColor(0.10f, 0.28f, 0.24f, 0.88f)
                    card.draw(batch, 32f, bannerY, w - 64f, 64f)
                }
                batch.setColor(Color.WHITE)
                captionFont.color = DesignTokens.creamText
                captionFont.draw(batch, tr(tutKey), 48f, bannerY + 49f, w - 96f, Align.center, true)
            }
            renderPlantGuide(session, cx, cy)
        }
        batch.end()

        // Top Left Back & Top Right Reset Compact Pills
        addButton(
            id = "btn_play_back",
            x = 24f,
            y = topY,
            w = 112f,
            h = 52f,
            label = tr("btn_back"),
            bgColor = DesignTokens.forestCard,
            accentColor = DesignTokens.warmSand,
            style = ButtonStyle.HUD_PILL
        ) {
            if (level.isDailyChallenge) navigateTo(ScreenId.DAILY_CHALLENGE)
            else navigateTo(ScreenId.LEVEL_SELECT)
        }

        addButton(
            id = "btn_play_reset",
            x = w - 136f,
            y = topY,
            w = 112f,
            h = 52f,
            label = tr("btn_reset"),
            bgColor = DesignTokens.forestCard,
            accentColor = DesignTokens.warmSand,
            style = ButtonStyle.HUD_PILL
        ) {
            resetCurrentLevel(session)
        }

        // Bottom Controls or Sequenced Victory Celebration Overlay
        if (!session.victoryTriggered) {
            renderActivePlayBottomControls(session)
        } else if (session.victoryTimer >= 0.42f || settings.reducedMotion) {
            renderVictoryOverlay(session)
        }
    }

    /** Target inspection never changes rotations, moves, hints, or progression. */
    private fun renderPlantGuide(session: PuzzleSession, cx: Float, cy: Float) {
        val w = viewport.worldWidth
        val cardY = cy - 466f
        var requiredCount = 0
        var wateredCount = 0
        for (plant in session.level.plants) {
            if (!plant.isOptionalBonus) {
                requiredCount++
                if (plant.id in session.simulation.wateredPlantIds) wateredCount++
            }
        }
        assets.cardNinePatch?.let { card ->
            batch.setColor(0.06f, 0.20f, 0.17f, 0.97f)
            card.draw(batch, 36f, cardY, w - 72f, 110f)
        }
        batch.setColor(Color.WHITE)
        drawCenteredText(sectionFont, "${tr("plants_watered")}: $wateredCount / $requiredCount", cx, cardY + 87f, DesignTokens.creamText)
        val focused = session.level.plants.getOrNull(focusedPlantIndex)
        if (focused != null) {
            val watered = focused.id in session.simulation.wateredPlantIds
            val statusKey = if (watered) "plant_watered" else "plant_needs_water"
            val bonus = if (focused.isOptionalBonus) " • ${tr("plant_bonus")}" else ""
            drawCenteredText(bodyFont, tr(focused.species.nameKey), cx, cardY + 56f, DesignTokens.creamText)
            drawCenteredText(captionFont, tr(statusKey) + bonus, cx, cardY + 25f, if (watered) DesignTokens.waterTurquoise else DesignTokens.goldAccent)
        } else {
            drawCenteredText(captionFont, tr("plants_goal_help"), cx, cardY + 55f, DesignTokens.goldAccent)
            drawCenteredText(captionFont, tr("plants_tap_help"), cx, cardY + 25f, DesignTokens.creamText)
        }
    }

    private fun drawRingArcSegment(
        cx: Float,
        cy: Float,
        radius: Float,
        startDegClockwiseFromNorth: Float,
        endDegClockwiseFromNorth: Float,
        bankWidth: Float,
        troughWidth: Float,
        waterWidth: Float,
        troughColor: Color,
        waterColor: Color?,
        foamColor: Color?
    ) {
        val steps = 6
        for (i in 0 until steps) {
            val t0 = i.toFloat() / steps
            val t1 = (i + 1).toFloat() / steps
            val a0 = Math.toRadians(90.0 - MathUtils.lerp(startDegClockwiseFromNorth, endDegClockwiseFromNorth, t0))
            val a1 = Math.toRadians(90.0 - MathUtils.lerp(startDegClockwiseFromNorth, endDegClockwiseFromNorth, t1))
            val x0 = cx + cos(a0).toFloat() * radius
            val y0 = cy + sin(a0).toFloat() * radius
            val x1 = cx + cos(a1).toFloat() * radius
            val y1 = cy + sin(a1).toFloat() * radius
            shapeRenderer.color = DesignTokens.warmSand
            shapeRenderer.rectLine(x0, y0, x1, y1, bankWidth)
            shapeRenderer.color = troughColor
            shapeRenderer.rectLine(x0, y0, x1, y1, troughWidth)
            if (waterColor != null) {
                shapeRenderer.color = waterColor
                shapeRenderer.rectLine(x0, y0, x1, y1, waterWidth)
            }
        }
        if (foamColor != null) {
            val flowT = (stateTime * 1.8f) % 1f
            val aMid = Math.toRadians(90.0 - MathUtils.lerp(startDegClockwiseFromNorth, endDegClockwiseFromNorth, flowT))
            shapeRenderer.color = foamColor
            shapeRenderer.circle(cx + cos(aMid).toFloat() * radius, cy + sin(aMid).toFloat() * radius, 3.6f, 8)
        }
    }

    private fun renderActivePlayBottomControls(session: PuzzleSession) {
        val w = viewport.worldWidth
        val settings = saveManager.state.settings
        val hintTokens = saveManager.state.hintTokens
        val bottomY = safeBottomInsetVirtual + 20f

        // Left primary Hint action pill
        val hintW = w - 256f
        if (hintTokens > 0) {
            addButton(
                id = "btn_use_hint",
                x = 32f,
                y = bottomY,
                w = hintW,
                h = 68f,
                label = "${tr("btn_hint")} ($hintTokens)",
                bgColor = DesignTokens.forestSurface,
                accentColor = DesignTokens.waterTurquoise,
                style = ButtonStyle.FEATURE_CARD,
                iconPath = "sprites/icon_hint.png"
            ) {
                val solved = PuzzleSolver.solve(session.level, session.currentRotations)
                if (solved.optimalRotations != null && saveManager.consumeHintToken()) {
                    val outcome = applyHintToSession(session, solved.optimalRotations)
                    handleRotationFeedback(outcome)
                    analytics.logEvent("hint_used", mapOf("levelId" to session.level.id.toString(), "source" to "token"))
                }
            }
        } else {
            addButton(
                id = "btn_hint_empty",
                x = 32f,
                y = bottomY,
                w = hintW,
                h = 68f,
                label = tr("hint_empty"),
                subLabel = tr("hint_earn_info"),
                bgColor = DesignTokens.forestCard,
                accentColor = DesignTokens.warmSand,
                enabled = false,
                style = ButtonStyle.FEATURE_CARD,
                iconPath = "sprites/icon_hint.png"
            ) {}
        }

        // Right compact Accessibility Control Style toggle pill (Drag vs Tap)
        val modeLabel = if (settings.tapToRotateMode) tr("mode_tap") else tr("mode_drag")
        addButton(
            id = "btn_play_mode",
            x = w - 208f,
            y = bottomY,
            w = 176f,
            h = 68f,
            label = modeLabel,
            bgColor = DesignTokens.forestCard,
            accentColor = DesignTokens.warmSand,
            style = ButtonStyle.HUD_PILL
        ) {
            saveManager.updateSettings { it.copy(tapToRotateMode = !it.tapToRotateMode) }
        }
    }

    private fun applyHintToSession(session: PuzzleSession, optimalRotations: IntArray): RotationOutcome {
        val ringIdx = session.applySingleRingHint(optimalRotations)
        if (ringIdx >= 0 && session.simulation.isVictory) {
            return RotationOutcome.VICTORY
        }
        return RotationOutcome.CHANNEL_CONNECTED
    }

    // =========================================================================
    // SEQUENCED VICTORY CELEBRATION PANEL (SECTION 7)
    // =========================================================================

    private fun renderVictoryOverlay(session: PuzzleSession) {
        val w = viewport.worldWidth
        val outcome = recordVictoryIfNeeded(session)
        val cardBottomY = safeBottomInsetVirtual + 14f
        val cardH = 368f

        batch.begin()
        // Rounded celebratory bottom card with soft shadow
        assets.cardNinePatch?.let { card ->
            batch.setColor(DesignTokens.shadowDark)
            card.draw(batch, 24f, cardBottomY - 8f, w - 48f, cardH)
            batch.setColor(0.08f, 0.24f, 0.20f, 0.97f)
            card.draw(batch, 24f, cardBottomY, w - 48f, cardH)
        }
        batch.setColor(Color.WHITE)

        // Sequential animated 3D Stars at top of Victory Card
        val starY = cardBottomY + cardH - 46f
        for (s in 0 until 3) {
            val earned = s < outcome.starsEarned
            val appearTime = 0.45f + s * 0.14f
            val progress = ((session.victoryTimer - appearTime) / 0.25f).coerceIn(0f, 1f)
            val bounce = if (progress in 0.01f..0.99f) 1f + 0.25f * sin(progress * MathUtils.PI) else 1f
            val sz = 44f * bounce
            val sx = w * 0.5f + (s - 1) * 56f - sz * 0.5f
            val texPath = if (earned) "sprites/icon_star_filled.png" else "sprites/icon_star_empty.png"
            assets.getTexture(texPath)?.let { tex ->
                batch.draw(tex, sx, starY - sz * 0.5f, sz, sz)
            }
        }

        drawCenteredText(titleFont, tr("victory_title"), w * 0.5f, cardBottomY + cardH - 92f, DesignTokens.goldAccent)

        // Explicit transparent breakdown of Level Petals vs Achievement Bonus Petals
        val rewardLine = buildString {
            append("${tr("victory_petals_earned")} +${outcome.basePetalsAwarded} ${tr("hud_petals")}")
            if (outcome.achievementPetalsAwarded > 0) {
                append("   •   ${tr("victory_ach_bonus")} +${outcome.achievementPetalsAwarded}")
            } else if (outcome.newlyDiscoveredIds.isNotEmpty()) {
                append("   •   ${tr("victory_new_discovery")}")
            }
        }
        drawCenteredText(captionFont, rewardLine, w * 0.5f, cardBottomY + cardH - 128f, DesignTokens.creamText)
        batch.end()

        // Primary NEXT ISLAND button — always prominent and immediately available without ads
        addButton(
            id = "btn_victory_next",
            x = 44f,
            y = cardBottomY + 132f,
            w = w - 88f,
            h = 70f,
            label = tr("btn_next_level"),
            bgColor = Color(0.18f, 0.64f, 0.46f, 1f),
            accentColor = DesignTokens.goldAccent,
            style = ButtonStyle.PRIMARY_HERO,
            iconPath = "sprites/tree_pine_bloom.png"
        ) {
            if (session.level.isDailyChallenge) {
                navigateTo(ScreenId.MAIN_MENU)
            } else if (session.level.isProcedural) {
                startLevel(LevelRepository.getProceduralPoolLevel(proceduralPoolCounter++, selectedRegion))
            } else {
                val nextId = (session.level.id + 1).coerceAtMost(LevelRepository.TOTAL_CAMPAIGN_LEVELS)
                startLevel(LevelRepository.getCampaignLevel(nextId))
            }
        }

        // Replay & Biomes buttons at bottom of Victory Card
        val halfW = (w - 104f) * 0.5f
        addButton(
            id = "btn_victory_replay",
            x = 44f,
            y = cardBottomY + 12f,
            w = halfW,
            h = 48f,
            label = tr("btn_replay"),
            bgColor = DesignTokens.forestSurface,
            accentColor = DesignTokens.warmSand,
            style = ButtonStyle.HUD_PILL
        ) {
            resetCurrentLevel(session)
        }
        addButton(
            id = "btn_victory_map",
            x = 44f + halfW + 16f,
            y = cardBottomY + 12f,
            w = halfW,
            h = 48f,
            label = tr("btn_map"),
            bgColor = DesignTokens.forestSurface,
            accentColor = DesignTokens.warmSand,
            style = ButtonStyle.HUD_PILL
        ) {
            navigateTo(ScreenId.LEVEL_SELECT)
        }
    }

    // =========================================================================
    // PERSISTENT SANCTUARY GARDEN, JOURNAL, COSMETICS, DAILY & SETTINGS
    // =========================================================================

    private fun renderSanctuaryScreen() {
        val w = viewport.worldWidth
        val h = viewport.worldHeight
        val headerBottomY = renderHeaderBar(tr("sanctuary_title")) { navigateTo(ScreenId.MAIN_MENU) }

        val unlockedIds = saveManager.state.unlockedSanctuaryElements
        val variant = saveManager.state.sanctuaryLayoutVariant
        val cx = w * 0.5f
        val cy = headerBottomY - 242f

        batch.begin()
        captionFont.color = DesignTokens.creamSubtle
        captionFont.draw(batch, tr("sanctuary_subtitle"), 40f, headerBottomY - 8f, w - 80f, Align.center, true)
        batch.setColor(Color.WHITE)

        // Render 3D sculpted Sanctuary Island diorama
        assets.softGlowRegion?.let { glow ->
            batch.setColor(DesignTokens.waterTurquoise.r, DesignTokens.waterTurquoise.g, DesignTokens.waterTurquoise.b, 0.25f)
            batch.draw(glow, cx - 205f, cy - 175f, 410f, 350f)
        }
        batch.setColor(Color.WHITE)
        assets.getTexture("sprites/island_base_diorama.png")?.let { tex ->
            batch.draw(tex, cx - 180f, cy - 180f, 360f, 360f)
        }

        val rotRad = variant * (Math.PI * 2.0 / 3.0)
        val placements = listOf(
            Triple(SanctuaryElement.SPRING_HEART, 0f, 0f),
            Triple(SanctuaryElement.MOSS_BOULDERS, -98f, -50f),
            Triple(SanctuaryElement.EMERALD_PINES, -84f, 60f),
            Triple(SanctuaryElement.LOTUS_LAGOON, 74f, -60f),
            Triple(SanctuaryElement.GOLDEN_BUTTERFLIES, 32f, 46f),
            Triple(SanctuaryElement.SAKURA_PAVILION, 84f, 60f),
            Triple(SanctuaryElement.LUMINOUS_MUSHROOMS, -115f, 5f),
            Triple(SanctuaryElement.CRYSTAL_OBELISKS, 115f, 5f),
            Triple(SanctuaryElement.ANCIENT_WORLD_TREE, 0f, 92f)
        )
        for ((elem, ox, oy) in placements) {
            if (elem.id in unlockedIds) {
                val rx = if (elem == SanctuaryElement.SPRING_HEART) 0f else (ox * cos(rotRad) - oy * sin(rotRad)).toFloat()
                val ry = if (elem == SanctuaryElement.SPRING_HEART) 0f else (ox * sin(rotRad) + oy * cos(rotRad)).toFloat() * 0.85f
                assets.getTexture(elem.spritePath)?.let { tex ->
                    batch.draw(tex, cx + rx - 42f, cy + ry - 42f, 84f, 84f)
                }
            }
        }
        batch.end()

        // Button to arrange/rotate Sanctuary Garden layout
        addButton(
            id = "btn_sanctuary_arrange",
            x = w * 0.5f - 195f,
            y = cy - 218f,
            w = 390f,
            h = 48f,
            label = "${tr("sanctuary_arrange_btn")} (#${variant + 1})",
            bgColor = DesignTokens.forestElevated,
            accentColor = DesignTokens.goldAccent,
            style = ButtonStyle.HUD_PILL
        ) {
            saveManager.cycleSanctuaryLayout()
        }

        // List Sanctuary elements that can be unlocked early with Petals or viewed
        var listY = cy - 302f
        for (elem in SanctuaryElement.entries.take(5)) {
            val isOwned = elem.id in unlockedIds
            val label = tr(elem.titleKey)
            val sub = if (isOwned) "${tr("journal_unlocked")} ✓"
            else tr("sanc_unlock_requirement")
                .replace("{levels}", elem.requiredCompletedLevels.toString())
                .replace("{petals}", elem.optionalPetalUnlockCost.toString())

            addButton(
                id = "sanc_${elem.id}",
                x = 32f,
                y = listY,
                w = w - 64f,
                h = 72f,
                label = label,
                subLabel = sub,
                bgColor = if (isOwned) DesignTokens.forestSurface else DesignTokens.forestCard,
                accentColor = if (isOwned) DesignTokens.freshGrass else DesignTokens.warmSand,
                style = ButtonStyle.FEATURE_CARD,
                iconPath = elem.spritePath
            ) {
                if (!isOwned) {
                    if (saveManager.unlockSanctuaryElementWithPetals(elem)) {
                        assets.playPlantBloom(saveManager.state.settings)
                    }
                }
            }
            listY -= 82f
        }

    }

    private fun renderJournalScreen() {
        val w = viewport.worldWidth
        val headerBottomY = renderHeaderBar(tr("journal_title")) { navigateTo(ScreenId.MAIN_MENU) }

        val discovered = saveManager.state.discoveredSpeciesIds
        var y = headerBottomY - 140f

        for (flora in PlantSpecies.entries) {
            val isUnlocked = flora.id in discovered
            val name = tr(flora.nameKey)
            val desc = if (isUnlocked) tr(flora.descKey) else tr("journal_locked")

            addButton(
                id = "journal_${flora.id}",
                x = 32f,
                y = y,
                w = w - 64f,
                h = 128f,
                label = name,
                subLabel = desc,
                bgColor = if (isUnlocked) DesignTokens.forestSurface else DesignTokens.forestCard,
                accentColor = if (isUnlocked) DesignTokens.freshGrass else DesignTokens.warmSand,
                style = ButtonStyle.JOURNAL_CARD,
                iconPath = if (isUnlocked) flora.bloomSprite else flora.dormantSprite
            ) {}
            y -= 140f
        }

        // Achievements progress summary at bottom
        val achCount = saveManager.state.unlockedAchievements.size
        val totalAch = AchievementDef.entries.size
        batch.begin()
        drawCenteredText(
            bodyFont,
            "${tr("journal_achievements")}: $achCount / $totalAch   •   ${tr("journal_species")}: ${discovered.size} / ${PlantSpecies.entries.size + CreatureSpecies.entries.size}",
            w * 0.5f,
            safeBottomInsetVirtual + 42f,
            DesignTokens.goldAccent
        )
        batch.end()
    }

    private fun renderCosmeticsScreen() {
        val w = viewport.worldWidth
        val headerBottomY = renderHeaderBar(tr("cosmetics_title")) { navigateTo(ScreenId.MAIN_MENU) }

        val state = saveManager.state
        var y = headerBottomY - 102f
        for (item in CosmeticItem.entries.take(8)) {
            val isUnlocked = item.id in state.unlockedCosmetics
            val isEquipped = item.id == state.selectedRingCosmetic || item.id == state.selectedWaterCosmetic
            val statusText = when {
                isEquipped -> tr("cosmetic_equipped")
                isUnlocked -> tr("cosmetic_owned")
                else -> "${item.petalCost} ${tr("hud_petals")}"
            }
            val icon = if (item.category == CosmeticCategory.RING_MATERIAL) "sprites/decorative_rock.png" else "sprites/icon_hint.png"

            addButton(
                id = "cos_${item.id}",
                x = 32f,
                y = y,
                w = w - 64f,
                h = 88f,
                label = tr(item.titleKey),
                subLabel = statusText,
                bgColor = if (isEquipped) Color(0.18f, 0.54f, 0.42f, 1f)
                else if (isUnlocked) DesignTokens.forestSurface
                else DesignTokens.forestCard,
                accentColor = if (isEquipped) DesignTokens.goldAccent else DesignTokens.waterTurquoise,
                style = ButtonStyle.FEATURE_CARD,
                iconPath = icon
            ) {
                if (saveManager.unlockOrSelectCosmetic(item)) {
                    assets.playPetalReward(saveManager.state.settings)
                }
            }
            y -= 100f
        }
    }

    private fun renderDailyChallengeScreen() {
        val w = viewport.worldWidth
        val h = viewport.worldHeight
        val headerBottomY = renderHeaderBar(tr("daily_title")) { navigateTo(ScreenId.MAIN_MENU) }

        val todayEpoch = LocalDate.now().toEpochDay()
        val isCompletedToday = todayEpoch in saveManager.state.completedDailyEpochDays
        val dailyLevel = LevelRepository.getDailyChallenge(todayEpoch)

        val cx = w * 0.5f
        val cy = h * 0.52f

        batch.begin()
        drawCenteredText(sectionFont, "Date Seed #${todayEpoch}", cx, headerBottomY - 32f, DesignTokens.goldAccent)
        drawCenteredText(captionFont, tr("daily_subtitle"), cx, headerBottomY - 70f, DesignTokens.creamSubtle)
        drawCenteredText(
            bodyFont,
            if (isCompletedToday) tr("daily_completed") else tr("daily_reward_info"),
            cx,
            headerBottomY - 115f,
            DesignTokens.freshGrass
        )
        assets.getTexture("sprites/island_base_diorama.png")?.let { tex ->
            batch.draw(tex, cx - 185f, cy - 185f, 370f, 370f)
        }
        assets.getTexture("sprites/spring_fountain.png")?.let { tex ->
            batch.draw(tex, cx - 72f, cy - 62f, 144f, 144f)
        }
        assets.getTexture("sprites/tree_sakura_bloom.png")?.let { tex ->
            batch.draw(tex, cx - 135f, cy + 12f, 92f, 92f)
        }
        assets.getTexture("sprites/tree_pine_bloom.png")?.let { tex ->
            batch.draw(tex, cx + 45f, cy + 12f, 92f, 92f)
        }
        batch.end()

        addButton(
            id = "btn_play_daily_now",
            x = 44f,
            y = safeBottomInsetVirtual + 48f,
            w = w - 88f,
            h = 84f,
            label = tr("daily_play_btn"),
            subLabel = "${tr(dailyLevel.region.titleKey)}  •  ${dailyLevel.ringCount} Rings",
            bgColor = Color(0.18f, 0.62f, 0.46f, 1f),
            accentColor = DesignTokens.goldAccent,
            style = ButtonStyle.PRIMARY_HERO,
            iconPath = "sprites/spring_fountain.png"
        ) {
            startLevel(dailyLevel)
        }
    }

    private fun renderSettingsScreen() {
        val w = viewport.worldWidth
        val headerBottomY = renderHeaderBar(tr("settings_title")) { navigateTo(ScreenId.MAIN_MENU) }

        val s = saveManager.state.settings
        fun onOff(v: Boolean) = if (v) tr("setting_on") else tr("setting_off")

        var y = headerBottomY - 82f
        val step = 76f
        val btnH = 66f

        addButton("set_sound", 32f, y, w - 64f, btnH, "${tr("setting_sound")}: ${onOff(s.soundEnabled)}", DesignTokens.forestSurface) {
            saveManager.updateSettings { it.copy(soundEnabled = !it.soundEnabled) }
            assets.syncAmbience(saveManager.state.settings, false)
        }
        y -= step

        addButton("set_music", 32f, y, w - 64f, btnH, "${tr("setting_music")}: ${onOff(s.musicEnabled)}", DesignTokens.forestSurface) {
            saveManager.updateSettings { it.copy(musicEnabled = !it.musicEnabled) }
            assets.syncAmbience(saveManager.state.settings, false)
        }
        y -= step

        addButton("set_haptics", 32f, y, w - 64f, btnH, "${tr("setting_haptics")}: ${onOff(s.hapticsEnabled)}", DesignTokens.forestSurface) {
            saveManager.updateSettings { it.copy(hapticsEnabled = !it.hapticsEnabled) }
            haptics.isEnabled = saveManager.state.settings.hapticsEnabled
        }
        y -= step

        addButton("set_motion", 32f, y, w - 64f, btnH, "${tr("setting_reduced_motion")}: ${onOff(s.reducedMotion)}", DesignTokens.forestSurface) {
            saveManager.updateSettings { it.copy(reducedMotion = !it.reducedMotion) }
        }
        y -= step

        addButton("set_contrast", 32f, y, w - 64f, btnH, "${tr("setting_high_contrast")}: ${onOff(s.highContrastMode)}", DesignTokens.forestSurface) {
            saveManager.updateSettings { it.copy(highContrastMode = !it.highContrastMode) }
        }
        y -= step

        addButton("set_quality", 32f, y, w - 64f, btnH, "${tr("setting_quality")}: ${s.graphicsQuality.name}", DesignTokens.forestSurface) {
            val entries = GraphicsQuality.entries
            val nextQ = entries[(s.graphicsQuality.ordinal + 1) % entries.size]
            saveManager.updateSettings { it.copy(graphicsQuality = nextQ) }
        }
        y -= step

        val ctrlMode = if (s.tapToRotateMode) tr("mode_tap") else tr("mode_drag")
        addButton("set_ctrl", 32f, y, w - 64f, btnH, "${tr("setting_control_mode")}: $ctrlMode", DesignTokens.forestSurface) {
            saveManager.updateSettings { it.copy(tapToRotateMode = !it.tapToRotateMode) }
        }
        y -= step

        val langName = if (s.languageCode == "tr") "Türkçe (TR)" else "English (EN)"
        addButton("set_lang", 32f, y, w - 64f, btnH, "${tr("setting_language")}: $langName", DesignTokens.forestElevated) {
            val next = if (saveManager.state.settings.languageCode == "tr") "en" else "tr"
            saveManager.updateSettings { it.copy(languageCode = next) }
        }
        y -= step

        addButton("set_replay_tut", 32f, y, w - 64f, btnH, tr("setting_replay_tutorial"), Color(0.18f, 0.48f, 0.42f, 1f)) {
            startLevel(LevelRepository.getCampaignLevel(1))
        }
        y -= step

        addButton("set_privacy_policy", 32f, y, w - 64f, btnH, tr("setting_privacy_btn"), DesignTokens.forestElevated) {
            openPrivacyPolicy()
        }

        batch.begin()
        captionFont.color = DesignTokens.creamSubtle
        captionFont.draw(
            batch,
            tr("privacy_summary"),
            36f,
            safeBottomInsetVirtual + 64f,
            w - 72f,
            Align.center,
            true
        )
        batch.end()
    }

    private fun openPrivacyPolicy() {
        val lang = if (saveManager.state.settings.languageCode.startsWith("tr")) "tr" else "en"
        privacyPolicyPages = Gdx.files.internal("privacy/privacy-policy-$lang.txt")
            .readString("UTF-8")
            .split("\n---\n")
            .map { it.trim() }
        privacyPolicyPage = 0
        navigateTo(ScreenId.PRIVACY_POLICY)
    }

    private fun renderPrivacyPolicyScreen() {
        val w = viewport.worldWidth
        val headerBottomY = renderHeaderBar(tr("privacy_policy_title")) {
            navigateTo(ScreenId.SETTINGS_PRIVACY)
        }
        val cardBottom = safeBottomInsetVirtual + 112f
        batch.begin()
        assets.cardNinePatch?.let { card ->
            batch.setColor(DesignTokens.forestSurface)
            card.draw(batch, 24f, cardBottom, w - 48f, headerBottomY - cardBottom - 12f)
        }
        batch.setColor(Color.WHITE)
        bodyFont.color = DesignTokens.creamText
        bodyFont.draw(
            batch,
            privacyPolicyPages.getOrElse(privacyPolicyPage) { "" },
            48f,
            headerBottomY - 42f,
            w - 96f,
            Align.left,
            true
        )
        drawCenteredText(
            captionFont,
            "${privacyPolicyPage + 1} / ${privacyPolicyPages.size}",
            w * 0.5f,
            safeBottomInsetVirtual + 98f,
            DesignTokens.creamSubtle
        )
        batch.end()

        val buttonWidth = (w - 80f) * 0.5f
        addButton(
            "privacy_previous", 32f, safeBottomInsetVirtual + 18f, buttonWidth, 58f,
            tr("privacy_previous"), DesignTokens.forestCard,
            enabled = privacyPolicyPage > 0, style = ButtonStyle.SECONDARY_PILL
        ) {
            privacyPolicyPage--
        }
        addButton(
            "privacy_next", 48f + buttonWidth, safeBottomInsetVirtual + 18f, buttonWidth, 58f,
            tr("privacy_next"), DesignTokens.forestElevated,
            enabled = privacyPolicyPage < privacyPolicyPages.lastIndex, style = ButtonStyle.SECONDARY_PILL
        ) {
            privacyPolicyPage++
        }
    }

    // =========================================================================
    // REUSABLE UI HEADER, BATCHED NINEPATCH CARDS & INPUT STATE MACHINE
    // =========================================================================

    /**
     * Renders a non-overlapping top header bar with a Back pill and Screen Title.
     * Returns the Y coordinate directly below the header bar where content may safely begin.
     */
    private fun renderHeaderBar(title: String, onBack: () -> Unit): Float {
        val w = viewport.worldWidth
        val h = viewport.worldHeight
        val headerY = h - safeTopInsetVirtual - 58f

        addButton(
            id = "btn_header_back",
            x = 28f,
            y = headerY,
            w = 118f,
            h = 52f,
            label = tr("btn_back"),
            bgColor = DesignTokens.forestCard,
            accentColor = DesignTokens.warmSand,
            style = ButtonStyle.HUD_PILL
        ) {
            onBack()
        }

        batch.begin()
        drawCenteredText(titleFont, title, w * 0.5f + 36f, headerY + 26f, DesignTokens.creamText)
        batch.end()

        return headerY - 14f
    }

    private fun addButton(
        id: String,
        x: Float,
        y: Float,
        w: Float,
        h: Float,
        label: String,
        bgColor: Color,
        subLabel: String? = null,
        accentColor: Color = DesignTokens.freshGrass,
        enabled: Boolean = true,
        style: ButtonStyle = ButtonStyle.FEATURE_CARD,
        iconPath: String? = null,
        progressRatio: Float = -1f,
        starCount: Int = -1,
        action: () -> Unit
    ) {
        activeButtons.add(
            UiButton(
                id = id,
                bounds = Rectangle(x, y, w, h),
                label = label,
                subLabel = subLabel,
                bgColor = bgColor,
                accentColor = accentColor,
                enabled = enabled,
                style = style,
                iconPath = iconPath,
                progressRatio = progressRatio,
                starCount = starCount,
                action = action
            )
        )
    }

    /**
     * Renders all active UI buttons and toast notifications in a SINGLE SpriteBatch pass
     * using pre-baked NinePatch rounded cards, soft circles, and 3D icons.
     */
    private fun renderButtonsAndToast() {
        val cardPatch = assets.cardNinePatch
        val pillPatch = assets.pillNinePatch
        val circleReg = assets.softCircleRegion
        val whiteReg = assets.whitePixelRegion

        batch.begin()
        for (i in 0 until activeButtons.size) {
            val btn = activeButtons[i]
            val r = btn.bounds
            val cx = r.x + r.width * 0.5f
            val cy = r.y + r.height * 0.5f

            if (btn.style == ButtonStyle.LEVEL_NODE && circleReg != null) {
                // Circular miniature island level node
                batch.setColor(DesignTokens.shadowDark)
                batch.draw(circleReg, r.x, r.y - 6f, r.width, r.height)
                batch.setColor(btn.accentColor)
                batch.draw(circleReg, r.x - 3f, r.y - 3f, r.width + 6f, r.height + 6f)
                batch.setColor(btn.bgColor)
                batch.draw(circleReg, r.x + 2f, r.y + 2f, r.width - 4f, r.height - 4f)

                batch.setColor(Color.WHITE)
                drawCenteredText(sectionFont, btn.label, cx, cy + (if (btn.subLabel.isNullOrEmpty()) 0f else 11f), DesignTokens.creamText)
                if (!btn.subLabel.isNullOrEmpty()) {
                    drawCenteredText(captionFont, btn.subLabel, cx, cy - 16f, DesignTokens.creamSubtle)
                }

                // Render 3 star icons below completed/unlocked level nodes
                if (btn.starCount >= 0) {
                    for (s in 0 until 3) {
                        val starTex = assets.getTexture(if (s < btn.starCount) "sprites/icon_star_filled.png" else "sprites/icon_star_empty.png")
                        if (starTex != null) {
                            batch.draw(starTex, cx + (s - 1) * 24f - 11f, r.y - 22f, 22f, 22f)
                        }
                    }
                }
                continue
            }

            // Standard Rounded Card or Pill using NinePatch
            val patch = if (btn.style == ButtonStyle.HUD_PILL || btn.style == ButtonStyle.SECONDARY_PILL) pillPatch else cardPatch
            if (patch != null) {
                batch.setColor(DesignTokens.shadowDark)
                patch.draw(batch, r.x, r.y - 5f, r.width, r.height)
                batch.setColor(btn.bgColor)
                patch.draw(batch, r.x, r.y, r.width, r.height)
            }

            // Optional progress bar inside World Biome cards
            if (btn.progressRatio >= 0f && whiteReg != null) {
                val barX = r.x + 98f
                val barY = r.y + 12f
                val barW = r.width - 122f
                batch.setColor(0.06f, 0.16f, 0.14f, 0.75f)
                batch.draw(whiteReg, barX, barY, barW, 7f)
                batch.setColor(btn.accentColor)
                batch.draw(whiteReg, barX, barY, barW * btn.progressRatio.coerceIn(0f, 1f), 7f)
            }

            batch.setColor(Color.WHITE)

            // Layout for Compact Dock Card (Icon on top, label on bottom)
            if (btn.style == ButtonStyle.COMPACT_CARD) {
                btn.iconPath?.let { path ->
                    assets.getTexture(path)?.let { tex ->
                        batch.draw(tex, cx - 26f, r.y + r.height - 58f, 52f, 52f)
                    }
                }
                drawCenteredText(captionFont, btn.label, cx, r.y + 22f, DesignTokens.creamText)
                continue
            }

            // Optional left 3D icon for Feature Cards and Hero Buttons
            var textCenterX = cx
            if (btn.iconPath != null) {
                assets.getTexture(btn.iconPath)?.let { tex ->
                    val iconSz = (r.height - 20f).coerceIn(32f, 64f)
                    batch.draw(tex, r.x + 14f, cy - iconSz * 0.5f, iconSz, iconSz)
                    textCenterX = if (btn.style == ButtonStyle.PRIMARY_HERO) cx + iconSz * 0.25f else cx + iconSz * 0.46f
                }
            }

            if (btn.style == ButtonStyle.JOURNAL_CARD) {
                val textX = r.x + 96f
                val textWidth = r.width - 112f
                sectionFont.color = DesignTokens.creamText
                sectionFont.draw(batch, btn.label, textX, r.y + r.height - 20f)
                captionFont.color = DesignTokens.goldAccent
                captionFont.draw(
                    batch, btn.subLabel.orEmpty(), textX, r.y + r.height - 50f,
                    textWidth, Align.left, true
                )
                continue
            }

            val mainFont = when (btn.style) {
                ButtonStyle.PRIMARY_HERO -> titleFont
                ButtonStyle.FEATURE_CARD -> sectionFont
                else -> bodyFont
            }
            val textColor = if (btn.enabled) DesignTokens.creamText else Color(0.68f, 0.74f, 0.72f, 0.85f)

            if (btn.subLabel != null) {
                val labelY = if (btn.progressRatio >= 0f) r.y + r.height * 0.68f else r.y + r.height * 0.64f
                val subY = if (btn.progressRatio >= 0f) r.y + r.height * 0.36f else r.y + r.height * 0.30f
                drawCenteredText(mainFont, btn.label, textCenterX, labelY, textColor)
                drawCenteredText(captionFont, btn.subLabel, textCenterX, subY, DesignTokens.goldAccent)
            } else {
                drawCenteredText(mainFont, btn.label, textCenterX, cy, textColor)
            }
        }

        // Toast notification pill
        toastMessage?.let { msg ->
            val ty = viewport.worldHeight - safeTopInsetVirtual - 185f
            pillPatch?.let { pill ->
                batch.setColor(0.06f, 0.22f, 0.18f, 0.96f)
                pill.draw(batch, 44f, ty, viewport.worldWidth - 88f, 56f)
            }
            drawCenteredText(bodyFont, msg, viewport.worldWidth * 0.5f, ty + 28f, DesignTokens.goldAccent)
        }
        batch.setColor(Color.WHITE)
        batch.end()
    }

    private fun drawParticlesInBatch() {
        val circleReg = assets.softCircleRegion ?: return
        val glowReg = assets.softGlowRegion ?: circleReg
        val arr = particles.particles
        for (i in 0 until particles.capacity) {
            val p = arr[i]
            if (!p.active) continue
            val alpha = (1f - (p.life / p.maxLife)).coerceIn(0f, 1f)
            batch.setColor(p.r, p.g, p.b, alpha)
            val reg = if (p.isGlow) glowReg else circleReg
            val d = p.radius * (if (p.isGlow) 3.2f else 2f)
            batch.draw(reg, p.x - d * 0.5f, p.y - d * 0.5f, d, d)
        }
        batch.setColor(Color.WHITE)
    }

    private fun drawCenteredText(font: BitmapFont, text: String, centerX: Float, centerY: Float, color: Color) {
        font.color = color
        glyphLayout.setText(font, text)
        font.draw(batch, glyphLayout, centerX - glyphLayout.width * 0.5f, centerY + glyphLayout.height * 0.5f)
    }

    private fun drawLeftText(font: BitmapFont, text: String, leftX: Float, centerY: Float, color: Color) {
        font.color = color
        glyphLayout.setText(font, text)
        font.draw(batch, glyphLayout, leftX, centerY + glyphLayout.height * 0.5f)
    }

    private fun handleRotationFeedback(outcome: RotationOutcome) {
        val settings = saveManager.state.settings
        when (outcome) {
            RotationOutcome.NO_CHANGE -> {}
            RotationOutcome.ROTATED -> {
                assets.playRingClick(settings)
                haptics.performRingTick()
            }
            RotationOutcome.CHANNEL_CONNECTED -> {
                assets.playChannelConnect(settings)
                haptics.performChannelConnected()
                spawnCelebrationParticles(islandCenterX, islandCenterY, 10)
            }
            RotationOutcome.PLANT_WATERED -> {
                assets.playPlantBloom(settings)
                haptics.performChannelConnected()
                spawnCelebrationParticles(islandCenterX, islandCenterY, 18)
            }
            RotationOutcome.VICTORY -> {
                activeSession?.let { recordVictoryIfNeeded(it) }
                assets.playVictoryChime(settings)
                haptics.performLevelVictory()
                spawnCelebrationParticles(islandCenterX, islandCenterY, 36)
            }
        }
    }

    private fun spawnCelebrationParticles(cx: Float, cy: Float, count: Int) {
        if (saveManager.state.settings.reducedMotion) return
        val pal = BiomeThemes.forRegion(selectedRegion)
        for (i in 0 until count) {
            val angle = MathUtils.random(0f, MathUtils.PI2)
            val dist = MathUtils.random(24f, 180f)
            val speed = MathUtils.random(28f, 98f)
            particles.spawn(
                x = cx + cos(angle) * dist,
                y = cy + sin(angle) * dist,
                vx = cos(angle) * speed,
                vy = sin(angle) * speed,
                radius = MathUtils.random(4.5f, 8.5f),
                maxLife = MathUtils.random(0.65f, 1.45f),
                r = pal.particleTint.r,
                g = pal.particleTint.g,
                b = pal.particleTint.b,
                isGlow = (i % 2 == 0)
            )
        }
    }

    private fun createInputAdapter(): InputAdapter = object : InputAdapter() {

        override fun keyDown(keycode: Int): Boolean {
            if (keycode == Input.Keys.BACK || keycode == Input.Keys.ESCAPE) {
                when (currentScreen) {
                    ScreenId.SPLASH -> navigateTo(ScreenId.MAIN_MENU)
                    ScreenId.MAIN_MENU -> Gdx.app.exit()
                    ScreenId.PLAY -> navigateTo(ScreenId.LEVEL_SELECT)
                    ScreenId.LEVEL_SELECT -> navigateTo(ScreenId.REGION_MAP)
                    ScreenId.PRIVACY_POLICY -> navigateTo(ScreenId.SETTINGS_PRIVACY)
                    else -> navigateTo(ScreenId.MAIN_MENU)
                }
                return true
            }
            return false
        }

        override fun touchDown(screenX: Int, screenY: Int, pointer: Int, button: Int): Boolean {
            if (pointer > 0 && activePointerId >= 0) return false
            touchWorld.set(screenX.toFloat(), screenY.toFloat())
            viewport.unproject(touchWorld)

            if (currentScreen == ScreenId.SPLASH) {
                navigateTo(ScreenId.MAIN_MENU)
                return true
            }

            // Check UI buttons in reverse draw order without allocating a new List
            for (i in activeButtons.size - 1 downTo 0) {
                val btn = activeButtons[i]
                if (btn.enabled && btn.bounds.contains(touchWorld.x, touchWorld.y)) {
                    assets.playUiTap(saveManager.state.settings)
                    btn.action.invoke()
                    return true
                }
            }

            // If in PLAY screen and puzzle not yet won, check if user touched a rotatable ring
            val session = activeSession
            if (currentScreen == ScreenId.PLAY && session != null && !session.victoryTriggered) {
                val plantIndex = PlantTargetLayout.findPlantAt(
                    session.level.plants, session.sectorCount, islandCenterX, islandCenterY,
                    touchWorld.x, touchWorld.y
                )
                if (plantIndex >= 0) {
                    focusedPlantIndex = plantIndex
                    assets.playUiTap(saveManager.state.settings)
                    return true
                }
                focusedPlantIndex = -1
                val dx = touchWorld.x - islandCenterX
                val dy = touchWorld.y - islandCenterY
                val dist = hypot(dx, dy)
                val innerSpringRadius = 52f
                val outerRingBoundary = PlantTargetLayout.RING_TOUCH_OUTER_RADIUS
                if (dist in innerSpringRadius..outerRingBoundary) {
                    val ringBandWidth = (236f - 56f) / session.ringCount.toFloat()
                    val rIdx = ((dist - 56f) / ringBandWidth).toInt().coerceIn(0, session.ringCount - 1)
                    if (saveManager.state.settings.tapToRotateMode) {
                        val out = session.rotateRingDiscrete(rIdx, 1)
                        handleRotationFeedback(out)
                    } else {
                        activePointerId = pointer
                        dragActiveRing = rIdx
                        dragStartWorldX = touchWorld.x
                        dragStartWorldY = touchWorld.y
                        dragPrevAngleDeg = computeClockwiseAngleDeg(dx, dy)
                        dragTotalDeltaDeg = 0f
                        session.beginDrag(rIdx)
                    }
                    return true
                }
            }
            return false
        }

        override fun touchDragged(screenX: Int, screenY: Int, pointer: Int): Boolean {
            if (pointer != activePointerId || dragActiveRing < 0) return false
            val session = activeSession ?: return false
            touchWorld.set(screenX.toFloat(), screenY.toFloat())
            viewport.unproject(touchWorld)

            val dx = touchWorld.x - islandCenterX
            val dy = touchWorld.y - islandCenterY
            if (hypot(dx, dy) < 22f) return true

            val currAngleDeg = computeClockwiseAngleDeg(dx, dy)
            val deltaDeg = PuzzleSession.shortestAngleDiffDeg(dragPrevAngleDeg, currAngleDeg)
            // Ignore microscopic touch jitter (< 0.35 deg)
            if (abs(deltaDeg) < 0.35f) return true

            dragPrevAngleDeg = currAngleDeg
            dragTotalDeltaDeg += abs(deltaDeg)

            val crossedSector = session.updateDragAngle(dragActiveRing, deltaDeg)
            if (crossedSector) {
                assets.playRingClick(saveManager.state.settings)
                haptics.performRingTick()
            }
            return true
        }

        override fun touchUp(screenX: Int, screenY: Int, pointer: Int, button: Int): Boolean {
            if (pointer != activePointerId || dragActiveRing < 0) return false
            val session = activeSession
            val rIdx = dragActiveRing
            dragActiveRing = -1
            activePointerId = -1

            if (session != null && !session.victoryTriggered) {
                touchWorld.set(screenX.toFloat(), screenY.toFloat())
                viewport.unproject(touchWorld)
                val moveDist = hypot(touchWorld.x - dragStartWorldX, touchWorld.y - dragStartWorldY)

                val outcome = if (moveDist < 16f && dragTotalDeltaDeg < 9f) {
                    // Quick tap on a ring rotates 1 step clockwise for effortless one-finger play
                    session.endDrag()
                    session.rotateRingDiscrete(rIdx, 1)
                } else {
                    session.endDrag()
                }
                handleRotationFeedback(outcome)
            }
            return true
        }

        override fun touchCancelled(screenX: Int, screenY: Int, pointer: Int, button: Int): Boolean {
            if (pointer == activePointerId && dragActiveRing >= 0) {
                activeSession?.endDrag()
                dragActiveRing = -1
                activePointerId = -1
                return true
            }
            return false
        }

        private fun computeClockwiseAngleDeg(dx: Float, dy: Float): Float {
            val rad = atan2(dy.toDouble(), dx.toDouble())
            val deg = (90.0 - Math.toDegrees(rad)).toFloat()
            return PuzzleSession.normalizeDegrees(deg)
        }
    }
}
