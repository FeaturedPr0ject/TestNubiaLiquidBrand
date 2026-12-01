package com.kyant.glassxposed.settings

import android.content.Context
import android.content.SharedPreferences
import com.kyant.glassxposed.prefs.GlassPrefs

object SettingsRepository {

    @Suppress("DEPRECATION")
    private fun prefs(context: Context): SharedPreferences =
        context.getSharedPreferences(GlassPrefs.PREFS_NAME, Context.MODE_WORLD_READABLE)

    data class Settings(
        val enabledStatusBar: Boolean = false,
        val enabledShade: Boolean = false,
        val enabledNavBar: Boolean = false,
        val enabledQsPanel: Boolean = false,
        val enabledLockscreen: Boolean = false,
        val enabledVolumeDialog: Boolean = false,
        val blurRadius: Float = 12f,
        val refractionHeight: Float = 18f,
        val refractionAmount: Float = 8f,
        val depthEffect: Float = 0f,
        val chromaticAberration: Float = 0f,
        val useDispersion: Boolean = false,
        val useNoiseTint: Boolean = false,
        val noiseAlpha: Float = 0.025f,
        val tintAlpha: Float = 24f,
        val otherAppsPackages: String = "",
        val otherAppsBlurRadius: Float = 20f
    )

    fun load(context: Context): Settings {
        val p = prefs(context)
        return Settings(
            enabledStatusBar = p.getBoolean(GlassPrefs.KEY_ENABLED_STATUS_BAR, false),
            enabledShade = p.getBoolean(GlassPrefs.KEY_ENABLED_SHADE, false),
            enabledNavBar = p.getBoolean(GlassPrefs.KEY_ENABLED_NAV_BAR, false),
            enabledQsPanel = p.getBoolean(GlassPrefs.KEY_ENABLED_QS_PANEL, false),
            enabledLockscreen = p.getBoolean(GlassPrefs.KEY_ENABLED_LOCKSCREEN, false),
            enabledVolumeDialog = p.getBoolean(GlassPrefs.KEY_ENABLED_VOLUME_DIALOG, false),
            blurRadius = p.getFloat(GlassPrefs.KEY_BLUR_RADIUS, 12f),
            refractionHeight = p.getFloat(GlassPrefs.KEY_REFRACTION_HEIGHT, 18f),
            refractionAmount = p.getFloat(GlassPrefs.KEY_REFRACTION_AMOUNT, 8f),
            depthEffect = p.getFloat(GlassPrefs.KEY_DEPTH_EFFECT, 0f),
            chromaticAberration = p.getFloat(GlassPrefs.KEY_CHROMATIC_ABERRATION, 0f),
            useDispersion = p.getBoolean(GlassPrefs.KEY_USE_DISPERSION, false),
            useNoiseTint = p.getBoolean(GlassPrefs.KEY_USE_NOISE_TINT, false),
            noiseAlpha = p.getFloat(GlassPrefs.KEY_NOISE_ALPHA, 0.025f),
            tintAlpha = p.getFloat(GlassPrefs.KEY_TINT_ALPHA, 24f),
            otherAppsPackages = p.getString(GlassPrefs.KEY_OTHER_APPS_PACKAGES, "") ?: "",
            otherAppsBlurRadius = p.getFloat(GlassPrefs.KEY_OTHER_APPS_BLUR_RADIUS, 20f)
        )
    }

    fun save(context: Context, settings: Settings) {
        prefs(context).edit()
            .putBoolean(GlassPrefs.KEY_ENABLED_STATUS_BAR, settings.enabledStatusBar)
            .putBoolean(GlassPrefs.KEY_ENABLED_SHADE, settings.enabledShade)
            .putBoolean(GlassPrefs.KEY_ENABLED_NAV_BAR, settings.enabledNavBar)
            .putBoolean(GlassPrefs.KEY_ENABLED_QS_PANEL, settings.enabledQsPanel)
            .putBoolean(GlassPrefs.KEY_ENABLED_LOCKSCREEN, settings.enabledLockscreen)
            .putBoolean(GlassPrefs.KEY_ENABLED_VOLUME_DIALOG, settings.enabledVolumeDialog)
            .putFloat(GlassPrefs.KEY_BLUR_RADIUS, settings.blurRadius)
            .putFloat(GlassPrefs.KEY_REFRACTION_HEIGHT, settings.refractionHeight)
            .putFloat(GlassPrefs.KEY_REFRACTION_AMOUNT, settings.refractionAmount)
            .putFloat(GlassPrefs.KEY_DEPTH_EFFECT, settings.depthEffect)
            .putFloat(GlassPrefs.KEY_CHROMATIC_ABERRATION, settings.chromaticAberration)
            .putBoolean(GlassPrefs.KEY_USE_DISPERSION, settings.useDispersion)
            .putBoolean(GlassPrefs.KEY_USE_NOISE_TINT, settings.useNoiseTint)
            .putFloat(GlassPrefs.KEY_NOISE_ALPHA, settings.noiseAlpha)
            .putFloat(GlassPrefs.KEY_TINT_ALPHA, settings.tintAlpha)
            .putString(GlassPrefs.KEY_OTHER_APPS_PACKAGES, settings.otherAppsPackages)
            .putFloat(GlassPrefs.KEY_OTHER_APPS_BLUR_RADIUS, settings.otherAppsBlurRadius)
            .apply()
    }
}
