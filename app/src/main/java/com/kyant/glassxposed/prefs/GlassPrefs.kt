package com.kyant.glassxposed.prefs

import android.content.SharedPreferences
import de.robv.android.xposed.XSharedPreferences
import de.robv.android.xposed.XposedBridge

object GlassPrefs {

    private const val MODULE_PACKAGE = "com.kyant.glassxposed"

    const val PREFS_NAME = "glass_settings"

    const val KEY_ENABLED_STATUS_BAR = "enabled_status_bar"
    const val KEY_ENABLED_SHADE = "enabled_shade"
    const val KEY_ENABLED_NAV_BAR = "enabled_nav_bar"
    const val KEY_BLUR_RADIUS = "blur_radius"
    const val KEY_REFRACTION_HEIGHT = "refraction_height"
    const val KEY_REFRACTION_AMOUNT = "refraction_amount"
    const val KEY_DEPTH_EFFECT = "depth_effect"
    const val KEY_CHROMATIC_ABERRATION = "chromatic_aberration"
    const val KEY_USE_DISPERSION = "use_dispersion"
    const val KEY_ENABLED_QS_PANEL = "enabled_qs_panel"
    const val KEY_ENABLED_LOCKSCREEN = "enabled_lockscreen"
    const val KEY_ENABLED_VOLUME_DIALOG = "enabled_volume_dialog"
    const val KEY_USE_NOISE_TINT = "use_noise_tint"
    const val KEY_NOISE_ALPHA = "noise_alpha"
    const val KEY_TINT_ALPHA = "tint_alpha"
    const val KEY_OTHER_APPS_PACKAGES = "other_apps_packages"
    const val KEY_OTHER_APPS_BLUR_RADIUS = "other_apps_blur_radius"

    @Volatile
    private var xPrefs: XSharedPreferences? = null

    private fun instance(): XSharedPreferences {
        xPrefs?.let { return it }
        synchronized(this) {
            xPrefs?.let { return it }
            val created = XSharedPreferences(MODULE_PACKAGE, PREFS_NAME)
            @Suppress("DEPRECATION")
            created.makeWorldReadable()
            xPrefs = created
            return created
        }
    }

    fun read(): SharedPreferences? {
        return try {
            val prefs = instance()
            if (!prefs.file.canRead()) {
                XposedBridge.log("GlassXposed: settings file is not readable yet")
                return null
            }
            prefs.reload()
            prefs
        } catch (t: Throwable) {
            XposedBridge.log("GlassXposed: XSharedPreferences read failed: $t")
            null
        }
    }

    fun isEnabledStatusBar(prefs: SharedPreferences?) =
        prefs?.getBoolean(KEY_ENABLED_STATUS_BAR, false) ?: false

    fun isEnabledShade(prefs: SharedPreferences?) =
        prefs?.getBoolean(KEY_ENABLED_SHADE, false) ?: false

    fun isEnabledNavBar(prefs: SharedPreferences?) =
        prefs?.getBoolean(KEY_ENABLED_NAV_BAR, false) ?: false

    fun blurRadius(prefs: SharedPreferences?) =
        prefs?.getFloat(KEY_BLUR_RADIUS, 12f) ?: 12f

    fun refractionHeight(prefs: SharedPreferences?) =
        prefs?.getFloat(KEY_REFRACTION_HEIGHT, 18f) ?: 18f

    fun refractionAmount(prefs: SharedPreferences?) =
        prefs?.getFloat(KEY_REFRACTION_AMOUNT, 8f) ?: 8f

    fun depthEffect(prefs: SharedPreferences?) =
        prefs?.getFloat(KEY_DEPTH_EFFECT, 0f) ?: 0f

    fun chromaticAberration(prefs: SharedPreferences?) =
        prefs?.getFloat(KEY_CHROMATIC_ABERRATION, 0f) ?: 0f

    fun useDispersion(prefs: SharedPreferences?) =
        prefs?.getBoolean(KEY_USE_DISPERSION, false) ?: false

    fun isEnabledQsPanel(prefs: SharedPreferences?) =
        prefs?.getBoolean(KEY_ENABLED_QS_PANEL, false) ?: false

    fun isEnabledLockscreen(prefs: SharedPreferences?) =
        prefs?.getBoolean(KEY_ENABLED_LOCKSCREEN, false) ?: false

    fun isEnabledVolumeDialog(prefs: SharedPreferences?) =
        prefs?.getBoolean(KEY_ENABLED_VOLUME_DIALOG, false) ?: false

    fun useNoiseTint(prefs: SharedPreferences?) =
        prefs?.getBoolean(KEY_USE_NOISE_TINT, false) ?: false

    fun noiseAlpha(prefs: SharedPreferences?) =
        prefs?.getFloat(KEY_NOISE_ALPHA, 0.025f) ?: 0.025f

    fun tintAlpha(prefs: SharedPreferences?) =
        prefs?.getFloat(KEY_TINT_ALPHA, 24f) ?: 24f

    fun otherAppsPackages(prefs: SharedPreferences?): Set<String> =
        prefs?.getString(KEY_OTHER_APPS_PACKAGES, "")
            ?.split(",")
            ?.map { it.trim() }
            ?.filter { it.isNotEmpty() }
            ?.toSet() ?: emptySet()

    fun otherAppsBlurRadius(prefs: SharedPreferences?) =
        prefs?.getFloat(KEY_OTHER_APPS_BLUR_RADIUS, 20f) ?: 20f
}
