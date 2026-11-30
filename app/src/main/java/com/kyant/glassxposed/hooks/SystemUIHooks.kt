package com.kyant.glassxposed.hooks

import android.app.Dialog
import android.content.SharedPreferences
import android.graphics.Color
import android.os.Build
import android.view.View
import com.kyant.glassxposed.prefs.GlassPrefs
import com.kyant.glassxposed.shader.GlassEffectFactory
import de.robv.android.xposed.XC_MethodHook
import de.robv.android.xposed.XposedBridge
import de.robv.android.xposed.XposedHelpers
import de.robv.android.xposed.callbacks.XC_LoadPackage
import java.util.WeakHashMap

object SystemUIHooks {

    private const val SYSTEMUI_PACKAGE = "com.android.systemui"
    private const val TARGET_DEVICE = "P606F17"
    private const val TARGET_SDK = 34
    private const val MAX_EFFECT_AREA_PX = 2_200_000f

    private val statusBarClasses = listOf(
        "com.android.systemui.statusbar.phone.PhoneStatusBarView"
    )
    private val shadeClasses = listOf(
        "com.android.systemui.shade.NotificationPanelView",
        "com.android.systemui.statusbar.phone.NotificationPanelView"
    )
    private val navBarClasses = listOf(
        "com.android.systemui.navigationbar.NavigationBarView",
        "com.android.systemui.navigationbar.views.NavigationBarView"
    )
    private val qsPanelClasses = listOf(
        "com.android.systemui.qs.QSPanel"
    )
    private val lockscreenClasses = listOf(
        "com.android.keyguard.KeyguardStatusView",
        "com.android.systemui.statusbar.phone.KeyguardStatusView"
    )
    private val volumeDialogClasses = listOf(
        "com.android.systemui.volume.VolumeDialogImpl\$CustomDialog"
    )

    private val stateLock = Any()
    private val attachRegistered = WeakHashMap<View, Boolean>()
    private val layoutListeners = WeakHashMap<View, View.OnLayoutChangeListener>()
    private val appliedParams = WeakHashMap<View, GlassEffectFactory.GlassParams>()

    fun install(lpparam: XC_LoadPackage.LoadPackageParam) {
        if (lpparam.packageName != SYSTEMUI_PACKAGE) return

        if (Build.DEVICE != TARGET_DEVICE || Build.VERSION.SDK_INT != TARGET_SDK) {
            XposedBridge.log(
                "GlassXposed: blocked unsupported build device=${Build.DEVICE} sdk=${Build.VERSION.SDK_INT}"
            )
            return
        }

        XposedBridge.log(
            "GlassXposed: P606F17 Android 14 detected; fingerprint=${Build.FINGERPRINT}"
        )

        hookViewClass(lpparam, statusBarClasses, "status_bar",
            { GlassPrefs.isEnabledStatusBar(it) }, 0f)
        hookViewClass(lpparam, shadeClasses, "shade",
            { GlassPrefs.isEnabledShade(it) }, 28f)
        hookViewClass(lpparam, navBarClasses, "nav_bar",
            { GlassPrefs.isEnabledNavBar(it) }, 0f)
        hookViewClass(lpparam, qsPanelClasses, "qs_panel",
            { GlassPrefs.isEnabledQsPanel(it) }, 24f)
        hookViewClass(lpparam, lockscreenClasses, "lockscreen",
            { GlassPrefs.isEnabledLockscreen(it) }, 0f)
        hookVolumeDialog(lpparam)
    }

    private fun hookViewClass(
        lpparam: XC_LoadPackage.LoadPackageParam,
        candidates: List<String>,
        targetTag: String,
        isEnabled: (SharedPreferences?) -> Boolean,
        cornerRadiusPx: Float
    ) {
        val clazz = candidates.firstNotNullOfOrNull { name ->
            XposedHelpers.findClassIfExists(name, lpparam.classLoader)
        }

        if (clazz == null) {
            XposedBridge.log(
                "GlassXposed: no matching class for $targetTag; candidates=${candidates.joinToString()}"
            )
            return
        }

        try {
            val constructors = clazz.declaredConstructors
            if (constructors.isEmpty()) {
                XposedBridge.log("GlassXposed: no constructors found for ${clazz.name}")
                return
            }

            val hook = object : XC_MethodHook() {
                override fun afterHookedMethod(param: MethodHookParam) {
                    val view = param.thisObject as? View ?: return
                    registerAttachListener(view, targetTag, isEnabled, cornerRadiusPx)
                }
            }

            var hooked = 0
            constructors.forEach { constructor ->
                try {
                    XposedBridge.hookMethod(constructor, hook)
                    hooked++
                } catch (t: Throwable) {
                    XposedBridge.log("GlassXposed: constructor hook skipped ${clazz.name}: $t")
                }
            }

            XposedBridge.log(
                "GlassXposed: $targetTag mapped to ${clazz.name}; constructors=$hooked/${constructors.size}"
            )
        } catch (t: Throwable) {
            XposedBridge.log("GlassXposed: failed mapping $targetTag to ${clazz.name}: $t")
        }
    }

