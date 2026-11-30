package com.kyant.glassxposed

import com.kyant.glassxposed.hooks.SystemUIHooks
import de.robv.android.xposed.IXposedHookLoadPackage
import de.robv.android.xposed.XposedBridge
import de.robv.android.xposed.callbacks.XC_LoadPackage

class GlassXposedEntry : IXposedHookLoadPackage {

    override fun handleLoadPackage(lpparam: XC_LoadPackage.LoadPackageParam) {
        if (lpparam.packageName != "com.android.systemui") return

        try {
            XposedBridge.log("GlassXposed: entering SystemUI")
            SystemUIHooks.install(lpparam)
        } catch (t: Throwable) {
            XposedBridge.log("GlassXposed: SystemUI hook install failed: $t")
        }
    }
}
