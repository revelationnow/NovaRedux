package com.novaredux.launcher.modes

import android.app.Activity
import android.app.Application
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.graphics.drawable.Drawable
import android.os.Bundle
import android.view.View
import android.view.WindowManager
import androidx.core.graphics.drawable.toDrawable
import com.novaredux.launcher.R
import com.novaredux.launcher.data.LauncherPrefs
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import java.lang.ref.WeakReference

// The modes' window look (#26): every NovaRedux window painted as the modes
// that are on say (ModeLayer.look), through activity lifecycle callbacks, so
// the screens themselves know nothing of it. A window that shows the
// wallpaper (home, and Settings for its Home screen preview) gets the plain
// colour in its place; every window gets the filter, drawn through a
// hardware layer on its root view. Menus and sheets are windows of their own
// and keep their colours.
object ModeWindows {

    private var look: WindowLook? = null
    private val open = mutableListOf<WeakReference<Activity>>()

    fun install(app: Application, prefs: Flow<LauncherPrefs>) {
        app.registerActivityLifecycleCallbacks(object : Application.ActivityLifecycleCallbacks {
            override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) {
                open.removeAll { it.get() == null }
                open += WeakReference(activity)
            }

            override fun onActivityResumed(activity: Activity) = paint(activity)

            override fun onActivityDestroyed(activity: Activity) {
                open.removeAll { it.get() == null || it.get() === activity }
            }

            override fun onActivityStarted(activity: Activity) = Unit
            override fun onActivityPaused(activity: Activity) = Unit
            override fun onActivityStopped(activity: Activity) = Unit
            override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) = Unit
        })
        MainScope().launch {
            prefs.map(ModeLayer::look).distinctUntilChanged().collect { next ->
                look = next
                open.mapNotNull { it.get() }.forEach(::paint)
            }
        }
    }

    private fun paint(activity: Activity) {
        val window = activity.window ?: return
        val root = window.decorView
        val filter = look?.filter
        if (filter != null) {
            val paint = Paint().apply { colorFilter = ColorMatrixColorFilter(matrix(filter)) }
            root.setLayerType(View.LAYER_TYPE_HARDWARE, paint)
            root.setTag(R.id.tag_mode_filter, true)
        } else if (root.getTag(R.id.tag_mode_filter) == true) {
            root.setLayerType(View.LAYER_TYPE_NONE, null)
            root.setTag(R.id.tag_mode_filter, false)
        }
        val showsWallpaper = window.attributes.flags and WindowManager.LayoutParams.FLAG_SHOW_WALLPAPER != 0
        if (showsWallpaper) paintBackground(activity, look?.background)
    }

    // The plain colour over the wallpaper, and the window's own background
    // back once no mode wants one.
    private fun paintBackground(activity: Activity, color: Int?) {
        val window = activity.window
        val root = window.decorView
        val saved = root.getTag(R.id.tag_mode_background) as? Saved
        when {
            color != null -> {
                if (saved == null) root.setTag(R.id.tag_mode_background, Saved(root.background))
                window.setBackgroundDrawable(color.toDrawable())
            }
            saved != null -> {
                window.setBackgroundDrawable(saved.background)
                root.setTag(R.id.tag_mode_background, null)
            }
        }
    }

    private class Saved(val background: Drawable?)

    private fun matrix(filter: WindowFilter): ColorMatrix = ColorMatrix().apply {
        setSaturation(0f)
        if (filter == WindowFilter.INK) postConcat(contrast(INK_CONTRAST))
    }

    // Each channel spread out from the middle grey.
    private fun contrast(scale: Float): ColorMatrix {
        val shift = (1f - scale) * MIDDLE_GREY
        return ColorMatrix(
            floatArrayOf(
                scale, 0f, 0f, 0f, shift,
                0f, scale, 0f, 0f, shift,
                0f, 0f, scale, 0f, shift,
                0f, 0f, 0f, 1f, 0f
            )
        )
    }

    private const val INK_CONTRAST = 1.35f
    private const val MIDDLE_GREY = 127.5f
}
