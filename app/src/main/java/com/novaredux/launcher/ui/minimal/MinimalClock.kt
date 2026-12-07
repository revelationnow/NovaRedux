package com.novaredux.launcher.ui.minimal

import android.content.ContentUris
import android.content.Intent
import android.provider.AlarmClock
import android.provider.CalendarContract
import android.text.format.DateFormat
import android.view.View
import android.widget.TextClock
import com.novaredux.launcher.runLogged
import java.util.Locale

// Minimal mode's clock (#40), on unless turned off, as Niagara starts: the
// time, large, over the date. A tap on the time opens the alarms (the clock
// app), one on the date the calendar at today; a touch and hold on either
// goes to `onHold` (another widget, or hiding the clock). Each TextClock
// keeps itself to the minute.
internal class MinimalClock(private val time: TextClock, private val date: TextClock, onHold: (View) -> Unit) {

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

    fun style(color: Int, shadow: Boolean) {
        for (view in listOf(time, date)) {
            view.setTextColor(color)
            MinimalShadow.apply(view, shadow)
        }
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
        const val DATE_SKELETON = "EEEEMMMMd"
    }
}
