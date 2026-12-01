package com.kyant.glassxposed.hooks

import android.content.SharedPreferences
import android.os.Build
import android.view.LayoutInflater
import android.view.View
import com.kyant.glassxposed.prefs.GlassPrefs
import de.robv.android.xposed.XC_MethodHook
import de.robv.android.xposed.XposedBridge
import de.robv.android.xposed.XposedHelpers
import de.robv.android.xposed.callbacks.XC_LoadPackage
import java.util.WeakHashMap

object SystemUIHooks {

    private const val SYSTEMUI_PACKAGE = "com.android.systemui"
    private const val TARGET_DEVICE = "P606F17"
    private const val TARGET_SDK = 34
    private const val QS_CONTAINER_CLASS = "com.zte.mifavor.qs.MfvQSContainerImpl"

    private val statusBarClasses = listOf(
        "com.android.systemui.statusbar.phone.PhoneStatusBarView"
    )
    private val shadeClasses = listOf(
        "com.android.systemui.shade.NotificationPanelView"
    )
    private val navBarClasses = listOf(
        "com.android.systemui.navigationbar.NavigationBarView",
        "com.android.systemui.navigationbar.views.NavigationBarView"
    )
    private val lockscreenClasses = listOf(
        "com.android.keyguard.KeyguardStatusView",
        "com.android.systemui.statusbar.phone.KeyguardStatusView"
    )
    private val volumeDialogViewClasses = listOf(
        "com.zte.mifavor.views.VolumeDialogBackView"
    )

    private val stateLock = Any()
    private val attachRegistered = WeakHashMap<View, Boolean>()
    private val layoutListeners = WeakHashMap<View, View.OnLayoutChangeListener>()
    private val skippedEffectLogs = WeakHashMap<View, Boolean>()
    private val qsLayoutListeners = WeakHashMap<View, View.OnLayoutChangeListener>()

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
        hookQuickSettingsBackground(lpparam)
        hookViewClass(lpparam, lockscreenClasses, "lockscreen",
            { GlassPrefs.isEnabledLockscreen(it) }, 0f)
        hookViewClass(lpparam, volumeDialogViewClasses, "volume_dialog",
            { GlassPrefs.isEnabledVolumeDialog(it) }, 20f)
    }

    private fun hookQuickSettingsBackground(lpparam: XC_LoadPackage.LoadPackageParam) {
        val clazz = XposedHelpers.findClassIfExists(QS_CONTAINER_CLASS, lpparam.classLoader)
        if (clazz == null) {
            XposedBridge.log("GlassXposed: QS background target class not found")
            return
        }

        try {
            XposedHelpers.findAndHookMethod(
                clazz,
                "addQSContent",
                LayoutInflater::class.java,
                object : XC_MethodHook() {
                    override fun afterHookedMethod(param: MethodHookParam) {
                        val container = param.thisObject as? View ?: return
                        QuickSettingsViewDiagnostics.watch(container)
                        QuickSettingsWindowBlurController.watch(container)
                        val backgroundId = container.resources.getIdentifier(
                            "quick_settings_background", "id", SYSTEMUI_PACKAGE
                        )
                        if (backgroundId == 0) {
                            XposedBridge.log(
                                "GlassXposed: QS addQSContent invoked; quick_settings_background ID missing"
                            )
                            return
                        }

                        val backgroundView = container.findViewById<View>(backgroundId)
                        if (backgroundView == null) {
                            XposedBridge.log(
                                "GlassXposed: QS addQSContent invoked; background View not found"
                            )
                            return
                        }

                        watchQuickSettingsBackground(backgroundView)
                    }
                }
            )
            XposedBridge.log(
                "GlassXposed: QS background hook mapped to ${clazz.name}.addQSContent(LayoutInflater)"
            )
        } catch (t: Throwable) {
            XposedBridge.log("GlassXposed: QS background hook failed: $t")
        }
    }

    private fun watchQuickSettingsBackground(backgroundView: View) {
        val listener = View.OnLayoutChangeListener { view, _, _, _, _, _, _, _, _ ->
            if (view.width > 0 && view.height > 0) {
                synchronized(stateLock) {
                    val registered = qsLayoutListeners.remove(view)
                    if (registered != null) view.removeOnLayoutChangeListener(registered)
                }
                WindowBlurDiagnostics.inspectWhenAttached(view)
                XposedBridge.log(
                    "GlassXposed: QS background laid out; isolated background " +
                        "(${view.javaClass.name}), size=${view.width}x${view.height}"
                )
            }
        }

        synchronized(stateLock) {
            if (qsLayoutListeners.containsKey(backgroundView)) return
            qsLayoutListeners[backgroundView] = listener
        }

        if (backgroundView.width > 0 && backgroundView.height > 0) {
            synchronized(stateLock) {
                qsLayoutListeners.remove(backgroundView)
            }
            WindowBlurDiagnostics.inspectWhenAttached(backgroundView)
            XposedBridge.log(
                "GlassXposed: QS background already laid out; isolated background " +
                    "(${backgroundView.javaClass.name}), size=${backgroundView.width}x${backgroundView.height}"
            )
        } else {
            backgroundView.addOnLayoutChangeListener(listener)
            XposedBridge.log(
                "GlassXposed: QS background found; waiting for layout " +
                    "(${backgroundView.javaClass.name}), initialSize=${backgroundView.width}x${backgroundView.height}"
            )
        }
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

            clearEffect(view)
            synchronized(stateLock) {
                if (skippedEffectLogs.put(view, true) == null) {
                    XposedBridge.log(
                        "GlassXposed: $targetTag detected; whole-view RenderEffect skipped " +
                            "to keep text and icons sharp. A dedicated background layer is required."
                    )
                }
            }
        } catch (t: Throwable) {
            clearEffect(view)
            XposedBridge.log("GlassXposed: safe effect check failed on $targetTag: $t")
        }
    }

    private fun clearEffect(view: View) {
        try {
            view.setRenderEffect(null)
        } catch (_: Throwable) {
        }
        synchronized(stateLock) {
            skippedEffectLogs.remove(view)
        }
    }
}
