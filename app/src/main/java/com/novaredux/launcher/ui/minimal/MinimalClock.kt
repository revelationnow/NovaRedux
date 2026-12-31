package com.novaredux.launcher.ui.minimal

import android.content.ContentUris
import android.content.Intent
import android.graphics.Typeface
import android.provider.AlarmClock
import android.provider.CalendarContract
import android.text.format.DateFormat
import android.util.TypedValue
import android.view.View
import android.widget.TextClock
import com.novaredux.launcher.modes.minimal.MinimalClockStyle
import com.novaredux.launcher.runLogged
import java.util.Locale

// Minimal mode's clock (#40), on unless turned off, as Niagara starts: the
// time, large, over the date. A tap on the time opens the alarms (the clock
// app), one on the date the calendar at today; a touch and hold on either
// goes to `onHold` (another widget, or hiding the clock). Each TextClock
// keeps itself to the minute.
internal class MinimalClock(private val time: TextClock, private val date: TextClock, onHold: (View) -> Unit) {

    private var shape: Pair<MinimalClockStyle, Typeface?>? = null

    init {
        // The date in the phone's own words and order: "Monday, December 7".
        val pattern = DateFormat.getBestDateTimePattern(Locale.getDefault(), DATE_SKELETON)
        date.format12Hour = pattern
        date.format24Hour = pattern
        time.setOnClickListener { open(it, Intent(AlarmClock.ACTION_SHOW_ALARMS)) }
        date.setOnClickListener { open(it, calendarToday()) }
        for (view in listOf(time, date)) {
            view.setOnLongClickListener {
                onHold(it)
                true
            }
        }
    }

    // font: the names' own, which the clock takes too; null for the
    // system's, in the style's weight.
    fun style(color: Int, shadow: Boolean, style: MinimalClockStyle, font: Typeface?) {
        for (view in listOf(time, date)) {
            view.setTextColor(color)
            MinimalShadow.apply(view, shadow)
        }
        val next = style to font
        if (next == shape) return
        shape = next
        val stacked = style == MinimalClockStyle.STACKED
        time.format12Hour = if (stacked) "hh\nmm" else "h:mm"
        time.format24Hour = if (stacked) "HH\nmm" else "H:mm"
        time.setLineSpacing(0f, if (stacked) STACKED_LINES else 1f)
        time.setTextSize(TypedValue.COMPLEX_UNIT_SP, sizeOf(style))
        time.typeface = when (style) {
            MinimalClockStyle.BOLD, MinimalClockStyle.STACKED ->
                Typeface.create(font ?: Typeface.DEFAULT, Typeface.BOLD)
            else -> font ?: Typeface.create("sans-serif-light", Typeface.NORMAL)
        }
        date.typeface = font ?: Typeface.DEFAULT
    }

    private fun sizeOf(style: MinimalClockStyle): Float = when (style) {
        MinimalClockStyle.LIGHT, MinimalClockStyle.BOLD -> LARGE_SP
        MinimalClockStyle.STACKED -> STACKED_SP
        MinimalClockStyle.SMALL -> SMALL_SP
    }

    // Blind-started, as the search bar's date is: with nothing to open it,
    // the tap does nothing.
    private fun open(view: View, intent: Intent) {
        runLogged("open from the clock") {
            view.context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
    }

    // The documented "open calendar at a day" link.
    private fun calendarToday(): Intent = Intent(
        Intent.ACTION_VIEW,
        CalendarContract.CONTENT_URI.buildUpon()
            .appendPath("time")
            .also { ContentUris.appendId(it, System.currentTimeMillis()) }
            .build()
    )

    private companion object {
        const val LARGE_SP = 60f
        const val STACKED_SP = 80f
        const val SMALL_SP = 32f
        const val STACKED_LINES = 0.85f
        const val DATE_SKELETON = "EEEEMMMMd"
    }
}
