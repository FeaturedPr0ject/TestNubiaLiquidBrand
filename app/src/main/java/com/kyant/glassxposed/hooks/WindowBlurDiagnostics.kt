package com.kyant.glassxposed.hooks

import android.os.Build
import android.view.View
import android.view.WindowManager
import de.robv.android.xposed.XposedBridge
import de.robv.android.xposed.XposedHelpers
import java.util.Collections
import java.util.WeakHashMap

object WindowBlurDiagnostics {
    private val inspected = Collections.newSetFromMap(WeakHashMap<View, Boolean>())

    fun inspectWhenAttached(view: View) {
        synchronized(inspected) {
            if (!inspected.add(view)) return
        }

        val listener = object : View.OnAttachStateChangeListener {
            override fun onViewAttachedToWindow(v: View) {
                v.removeOnAttachStateChangeListener(this)
                inspect(v)
            }

            override fun onViewDetachedFromWindow(v: View) = Unit
        }

        if (view.isAttachedToWindow) {
            inspect(view)
        } else {
            view.addOnAttachStateChangeListener(listener)
        }
    }

    private fun inspect(view: View) {
        try {
            val root = view.rootView
            val params = root.layoutParams as? WindowManager.LayoutParams
            val blurEnabled = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val manager = view.context.getSystemService(WindowManager::class.java)
                manager?.isCrossWindowBlurEnabled ?: false
            } else {
                false
            }
            val hasBlurBehindFlag = params?.let {
                it.flags and WindowManager.LayoutParams.FLAG_BLUR_BEHIND != 0
            } ?: false
            val blurBehindRadius = params?.let {
                try {
                    XposedHelpers.callMethod(it, "getBlurBehindRadius") as? Int
                } catch (_: Throwable) {
                    null
                }
            }
            val backgroundBlurProperty = try {
                XposedHelpers.callStaticMethod(
                    XposedHelpers.findClass("android.os.SystemProperties", null),
                    "get",
                    "ro.surface_flinger.supports_background_blur",
                    "unset"
                ) as? String ?: "unknown"
            } catch (_: Throwable) {
                "unavailable"
            }

            XposedBridge.log(
                "GlassXposed: window blur probe root=${root.javaClass.name}, " +
                    "crossWindowEnabled=$blurEnabled, blurBehindFlag=$hasBlurBehindFlag, " +
                    "blurBehindRadius=${blurBehindRadius ?: "unknown"}, " +
                    "sfBackgroundBlur=$backgroundBlurProperty"
            )
        } catch (t: Throwable) {
            XposedBridge.log("GlassXposed: window blur probe failed: $t")
        }
    }
}
