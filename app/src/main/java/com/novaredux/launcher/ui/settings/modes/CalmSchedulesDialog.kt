package com.novaredux.launcher.ui.settings.modes

import android.app.TimePickerDialog
import android.content.Context
import android.text.format.DateFormat
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.novaredux.launcher.R
import com.novaredux.launcher.data.LauncherPrefs
import com.novaredux.launcher.data.Pref
import com.novaredux.launcher.modes.calm.CalmSchedule
import com.novaredux.launcher.ui.LauncherViewModel
import java.time.DayOfWeek
import java.time.format.TextStyle
import java.util.Calendar

// Calm mode's schedules (#29): the list, each one changed or removed with a
// tap, and a new one as its days, then the time it starts, then the time it
// ends, in the phone's 12- or 24-hour clock.
internal object CalmSchedulesDialog {

    // A new schedule starts as weekdays, nine to five.
    private const val DEFAULT_START = 9 * CalmSchedule.MINUTES_PER_HOUR
    private const val DEFAULT_END = 17 * CalmSchedule.MINUTES_PER_HOUR
    private val WEEKDAYS = DayOfWeek.entries.filter { it < DayOfWeek.SATURDAY }.toSet()
    private val WEEKEND = setOf(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY)

    fun show(context: Context, viewModel: LauncherViewModel) {
        val schedules = CalmSchedule.all(viewModel.state.value.prefs.modeCalmSchedules)
        val builder = MaterialAlertDialogBuilder(context)
            .setTitle(R.string.mode_calm_schedules)
            .setPositiveButton(R.string.mode_calm_schedule_add) { _, _ -> pickDays(context, viewModel, null) }
            .setNegativeButton(R.string.ok, null)
        if (schedules.isEmpty()) {
            builder.setMessage(R.string.mode_calm_schedules_none)
        } else {
            val labels = schedules.map { describe(context, it) }.toTypedArray()
            builder.setItems(labels) { _, which -> change(context, viewModel, schedules[which]) }
        }
        builder.show()
    }

    // The Schedules row's line: none, the one, or the first and how many more.
    fun summary(context: Context, prefs: LauncherPrefs): String {
        val schedules = CalmSchedule.all(prefs.modeCalmSchedules)
        val first = schedules.firstOrNull() ?: return context.getString(R.string.mode_calm_schedules_off)
        return if (schedules.size == 1) {
            describe(context, first)
        } else {
            context.getString(R.string.mode_calm_schedules_more, describe(context, first), schedules.size - 1)
        }
    }

    private fun change(context: Context, viewModel: LauncherViewModel, schedule: CalmSchedule) {
        val choices = arrayOf(context.getString(R.string.edit), context.getString(R.string.remove))
        MaterialAlertDialogBuilder(context)
            .setTitle(describe(context, schedule))
            .setItems(choices) { _, which ->
                if (which == 0) pickDays(context, viewModel, schedule) else save(viewModel, schedule, null)
            }
            .show()
    }

    private fun pickDays(context: Context, viewModel: LauncherViewModel, old: CalmSchedule?) {
        val days = DayOfWeek.entries
        val checked = BooleanArray(days.size) { days[it] in (old?.days ?: WEEKDAYS) }
        val names = days.map { it.getDisplayName(TextStyle.FULL, locale(context)) }.toTypedArray()
        MaterialAlertDialogBuilder(context)
            .setTitle(R.string.mode_calm_schedule_days)
            .setMultiChoiceItems(names, checked) { _, which, on -> checked[which] = on }
            .setPositiveButton(R.string.next) { _, _ ->
                val picked = days.filterIndexed { index, _ -> checked[index] }.toSet()
                if (picked.isNotEmpty()) pickTimes(context, viewModel, old, picked)
            }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    private fun pickTimes(context: Context, viewModel: LauncherViewModel, old: CalmSchedule?, days: Set<DayOfWeek>) {
        val is24Hour = DateFormat.is24HourFormat(context)
        val from = old?.start ?: DEFAULT_START
        val until = old?.end ?: DEFAULT_END
        TimePickerDialog(
            context,
            { _, startHour, startMinute ->
                TimePickerDialog(
                    context,
                    { _, endHour, endMinute ->
                        val start = startHour * CalmSchedule.MINUTES_PER_HOUR + startMinute
                        val end = endHour * CalmSchedule.MINUTES_PER_HOUR + endMinute
                        save(viewModel, old, CalmSchedule(days, start, end))
                    },
                    until / CalmSchedule.MINUTES_PER_HOUR, until % CalmSchedule.MINUTES_PER_HOUR, is24Hour
                ).apply { setTitle(context.getString(R.string.mode_calm_schedule_until)) }.show()
            },
            from / CalmSchedule.MINUTES_PER_HOUR, from % CalmSchedule.MINUTES_PER_HOUR, is24Hour
        ).apply { setTitle(context.getString(R.string.mode_calm_schedule_from)) }.show()
    }

    // `next` in the place of `old`, worked out from the stored schedules.
    private fun save(viewModel: LauncherViewModel, old: CalmSchedule?, next: CalmSchedule?) {
        viewModel.update(Pref.modeCalmSchedules) { stored ->
            stored.modeCalmSchedules.filterNot { old != null && CalmSchedule.parse(it) == old }.toSet() +
                listOfNotNull(next?.encode())
        }
    }

    fun describe(context: Context, schedule: CalmSchedule): String =
        context.getString(
            R.string.mode_calm_schedule_range,
            days(context, schedule.days), time(context, schedule.start), time(context, schedule.end)
        )

    private fun days(context: Context, days: Set<DayOfWeek>): String = when (days) {
        DayOfWeek.entries.toSet() -> context.getString(R.string.mode_calm_every_day)
        WEEKDAYS -> context.getString(R.string.mode_calm_weekdays)
        WEEKEND -> context.getString(R.string.mode_calm_weekends)
        else -> days.sorted().joinToString(", ") { it.getDisplayName(TextStyle.SHORT, locale(context)) }
    }

    private fun time(context: Context, minute: Int): String {
        val time = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, minute / CalmSchedule.MINUTES_PER_HOUR)
            set(Calendar.MINUTE, minute % CalmSchedule.MINUTES_PER_HOUR)
        }
        return DateFormat.getTimeFormat(context).format(time.time)
    }

    private fun locale(context: Context) = context.resources.configuration.locales[0]
}
