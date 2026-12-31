package com.novaredux.launcher.ui.minimal

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import androidx.core.graphics.get
import androidx.core.graphics.scale
import com.novaredux.launcher.modes.minimal.MinimalLook
import com.novaredux.launcher.runLogged
import java.io.File
import java.util.concurrent.Executors
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

// Minimal mode's own photo (#40), kept in NovaRedux's storage as a font file
// is, too big for the settings themselves: they hold its stamp (MinimalLook),
// and a phone restored without the file shows the wallpaper.
object MinimalPhoto {

    private val loader = Executors.newSingleThreadExecutor()
    private val main = Handler(Looper.getMainLooper())

    // The last one read, kept over a recreate, so home doesn't flash the
    // wallpaper on a theme change. Main thread only.
    private var loaded: Pair<String, Bitmap>? = null

    fun exists(context: Context, stamp: String): Boolean = stamp.isNotEmpty() && file(context, stamp).isFile

    // The picked picture, scaled down to what a screen needs and saved in
    // the last one's place: its stamp, or null when it can't be read.
    fun import(context: Context, uri: Uri): String? = runLogged("save Minimal mode's photo") {
        val source = ImageDecoder.createSource(context.contentResolver, uri)
        val bitmap = ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
            val by = shrink(info.size.width, info.size.height)
            decoder.setTargetSize((info.size.width / by).toInt(), (info.size.height / by).toInt())
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
        }
        val stamp = MinimalLook.photoStamp(System.currentTimeMillis(), luminance(bitmap))
        val saved = file(context, stamp)
        saved.parentFile?.mkdirs()
        saved.outputStream().use { bitmap.compress(webp(), QUALITY, it) }
        saved.parentFile?.listFiles()?.filter { it != saved }?.forEach { it.delete() }
        stamp
    }.getOrNull()

    // The photo, at once if it is the last one read, else once it has been.
    fun load(context: Context, stamp: String, onReady: (Bitmap) -> Unit) {
        loaded?.takeIf { it.first == stamp }?.let { return onReady(it.second) }
        val file = file(context, stamp)
        loader.execute {
            val bitmap = runCatching { BitmapFactory.decodeFile(file.path) }.getOrNull() ?: return@execute
            main.post {
                loaded = stamp to bitmap
                onReady(bitmap)
            }
        }
    }

    private fun file(context: Context, stamp: String) =
        File(File(context.filesDir, DIR), "${MinimalLook.photoFile(stamp)}.webp")

    // By how much: down to covering a big phone's screen either way round,
    // and never more pixels than memory should give one background.
    private fun shrink(width: Int, height: Int): Float {
        val cover = min(width, height) / SHORT_SIDE
        val room = sqrt(width.toFloat() * height / MOST_PIXELS)
        return max(1f, max(cover, room))
    }

    // How light it is on the whole: a small copy's pixels, averaged.
    private fun luminance(bitmap: Bitmap): Double {
        var small = bitmap
        // By halves, so each pixel of the original counts.
        while (small.width > SAMPLE * 2 && small.height > SAMPLE * 2) {
            small = small.scale(small.width / 2, small.height / 2)
        }
        small = small.scale(SAMPLE, SAMPLE)
        var sum = 0.0
        for (x in 0 until SAMPLE) for (y in 0 until SAMPLE) sum += MinimalLook.luminance(small[x, y])
        return sum / (SAMPLE * SAMPLE)
    }

    @Suppress("DEPRECATION")
    private fun webp(): Bitmap.CompressFormat = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        Bitmap.CompressFormat.WEBP_LOSSY
    } else {
        Bitmap.CompressFormat.WEBP
    }

    private const val DIR = "minimal"
    private const val QUALITY = 90
    private const val SHORT_SIDE = 1440f
    private const val MOST_PIXELS = 6_000_000f
    private const val SAMPLE = 16
}
