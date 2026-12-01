package com.kyant.glassxposed.hooks

import android.app.Activity
import android.graphics.RenderEffect
import android.graphics.Shader
import com.kyant.glassxposed.prefs.GlassPrefs
import de.robv.android.xposed.XC_MethodHook
import de.robv.android.xposed.XposedBridge
import de.robv.android.xposed.XposedHelpers
import de.robv.android.xposed.callbacks.XC_LoadPackage

object OtherAppsHooks {

    fun install(lpparam: XC_LoadPackage.LoadPackageParam) {
        if (lpparam.packageName == "android" ||
            lpparam.packageName == "com.android.systemui"
        ) {
            return
        }

        try {
            val activityClass = XposedHelpers.findClass("android.app.Activity", lpparam.classLoader)

            XposedHelpers.findAndHookMethod(
                activityClass, "onResume",
                object : XC_MethodHook() {
                    override fun afterHookedMethod(param: MethodHookParam) {
                        val activity = param.thisObject as? Activity ?: return
                        val pkg = activity.packageName ?: return
                        val decorView = activity.window?.decorView ?: return
                        val prefs = GlassPrefs.read()
                        val targets = GlassPrefs.otherAppsPackages(prefs)
                        val radius = GlassPrefs.otherAppsBlurRadius(prefs)

                        try {
                            if (pkg !in targets || radius <= 0f) {
                                decorView.setRenderEffect(null)
                                return
                            }

                            decorView.setRenderEffect(
                                RenderEffect.createBlurEffect(radius, radius, Shader.TileMode.CLAMP)
                            )
                        } catch (t: Throwable) {
                            XposedBridge.log("GlassXposed: whole-app blur failed for $pkg: $t")
                        }
                    }
                }
            )
        } catch (t: Throwable) {
            XposedBridge.log("GlassXposed: OtherAppsHooks install failed for ${lpparam.packageName}: $t")
        }
    }
}