    private fun hookVolumeDialog(lpparam: XC_LoadPackage.LoadPackageParam) {
        val clazz = volumeDialogClasses.firstNotNullOfOrNull { name ->
            XposedHelpers.findClassIfExists(name, lpparam.classLoader)
        } ?: run {
            XposedBridge.log("GlassXposed: no matching volume dialog class")
            return
        }

        try {
            XposedHelpers.findAndHookMethod(
                clazz,
                "onStart",
                object : XC_MethodHook() {
                    override fun afterHookedMethod(param: MethodHookParam) {
                        val dialog = param.thisObject as? Dialog ?: return
                        val decorView = dialog.window?.decorView ?: return
                        registerAttachListener(
                            decorView,
                            "volume_dialog",
                            { GlassPrefs.isEnabledVolumeDialog(it) },
                            20f
                        )
                    }
                }
            )
            XposedBridge.log("GlassXposed: volume dialog mapped to ${clazz.name}")
        } catch (t: Throwable) {
            XposedBridge.log("GlassXposed: volume dialog hook unavailable: $t")
        }
    }

    private fun registerAttachListener(
        view: View,
        targetTag: String,
        isEnabled: (SharedPreferences?) -> Boolean,
        cornerRadiusPx: Float
    ) {
        synchronized(stateLock) {
            if (attachRegistered.containsKey(view)) return
            attachRegistered[view] = true
        }

        view.addOnAttachStateChangeListener(object : View.OnAttachStateChangeListener {
            override fun onViewAttachedToWindow(v: View) {
                registerLayoutListener(v, targetTag, isEnabled, cornerRadiusPx)
                applyEffect(v, targetTag, isEnabled, cornerRadiusPx)
            }

            override fun onViewDetachedFromWindow(v: View) {
                clearEffect(v)
            }
        })

        if (view.isAttachedToWindow) {
            registerLayoutListener(view, targetTag, isEnabled, cornerRadiusPx)
            applyEffect(view, targetTag, isEnabled, cornerRadiusPx)
        }
    }

    private fun registerLayoutListener(
        view: View,
        targetTag: String,
        isEnabled: (SharedPreferences?) -> Boolean,
        cornerRadiusPx: Float
    ) {
        synchronized(stateLock) {
            if (layoutListeners.containsKey(view)) return
            val listener = View.OnLayoutChangeListener { v, _, _, _, _, _, _, _, _ ->
                applyEffect(v, targetTag, isEnabled, cornerRadiusPx)
            }
            layoutListeners[view] = listener
            view.addOnLayoutChangeListener(listener)
        }
    }

    private fun applyEffect(
        view: View,
        targetTag: String,
        isEnabled: (SharedPreferences?) -> Boolean,
        cornerRadiusPx: Float
    ) {
        try {
            val prefs = GlassPrefs.read()
            if (!isEnabled(prefs)) {
                clearEffect(view)
                return
            }

            val width = view.width.toFloat()
            val height = view.height.toFloat()
            if (width <= 0f || height <= 0f || width * height > MAX_EFFECT_AREA_PX) {
                clearEffect(view)
                return
            }

            val tintAlpha = GlassPrefs.tintAlpha(prefs).toInt().coerceIn(0, 255)
            val params = GlassEffectFactory.GlassParams(
                widthPx = width,
                heightPx = height,
                cornerRadiusPx = cornerRadiusPx,
                blurRadiusPx = GlassPrefs.blurRadius(prefs),
                refractionHeightPx = GlassPrefs.refractionHeight(prefs),
                refractionAmountPx = GlassPrefs.refractionAmount(prefs),
                depthEffect = GlassPrefs.depthEffect(prefs),
                chromaticAberration = GlassPrefs.chromaticAberration(prefs),
                useDispersion = GlassPrefs.useDispersion(prefs),
                useNoiseTint = GlassPrefs.useNoiseTint(prefs),
                noiseAlpha = GlassPrefs.noiseAlpha(prefs),
                tintColor = Color.argb(tintAlpha, 255, 255, 255)
            )

            synchronized(stateLock) {
                if (appliedParams[view] == params) return
            }

            val context = view.context.applicationContext ?: view.context
            view.setRenderEffect(GlassEffectFactory.build(context, params))
            synchronized(stateLock) {
                appliedParams[view] = params
            }
        } catch (t: Throwable) {
            clearEffect(view)
            XposedBridge.log("GlassXposed: effect failed on $targetTag: $t")
        }
    }

    private fun clearEffect(view: View) {
        try {
            view.setRenderEffect(null)
        } catch (_: Throwable) {
        }
        synchronized(stateLock) {
            appliedParams.remove(view)
        }
    }
}
