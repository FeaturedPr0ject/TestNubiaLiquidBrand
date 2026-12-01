package com.kyant.glassxposed.hooks

import android.graphics.Rect
import android.view.View
import android.view.ViewGroup
import android.view.ViewTreeObserver
import de.robv.android.xposed.XposedBridge
import java.lang.ref.WeakReference
import java.util.Collections
import java.util.WeakHashMap

object QuickSettingsViewDiagnostics {
    private const val MAX_DEPTH = 7
    private const val MAX_NODES = 64

    private val watched = Collections.newSetFromMap(WeakHashMap<View, Boolean>())
    private val globalListeners = WeakHashMap<View, ViewTreeObserver.OnGlobalLayoutListener>()
    private val lastSnapshots = WeakHashMap<View, String>()

    fun watch(container: View) {
        synchronized(watched) {
            if (!watched.add(container)) return
        }

        logResourceCandidates(container)
        logCandidateMethods(container.javaClass)

        val attachListener = object : View.OnAttachStateChangeListener {
            override fun onViewAttachedToWindow(view: View) {
                registerGlobalLayout(view)
                logIfChanged(view, "attached")
            }

            override fun onViewDetachedFromWindow(view: View) {
                unregisterGlobalLayout(view)
            }
        }
        container.addOnAttachStateChangeListener(attachListener)

        if (container.isAttachedToWindow) {
            registerGlobalLayout(container)
        }

        container.post {
            logIfChanged(container, "post")
        }
    }

    private fun registerGlobalLayout(view: View) {
        synchronized(globalListeners) {
            if (globalListeners.containsKey(view)) return
        }

        val observer = view.viewTreeObserver
        if (!observer.isAlive) return

        val weakView = WeakReference(view)
        val listener = ViewTreeObserver.OnGlobalLayoutListener {
            weakView.get()?.let { logIfChanged(it, "global-layout") }
        }

        observer.addOnGlobalLayoutListener(listener)
        synchronized(globalListeners) {
            globalListeners[view] = listener
        }
    }

    private fun unregisterGlobalLayout(view: View) {
        val listener = synchronized(globalListeners) {
            globalListeners.remove(view)
        } ?: return

        val observer = view.viewTreeObserver
        if (observer.isAlive) {
            try {
                observer.removeOnGlobalLayoutListener(listener)
            } catch (_: Throwable) {
            }
        }
    }

    private fun logResourceCandidates(view: View) {
        val candidates = listOf(
            "quick_settings_background" to "id",
            "zte_qs_background_primary" to "id",
            "zte_qs_background_primary" to "drawable",
            "zte_qs_background_primary" to "color",
            "zte_qs_tile_corner_radius" to "dimen",
            "notification_panel" to "drawable",
            "super_notification_shade" to "drawable",
            "super_notification_shade_mfv" to "drawable",
            "statusbar_bg" to "drawable",
            "statusbar_bg_card" to "drawable"
        )

        candidates.forEach { candidate ->
            val resourceId = view.resources.getIdentifier(
                candidate.first,
                candidate.second,
                "com.android.systemui"
            )
            val resourceName = if (resourceId != 0) {
                try {
                    view.resources.getResourceName(resourceId)
                } catch (_: Throwable) {
                    "unknown"
                }
            } else {
                "missing"
            }
            XposedBridge.log(
                "GlassXposed: QS resource " + candidate.first + "/" + candidate.second +
                    " id=" + resourceId + " name=" + resourceName
            )
        }
    }

    private fun logCandidateMethods(clazz: Class<*>) {
        try {
            val methods = (clazz.declaredMethods.asList() + clazz.methods.asList())
                .filter {
                    Regex("(?i)(qs|quick|expand|collapse|panel|content|background|visibility|alpha)")
                        .containsMatchIn(it.name)
                }
                .distinctBy { it.toGenericString() }
                .sortedBy { it.name }
                .take(40)

            methods.forEach { method ->
                val parameters = method.parameterTypes.joinToString(",") { it.simpleName }
                XposedBridge.log(
                    "GlassXposed: QS candidate method " + clazz.name + "." +
                        method.name + "(" + parameters + ")"
                )
            }
        } catch (t: Throwable) {
            XposedBridge.log("GlassXposed: QS method diagnostics failed: " + t)
        }
    }

    private fun logIfChanged(view: View, reason: String) {
        val snapshot = buildSnapshot(view)
        val changed = synchronized(lastSnapshots) {
            if (lastSnapshots[view] == snapshot) {
                false
            } else {
                lastSnapshots[view] = snapshot
                true
            }
        }
        if (!changed) return

        XposedBridge.log(
            "GlassXposed: QS view tree snapshot reason=" + reason + "\n" + snapshot
        )
    }

    private fun buildSnapshot(root: View): String {
        val builder = StringBuilder()
        val count = intArrayOf(0)
        appendView(root, "root", 0, builder, count)
        if (count[0] >= MAX_NODES) {
            builder.append("\n... view tree truncated at ").append(MAX_NODES).append(" nodes")
        }
        return builder.toString()
    }

    private fun appendView(
        view: View,
        path: String,
        depth: Int,
        builder: StringBuilder,
        count: IntArray
    ) {
        if (depth > MAX_DEPTH || count[0] >= MAX_NODES) return
        count[0]++

        val resourceName = if (view.id != View.NO_ID) {
            try {
                view.resources.getResourceEntryName(view.id)
            } catch (_: Throwable) {
                view.id.toString()
            }
        } else {
            "no-id"
        }

        val visibleRect = Rect()
        val globallyVisible = try {
            view.getGlobalVisibleRect(visibleRect)
        } catch (_: Throwable) {
            false
        }

        val background = view.background
        val backgroundInfo = if (background == null) {
            "none"
        } else {
            background.javaClass.simpleName + "(alpha=" + background.alpha + ")"
        }

        val layoutParams = view.layoutParams
        val layoutInfo = if (layoutParams == null) {
            "none"
        } else {
            layoutParams.javaClass.simpleName + "(" +
                layoutParams.width + "x" + layoutParams.height + ")"
        }

        builder.append("\n")
            .append(path)
            .append(" ")
            .append(view.javaClass.name)
            .append(" id=")
            .append(resourceName)
            .append(" size=")
            .append(view.width)
            .append("x")
            .append(view.height)
            .append(" measured=")
            .append(view.measuredWidth)
            .append("x")
            .append(view.measuredHeight)
            .append(" visibility=")
            .append(view.visibility)
            .append(" shown=")
            .append(view.isShown)
            .append(" alpha=")
            .append(view.alpha)
            .append(" translationY=")
            .append(view.translationY)
            .append(" global=")
            .append(globallyVisible)
            .append(":")
            .append(visibleRect)
            .append(" background=")
            .append(backgroundInfo)
            .append(" layout=")
            .append(layoutInfo)

        if (view is ViewGroup) {
            builder.append(" children=").append(view.childCount)
            for (index in 0 until view.childCount) {
                if (count[0] >= MAX_NODES) break
                val child = view.getChildAt(index)
                appendView(child, path + "/" + index, depth + 1, builder, count)
            }
        }
    }
}
