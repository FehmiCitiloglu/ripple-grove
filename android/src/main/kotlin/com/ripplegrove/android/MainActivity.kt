package com.ripplegrove.android

import android.os.Build
import android.os.Bundle
import android.view.WindowInsets
import com.badlogic.gdx.backends.android.AndroidApplication
import com.badlogic.gdx.backends.android.AndroidApplicationConfiguration
import com.ripplegrove.monetization.DisabledAdService
import com.ripplegrove.monetization.LocalDiagnosticsAnalytics
import com.ripplegrove.monetization.RewardedAdCoordinator
import com.ripplegrove.presentation.DesignTokens
import com.ripplegrove.presentation.RippleGroveGame
import com.ripplegrove.progression.SaveManager
import java.io.File

/**
 * Android launcher Activity hosting the libGDX OpenGL game view and wiring platform services
 * (Android Haptics, Safe-Area WindowInsets, and Local Save Persistence).
 * This release contains no advertising or consent SDK and performs no network requests.
 */
class MainActivity : AndroidApplication() {

    private lateinit var saveManager: SaveManager
    private lateinit var game: RippleGroveGame

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val saveFile = File(filesDir, "ripple_grove_save.json")
        saveManager = SaveManager(saveFile)

        val haptics = AndroidHapticController(this).apply {
            isEnabled = saveManager.state.settings.hapticsEnabled
        }

        val analytics = LocalDiagnosticsAnalytics { false }

        val adCoordinator = RewardedAdCoordinator(
            adService = DisabledAdService,
            saveManager = saveManager,
            analytics = analytics
        )

        // Disable expensive full-screen MSAA (numSamples = 0) because all UI NinePatches, circles,
        // glows, and Blender 3D sprites are pre-anti-aliased, doubling GPU fill-rate efficiency!
        val config = AndroidApplicationConfiguration().apply {
            useAccelerometer = false
            useCompass = false
            useGyroscope = false
            useImmersiveMode = true
            numSamples = 0
        }

        game = RippleGroveGame(
            saveManager = saveManager,
            adCoordinator = adCoordinator,
            haptics = haptics,
            analytics = analytics
        )

        initialize(game, config)

        // Apply Android display cutout & gesture navigation safe-area insets
        window?.decorView?.setOnApplyWindowInsetsListener { view, insets ->
            val screenH = view.height.coerceAtLeast(1).toFloat()
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                val sysBars = insets.getInsets(WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout())
                val topVirtual = (sysBars.top / screenH) * 1600f
                val bottomVirtual = (sysBars.bottom / screenH) * 1600f
                game.safeTopInsetVirtual = topVirtual.coerceIn(DesignTokens.SAFE_TOP_DEFAULT, 84f)
                game.safeBottomInsetVirtual = bottomVirtual.coerceIn(DesignTokens.SAFE_BOTTOM_DEFAULT, 68f)
            }
            view.onApplyWindowInsets(insets)
        }

    }

    override fun onPause() {
        if (::saveManager.isInitialized) {
            saveManager.persist()
        }
        super.onPause()
    }
}
