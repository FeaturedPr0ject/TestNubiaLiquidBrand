package com.kyant.glassxposed.hooks

import android.os.Build
import android.view.View
import android.view.WindowManager
import com.kyant.glassxposed.prefs.GlassPrefs
import de.robv.android.xposed.XposedBridge
import java.util.Collections
import java.util.WeakHashMap
import kotlin.math.roundToInt

object QuickSettingsWindowBlurController {
    private data class OriginalState(
        val hadBlurBehindFlag: Boolean,
        val blurBehindRadius: Int
    )

    private val watched = Collections.newSetFromMap(WeakHashMap<View, Boolean>())
    private val originalStates = WeakHashMap<View, OriginalState>()

    fun watch(container: View) {
        synchronized(watched) {
            if (!watched.add(container)) return
        }

        val listener = object : View.OnAttachStateChangeListener {
            override fun onViewAttachedToWindow(view: View) {
                apply(view)
            }

            override fun onViewDetachedFromWindow(view: View) {
                restore(view.rootView)
            }
        }

        container.addOnAttachStateChangeListener(listener)
        container.addOnLayoutChangeListener { view, _, _, _, _, _, _, _, _ ->
            apply(view)
        }

        if (container.isAttachedToWindow) {
            apply(container)
        }
    }

    private fun apply(container: View) {
        val root = container.rootView

        try {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
                XposedBridge.log("GlassXposed: native QS window blur requires Android 12+")
                return
            }

            val prefs = GlassPrefs.read()
            val enabled = GlassPrefs.isEnabledQsPanel(prefs)
            val radius = GlassPrefs.blurRadius(prefs).roundToInt().coerceIn(0, 80)
            val keyPresent = try {
                prefs?.contains(GlassPrefs.KEY_ENABLED_QS_PANEL) ?: false
            } catch (_: Throwable) {
                false
            }
            XposedBridge.log(
                "GlassXposed: QS preference probe prefsAvailable=${prefs != null}, " +
                    "keyPresent=$keyPresent, enabled=$enabled, radius=$radius"
            )

            if (!enabled || radius <= 0) {
                restore(root)
                logState(root, "disabled", radius)
                return
            }

            val windowManager = container.context.getSystemService(WindowManager::class.java)
            if (windowManager == null) {
                XposedBridge.log("GlassXposed: QS window blur unavailable; WindowManager missing")
                return
            }

            if (!windowManager.isCrossWindowBlurEnabled) {
                restore(root)
                XposedBridge.log("GlassXposed: QS window blur unavailable; cross-window blur disabled")
                WindowBlurDiagnostics.inspectWhenAttached(root)
                return
            }

            val params = root.layoutParams as? WindowManager.LayoutParams
            if (params == null) {
                XposedBridge.log("GlassXposed: QS window blur unavailable; root LayoutParams missing")
                return
            }

            synchronized(originalStates) {
                if (!originalStates.containsKey(root)) {
                    originalStates[root] = OriginalState(
                        hadBlurBehindFlag =
                            params.flags and WindowManager.LayoutParams.FLAG_BLUR_BEHIND != 0,
                        blurBehindRadius = params.blurBehindRadius
                    )
                }
            }

            val targetFlags = params.flags or WindowManager.LayoutParams.FLAG_BLUR_BEHIND
            val changed = params.flags != targetFlags || params.blurBehindRadius != radius
            if (changed) {
                params.flags = targetFlags
                params.blurBehindRadius = radius
                windowManager.updateViewLayout(root, params)
            }

            logState(root, "enabled", radius)
            WindowBlurDiagnostics.inspectWhenAttached(root)
        } catch (t: Throwable) {
            XposedBridge.log("GlassXposed: QS native window blur failed: " + t)
        }
    }

    private fun restore(root: View) {
        val original = synchronized(originalStates) {
            originalStates[root]
        } ?: return

        try {
            val params = root.layoutParams as? WindowManager.LayoutParams ?: return
            params.flags = if (original.hadBlurBehindFlag) {
                params.flags or WindowManager.LayoutParams.FLAG_BLUR_BEHIND
            } else {
                params.flags and WindowManager.LayoutParams.FLAG_BLUR_BEHIND.inv()
            }
            params.blurBehindRadius = original.blurBehindRadius

            val windowManager = root.context.getSystemService(WindowManager::class.java)
            windowManager?.updateViewLayout(root, params)

            synchronized(originalStates) {
                originalStates.remove(root)
            }

            XposedBridge.log("GlassXposed: QS native window blur restored to original state")
        } catch (t: Throwable) {
            XposedBridge.log("GlassXposed: QS window blur restore failed: " + t)
        }
    }

    private fun logState(root: View, state: String, radius: Int) {
        XposedBridge.log(
            "GlassXposed: QS native window blur state=" + state +
                " root=" + root.javaClass.name +
                " radius=" + radius
        )
    }
}
