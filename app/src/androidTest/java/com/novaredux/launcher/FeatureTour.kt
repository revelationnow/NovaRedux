package com.novaredux.launcher

import android.Manifest
import android.accessibilityservice.AccessibilityServiceInfo
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.UiAutomation
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.ComponentName
import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.pm.LauncherApps
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.Rect
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.net.Uri
import android.os.Build
import android.os.Process
import android.os.SystemClock
import android.os.UserManager
import android.provider.CalendarContract
import android.text.format.DateUtils
import android.util.Log
import android.view.InputDevice
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.EditText
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.runner.lifecycle.ActivityLifecycleMonitorRegistry
import androidx.test.runner.lifecycle.Stage
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.Configurator
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.StaleObjectException
import androidx.test.uiautomator.UiObject2
import androidx.test.uiautomator.Until
import com.novaredux.launcher.data.ContainerType
import com.novaredux.launcher.data.ItemType
import com.novaredux.launcher.data.DrawerGroup
import com.novaredux.launcher.data.LaunchableApp
import com.novaredux.launcher.data.LauncherItem
import com.novaredux.launcher.data.Pref
import com.novaredux.launcher.data.ShutterWidgets
import com.novaredux.launcher.data.StackedWidget
import com.novaredux.launcher.data.novaReduxStore
import com.novaredux.launcher.modes.minimal.MinimalFavorites
import com.novaredux.launcher.modes.minimal.MinimalLook
import com.novaredux.launcher.modes.minimal.MinimalWidgets
import com.novaredux.launcher.notification.SummaryRules
import com.novaredux.launcher.notification.NovaReduxNotificationListener
import com.novaredux.launcher.onboarding.DefaultLayoutBuilder
import com.novaredux.launcher.ui.DesktopSearchBarConfig
import com.novaredux.launcher.ui.FontFiles
import com.novaredux.launcher.ui.NotificationLabels
import com.novaredux.launcher.ui.SearchBarConfig
import com.novaredux.launcher.ui.minimal.MinimalPhoto
import com.novaredux.launcher.ui.minimal.WaveAlphabetView
import com.novaredux.launcher.widget.NovaReduxWidgetHost
import java.io.File
import java.time.LocalTime
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.ConcurrentHashMap
import java.util.regex.Pattern
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

// The offline features from other launchers (#4 to #17), each set up and
// used on an emulator as a person would use it: what it should show is
// looked for on the screen, and each step is photographed. The Screens
// workflow runs it with `tour FeatureTour`; results.txt, printed beside the
// pictures, says per feature what was seen, and the run fails if a step did.
//
// `-e features units,stack` picks steps by name (all by default). Each step
// starts from the settings and the home screen as the tour's own first-run
// setup left them. The tour changes the emulator for good (an accessibility
// service on, notification access, a calendar event, a PIN while the lock
// step runs): run it on a throwaway emulator, never on a phone.
@RunWith(AndroidJUnit4::class)
class FeatureTour {

    private val instrumentation = InstrumentationRegistry.getInstrumentation()

    // Other accessibility services keep running beside the test's own
    // connection: the launcher's runs the power menu, screenshots and split
    // screen.
    private val automation: UiAutomation by lazy {
        instrumentation.getUiAutomation(UiAutomation.FLAG_DONT_SUPPRESS_ACCESSIBILITY_SERVICES).apply {
            serviceInfo = serviceInfo.apply {
                flags = flags or AccessibilityServiceInfo.FLAG_RETRIEVE_INTERACTIVE_WINDOWS
            }
        }
    }
    private val device: UiDevice by lazy {
        Configurator.getInstance().setUiAutomationFlags(UiAutomation.FLAG_DONT_SUPPRESS_ACCESSIBILITY_SERVICES)
        automation
        UiDevice.getInstance(instrumentation)
    }
    private val context = instrumentation.targetContext
    private val appId = context.packageName
    private val graph = context.appGraph
    private val args = InstrumentationRegistry.getArguments()
    private val notifications: NotificationManager by lazy { context.getSystemService(NotificationManager::class.java) }
    private val serial: Long by lazy {
        context.getSystemService(UserManager::class.java).getSerialNumberForUser(Process.myUserHandle())
    }
    private val apps: List<LaunchableApp> by lazy {
        context.getSystemService(LauncherApps::class.java).getActivityList(null, Process.myUserHandle()).map {
            LaunchableApp(it.componentName.packageName, it.componentName.className, it.label.toString(), serial)
        }
    }
    private val glance = ComponentName(context.packageName, "com.novaredux.launcher.widget.GlanceWidget")

    private lateinit var dir: File
    private lateinit var storeBefore: Preferences
    private lateinit var homeItems: List<LauncherItem>
    private var cols = 0
    private var shots = 0

    @Test
    fun tour() {
        dir = File(context.getExternalFilesDir(null), "screens").apply {
            deleteRecursively()
            mkdirs()
        }
        device.executeShellCommand("svc power stayon true")
        device.wakeUp()
        prepare()
        val steps = linkedMapOf<String, () -> String>(
            "units" to ::units,
            "typed" to ::typedActions,
            "calendar" to ::calendarSearch,
            "font" to ::labelFont,
            "stack" to ::widgetStack,
            "stack-scroll" to ::stackScroll,
            "stack-swipe" to ::stackSwipe,
            "stack-add" to ::stackAdd,
            "edit-sheet" to ::editSheetDrags,
            "panel" to ::widgetPanel,
            "blur" to ::blur,
            "recents" to ::recentsRow,
            "rotate" to ::rotateInPlace,
            "gestures" to ::gestureActions,
            "pairs" to ::appPairs,
            "notification-text" to ::notificationText,
            "summary" to ::notificationSummary,
            "screen-time" to ::screenTime,
            "calm" to ::calmMode,
            "calm-tabs" to ::calmTabs,
            "calm-chosen" to ::calmChosenApps,
            "calm-greyscale" to ::calmGreyscale,
            "calm-color" to ::calmColorCorrection,
            "easy" to ::easy,
            "color-blind" to ::colorBlind,
            "minimal" to ::minimal,
            "minimal-wave" to ::minimalWave,
            "minimal-search" to ::minimalSearch,
            "minimal-look" to ::minimalLook,
            "minimal-photo" to ::minimalPhoto,
            "minimal-widgets" to ::minimalWidgets,
            "minimal-widgets-kept" to ::minimalWidgetsKept,
            "minimal-widgets-restore" to ::minimalWidgetsRestore,
            "minimal-widgets-size" to ::minimalWidgetsSize,
            "minimal-scroll" to ::minimalScroll,
            "minimal-favorites" to ::minimalFavorites,
            "minimal-recents" to ::minimalRecents,
            "minimal-many" to ::minimalMany,
            "minimal-return" to ::minimalReturn,
            "tiles" to ::tiles,
            "eink" to ::einkCalmNames,
            "eink-off" to ::einkOff,
            "eink-drawer" to ::einkDrawer,
            "eink-color" to ::einkColor,
            // Last: it sets a PIN while it runs.
            "lock" to ::hiddenAppsLock
        )
        val only = args.getString("features")?.split(',')?.map { it.trim() }?.toSet()
        val results = steps.filterKeys { only == null || it in only }.map { (name, step) ->
            reset()
            val outcome = runCatching { step() }.fold(
                onSuccess = { "PASS $name: $it" },
                onFailure = { "FAIL $name: ${it.message ?: it}" }
            )
            if (outcome.startsWith("FAIL")) shot("$name-failed")
            Log.i(TAG, outcome)
            outcome
        }
        File(dir, "results.txt").writeText(results.joinToString("\n", postfix = "\n"))
        assertTrue(results.joinToString("\n"), results.none { it.startsWith("FAIL") })
    }

    // ---- Steps: each returns what it saw, or throws what it didn't --------

    // #8: the units added to the calculator.
    private fun units(): String {
        showHome()
        search("60 miles per hour in km/h")
        check(device.wait(Until.hasObject(By.textContains("96.56")), WAIT_MS)) { "no conversion for 60 mph" }
        shot("units-speed")
        retype("2 cups in ml")
        check(device.wait(Until.hasObject(By.textContains("473.17")), WAIT_MS)) { "no conversion for 2 cups" }
        shot("units-volume")
        return "60 mph came out as 96.56 km/h and 2 cups as 473.18 ml"
    }

    // #9: a typed number and a typed address get their own rows.
    private fun typedActions(): String {
        setPrefs { it[booleanPreferencesKey(Pref.searchTypedActions.key.name)] = true }
        showHome()
        search("+1 650 555 0123")
        check(device.wait(Until.hasObject(By.textStartsWith(CALL)), WAIT_MS)) { "no Call row for a typed number" }
        shot("typed-number")
        retype("example.org")
        check(device.wait(Until.hasObject(By.textStartsWith(OPEN)), WAIT_MS)) { "no Open row for a typed address" }
        shot("typed-address")
        return "a typed number offered Call, a typed address Open"
    }

    // #7: an event in the phone's calendar comes up in search.
    private fun calendarSearch(): String {
        addCalendarEvent("Dentist appointment")
        setPrefs { it[booleanPreferencesKey(Pref.searchCalendar.key.name)] = true }
        showHome()
        search("dentist")
        check(device.wait(Until.hasObject(By.textContains("Dentist appointment")), WAIT_MS)) {
            "the calendar event didn't come up"
        }
        shot("calendar")
        return "an event added to the phone's calendar came up for \"dentist\""
    }

    // #6: a font file for the labels, taken in as Label font > Font file takes
    // one, from the phone's own fonts.
    private fun labelFont(): String {
        val font = FONTS.map { File(SYSTEM_FONTS, it) }.firstOrNull { it.canRead() } ?: error("no font file to try")
        val name = FontFiles.importLabelFont(context, Uri.fromFile(font)) ?: error("${font.name} wasn't taken in")
        setPrefs {
            it[stringPreferencesKey(Pref.labelFont.key.name)] = "FILE"
            it[stringPreferencesKey(Pref.labelFontFile.key.name)] = FontFiles.stamp(name, System.currentTimeMillis())
        }
        layout(listOf(appItem(app(*SETTINGS), 0, ROW), appItem(app(*CLOCKS), 1, ROW)))
        showHome()
        shot("font")
        return "labels in ${font.name}, taken in as $name (see the picture)"
    }

    // #10 and #13: NovaRedux's glance widget stacked on another widget, and a
    // sideways swipe on the stack turning it.
    private fun widgetStack(): String {
        allowWidgets()
        val other = otherWidget() ?: error("no widget but NovaRedux's own to stack")
        val first = bind(other.provider)
        val second = bind(glance)
        val stack = LauncherItem(
            id = "tour-stack", itemType = ItemType.WIDGET, container = ContainerType.WORKSPACE,
            page = 0, cellX = 0, cellY = 0, spanX = cols, spanY = 2,
            appWidgetId = first, widgetProvider = other.provider.flattenToString(),
            label = other.loadLabel(context.packageManager),
            stack = listOf(StackedWidget(second, glance.flattenToString(), serial, "At a glance")),
            stackShown = 1
        )
        val marker = app(*SETTINGS)
        layout(listOf(stack, appItem(marker, 0, ROW)))
        showHome()
        val date = glanceDate()
        val shown = device.wait(Until.findObject(By.text(date)), WAIT_MS)
            ?: error("the glance widget didn't show \"$date\" on top of the stack")
        shot("stack-glance")
        val y = shown.visibleCenter.y
        device.swipe(device.displayWidth * 4 / 5, y, device.displayWidth / 5, y, FLICK_STEPS)
        check(device.wait(Until.gone(By.text(date)), WAIT_MS)) { "a sideways swipe on the stack didn't turn it" }
        check(device.hasObject(By.desc(marker.label))) { "the swipe changed the page instead of turning the stack" }
        shot("stack-turned")
        return "the glance widget showed \"$date\" on a stack with ${stack.label}; a swipe turned it"
    }

    // #10: scrolling on a stack, at a finger's pace. The showing widget's
    // views are swapped for a long list (a list widget's stand-in), then:
    // a drag up and back down on it, a press held a moment before a drag,
    // a sideways drag, and a drag up on the other, unscrolling widget. Each
    // is photographed with what it left up (the widget picker, edit mode,
    // the stack's menu, the drawer) and how many Backs that took to close.
    private fun stackScroll(): String {
        allowWidgets()
        val other = otherWidget() ?: error("no widget but NovaRedux's own to stack")
        val first = bind(other.provider)
        val second = bind(glance)
        val stack = LauncherItem(
            id = "tour-stack", itemType = ItemType.WIDGET, container = ContainerType.WORKSPACE,
            page = 0, cellX = 0, cellY = 0, spanX = cols, spanY = 2,
            appWidgetId = first, widgetProvider = other.provider.flattenToString(),
            label = other.loadLabel(context.packageManager),
            stack = listOf(StackedWidget(second, glance.flattenToString(), serial, "At a glance")),
            stackShown = 1
        )
        layout(listOf(stack, appItem(app(*SETTINGS), 0, ROW)))
        showHome()
        device.wait(Until.findObject(By.text(glanceDate())), WAIT_MS) ?: error("the stack's glance widget didn't show")
        onLauncher { launcher ->
            val host = widgetHost(launcher.window.decorView, second) ?: error("no host view for the glance widget")
            host.updateAppWidget(listViews())
        }
        val list = device.wait(Until.findObject(By.text("Row 1")), WAIT_MS)?.parent?.visibleBounds
            ?: error("the list didn't show in the stack")
        val x = list.centerX()
        val reach = list.height() * 2 / 5
        val seen = mutableListOf<String>()
        fun tried(name: String, from: android.graphics.Point, to: android.graphics.Point, holdMs: Long = TAP_MS) {
            fingerDrag(from, to, holdMs)
            SystemClock.sleep(SETTLE_MS)
            val up = overHome()
            shot("stack-scroll-$name")
            val row = firstListRow(second)
            seen += "$name: " + (if (up.isEmpty()) "nothing up" else "$up up, " + closedBy()) + ", list at row $row"
        }
        val middle = android.graphics.Point(x, list.centerY())
        tried("up", middle, android.graphics.Point(x, list.centerY() - reach))
        tried("down", middle, android.graphics.Point(x, list.centerY() + reach))
        tried("held", middle, android.graphics.Point(x, list.centerY() - reach), HELD_MS)
        tried("sideways", middle, android.graphics.Point(list.left + list.width() / 8, list.centerY()))
        tried("other-up", middle, android.graphics.Point(x, list.centerY() - reach))
        val result = seen.joinToString("; ")
        check(seen.none { "picker" in it || "edit mode" in it }) { result }
        check(seen.none { "didn't close" in it }) { result }
        return result
    }

    // #10: an up and a down swipe on a stack at a real finger's speed (each
    // move well past the slop, so no long press). Anoop saw a list of
    // widgets slide up from the bottom and stay: edit mode's widget sheet
    // is a bottom sheet in the same CoordinatorLayout, so its state and
    // place are read after each, as well as what else is up. First with
    // the home swipes bound to nothing, so the views get the whole stream
    // as they do under a widget's scrolling content; then on a list.
    private fun stackSwipe(): String {
        val unbound = setOf("SWIPE_UP:NONE", "SWIPE_DOWN:NONE")
        setPrefs { it[stringSetPreferencesKey(Pref.gestureBindings.key.name)] = unbound }
        val (glanceId, box) = plainStack()
        val x = box.centerX().toFloat()
        val y = box.centerY().toFloat()
        val step = device.displayHeight / SWIPE_SHARE / QUICK_STEPS.toFloat()
        val seen = mutableListOf<String>()
        val swipes = listOf("up" to -1, "down" to 1, "list-up" to -1, "list-down" to 1)
        for ((name, sign) in swipes) {
            // Then the same on a list, as a list widget's content, with the
            // home swipes back as they come.
            if (name == "list-up") {
                setPrefs { it.remove(stringSetPreferencesKey(Pref.gestureBindings.key.name)) }
                showHome()
                onLauncher { launcher ->
                    widgetHost(launcher.window.decorView, glanceId)?.updateAppWidget(listViews())
                }
                device.wait(Until.findObject(By.text("Row 1")), WAIT_MS) ?: error("the list didn't show in the stack")
            }
            val down = SystemClock.uptimeMillis()
            touch(down, down, MotionEvent.ACTION_DOWN, x, y)
            for (i in 1..QUICK_STEPS) {
                touch(down, SystemClock.uptimeMillis(), MotionEvent.ACTION_MOVE, x, y + sign * step * i)
                if (i == QUICK_STEPS / 2) snap("stack-swipe-$name-mid")
            }
            touch(down, SystemClock.uptimeMillis(), MotionEvent.ACTION_UP, x, y + sign * step * QUICK_STEPS)
            SystemClock.sleep(SETTLE_MS)
            // A swipe down that the shade took is put back.
            device.executeShellCommand("cmd statusbar collapse")
            val sheet = editSheet()
            val up = overHome()
            shot("stack-swipe-$name")
            val row = if (name.startsWith("list")) ", list at row ${firstListRow(glanceId)}" else ""
            val also = if (up.isEmpty()) "nothing else up" else "$up up, " + closedBy()
            seen += "$name: edit sheet $sheet$row; $also"
            if (sheet != "hidden") {
                device.pressBack()
                SystemClock.sleep(SETTLE_MS)
                seen += "after Back the edit sheet ${editSheet()}"
                closeEditSheet()
            }
        }
        val result = seen.joinToString("; ")
        check(seen.none { "picker" in it || "edit mode" in it || "sheet shown" in it }) { result }
        return result
    }

    // #10: Add a widget to this stack, from the stack's menu, opens the
    // picker; it closes with Back, with a tap above it, and with a drag
    // down.
    private fun stackAdd(): String {
        plainStack()
        val closed = listOf("Back", "a tap above it", "a drag down").mapIndexed { i, way ->
            device.wait(Until.findObject(By.text(glanceDate())), WAIT_MS)?.longClick()
                ?: error("the stack's glance widget isn't showing")
            val add = device.wait(Until.findObject(By.text(context.getString(R.string.stack_add_widget))), WAIT_MS)
                ?: error("the stack's menu has no ${context.getString(R.string.stack_add_widget)}")
            add.click()
            check(device.wait(Until.hasObject(By.res(appId, "widgetPickerRecycler")), WAIT_MS)) {
                "Add a widget to this stack opened no picker"
            }
            SystemClock.sleep(SETTLE_MS)
            if (i == 0) shot("stack-add-picker")
            when (i) {
                0 -> device.pressBack()
                1 -> device.click(device.displayWidth / 2, device.displayHeight / TOP_TAP_SHARE)
                else -> {
                    val top = device.findObject(By.res(appId, "widgetSearch"))?.visibleBounds?.top
                        ?: (device.displayHeight / 2)
                    val x = device.displayWidth / 2
                    device.swipe(x, top, x, device.displayHeight - 1, FLICK_STEPS)
                }
            }
            val gone = device.wait(Until.gone(By.res(appId, "widgetPickerRecycler")), WAIT_MS)
            if (!gone) {
                shot("stack-add-stuck")
                repeat(MAX_BACKS) { device.pressBack() }
            }
            "$way " + if (gone) "closed it" else "left it up"
        }
        val result = "the picker from the stack's menu: " + closed.joinToString(", ")
        check(closed.all { it.endsWith("closed it") }) { result }
        return result
    }

    // A two-widget stack on page 0 (another app's widget and the glance
    // widget, showing): its glance widget's id and the stack's bounds.
    private fun plainStack(): Pair<Int, android.graphics.Rect> {
        allowWidgets()
        val other = otherWidget() ?: error("no widget but NovaRedux's own to stack")
        val first = bind(other.provider)
        val second = bind(glance)
        val stack = LauncherItem(
            id = "tour-stack", itemType = ItemType.WIDGET, container = ContainerType.WORKSPACE,
            page = 0, cellX = 0, cellY = 0, spanX = cols, spanY = 2,
            appWidgetId = first, widgetProvider = other.provider.flattenToString(),
            label = other.loadLabel(context.packageManager),
            stack = listOf(StackedWidget(second, glance.flattenToString(), serial, "At a glance")),
            stackShown = 1
        )
        layout(listOf(stack, appItem(app(*SETTINGS), 0, ROW)))
        showHome()
        device.wait(Until.findObject(By.text(glanceDate())), WAIT_MS) ?: error("the stack's glance widget didn't show")
        var box = android.graphics.Rect()
        onLauncher { launcher ->
            val host = widgetHost(launcher.window.decorView, second) ?: error("no host view for the glance widget")
            val stackView = host.parent as View
            val at = IntArray(2)
            stackView.getLocationOnScreen(at)
            box = android.graphics.Rect(at[0], at[1], at[0] + stackView.width, at[1] + stackView.height)
        }
        return second to box
    }

    // Edit mode's widget sheet: "hidden", or its state and how far up it is.
    private fun editSheet(): String {
        var said = "hidden"
        onLauncher { launcher ->
            val sheet = launcher.findViewById<View>(R.id.editWidgetSheet)
            val behavior = com.google.android.material.bottomsheet.BottomSheetBehavior.from(sheet)
            val parentHeight = (sheet.parent as View).height
            val showing = sheet.isShown && sheet.top < parentHeight
            if (showing || behavior.state != com.google.android.material.bottomsheet.BottomSheetBehavior.STATE_HIDDEN) {
                said = "shown (state ${behavior.state}, top ${sheet.top} of $parentHeight)"
            }
        }
        return said
    }

    // Edit mode's widget sheet still drags while edit mode is open, the only
    // time it may now (#10): a long press on empty space opens edit mode
    // with the sheet at its peek, a drag up opens it, a drag down takes it
    // back to its peek, and another puts it away and leaves edit mode.
    private fun editSheetDrags(): String {
        layout(listOf(appItem(app(*SETTINGS), 0, ROW)))
        showHome()
        val x = device.displayWidth / 2f
        val press = SystemClock.uptimeMillis()
        touch(press, press, MotionEvent.ACTION_DOWN, x, device.displayHeight / 4f)
        SystemClock.sleep(HELD_MS)
        touch(press, SystemClock.uptimeMillis(), MotionEvent.ACTION_UP, x, device.displayHeight / 4f)
        SystemClock.sleep(SETTLE_MS)
        var editing = false
        onLauncher { editing = it.editModeOpen }
        check(editing) { "a long press on empty space didn't open edit mode" }
        val peek = editSheet()
        shot("edit-sheet-peek")
        fingerDrag(sheetTop(), android.graphics.Point(x.toInt(), device.displayHeight / TOP_TAP_SHARE), FRAME_MS)
        SystemClock.sleep(SETTLE_MS)
        val opened = editSheet()
        shot("edit-sheet-open")
        fingerDrag(sheetTop(), android.graphics.Point(x.toInt(), device.displayHeight - 1), FRAME_MS)
        SystemClock.sleep(SETTLE_MS)
        val lowered = editSheet()
        fingerDrag(sheetTop(), android.graphics.Point(x.toInt(), device.displayHeight - 1), FRAME_MS)
        SystemClock.sleep(SETTLE_MS)
        onLauncher { editing = it.editModeOpen }
        val closed = editSheet()
        val result = "edit mode's sheet at its peek: $peek; dragged up: $opened; dragged down: $lowered; " +
            "and again: $closed, " + if (editing) "edit mode still open" else "edit mode left"
        val ok = peek.contains("state 4") && opened.contains("state 3") && lowered.contains("state 4")
        check(ok && closed == "hidden" && !editing) { result }
        return result
    }

    // Where a finger takes edit mode's widget sheet by its top edge.
    private fun sheetTop(): android.graphics.Point {
        var top = 0
        onLauncher { launcher ->
            val sheet = launcher.findViewById<View>(R.id.editWidgetSheet)
            val at = IntArray(2)
            sheet.getLocationOnScreen(at)
            top = at[1]
        }
        return android.graphics.Point(device.displayWidth / 2, top + SHEET_GRIP_PX)
    }

    // The sheet put away by hand, so the next swipe starts as the first.
    private fun closeEditSheet() {
        onLauncher { launcher ->
            val sheet = launcher.findViewById<View>(R.id.editWidgetSheet)
            com.google.android.material.bottomsheet.BottomSheetBehavior.from(sheet).state =
                com.google.android.material.bottomsheet.BottomSheetBehavior.STATE_HIDDEN
        }
        SystemClock.sleep(SETTLE_MS)
    }

    // The bound widget's host view in the launcher's views.
    private fun widgetHost(view: View, widgetId: Int): android.appwidget.AppWidgetHostView? {
        if (view is android.appwidget.AppWidgetHostView && view.appWidgetId == widgetId) return view
        if (view !is ViewGroup) return null
        for (i in 0 until view.childCount) widgetHost(view.getChildAt(i), widgetId)?.let { return it }
        return null
    }

    // A long list in the framework's own layouts, which any host can show.
    private fun listViews(): android.widget.RemoteViews {
        val items = android.widget.RemoteViews.RemoteCollectionItems.Builder().setViewTypeCount(1)
        for (row in 1..LIST_ROWS) {
            val view = android.widget.RemoteViews("android", android.R.layout.simple_list_item_1)
            view.setTextViewText(android.R.id.text1, "Row $row")
            items.addItem(row.toLong(), view)
        }
        return android.widget.RemoteViews("android", android.R.layout.list_content).apply {
            setRemoteAdapter(android.R.id.list, items.build())
        }
    }

    // The list's first row on screen (1 at the top), 0 with no list showing.
    private fun firstListRow(widgetId: Int): Int {
        var row = 0
        onLauncher { launcher ->
            val host = widgetHost(launcher.window.decorView, widgetId)
            val list = host?.findViewById<android.widget.ListView>(android.R.id.list)
            if (list != null && list.isShown) row = list.firstVisiblePosition + 1
        }
        return row
    }

    // What a gesture left up over home, if anything.
    private fun overHome(): String {
        var editing = false
        onLauncher { editing = it.editModeOpen }
        return when {
            device.hasObject(By.res(appId, "widgetPickerRecycler")) -> "the widget picker"
            editing -> "edit mode"
            device.hasObject(By.text(context.getString(R.string.stack_add_widget))) -> "the stack's menu"
            device.hasObject(By.res(appId, "drawerSheet")) -> "the drawer"
            else -> ""
        }
    }

    // Backs until nothing is up: how many it took.
    private fun closedBy(): String {
        for (press in 1..MAX_BACKS) {
            device.pressBack()
            SystemClock.sleep(SETTLE_MS)
            if (overHome().isEmpty()) return if (press == 1) "closed by Back" else "closed by $press Backs"
        }
        shot("stack-scroll-stuck")
        return "didn't close after $MAX_BACKS Backs"
    }

    // A finger's drag: down, held `holdMs`, moved to `to` at a finger's pace
    // and lifted there.
    private fun fingerDrag(from: android.graphics.Point, to: android.graphics.Point, holdMs: Long) {
        val down = SystemClock.uptimeMillis()
        touch(down, down, MotionEvent.ACTION_DOWN, from.x.toFloat(), from.y.toFloat())
        SystemClock.sleep(holdMs)
        for (step in 1..FINGER_STEPS) {
            val x = from.x + (to.x - from.x) * step / FINGER_STEPS.toFloat()
            val y = from.y + (to.y - from.y) * step / FINGER_STEPS.toFloat()
            touch(down, SystemClock.uptimeMillis(), MotionEvent.ACTION_MOVE, x, y)
            SystemClock.sleep(FRAME_MS)
        }
        touch(down, SystemClock.uptimeMillis(), MotionEvent.ACTION_UP, to.x.toFloat(), to.y.toFloat())
    }

    // #14: a swipe up on an icon opens a widget in a panel by it.
    private fun widgetPanel(): String {
        allowWidgets()
        val id = bind(glance)
        val app = app(*SETTINGS)
        val swiped = appItem(app, 1, ROW).copy(
            swipeAction = ShutterWidgets.target(id, glance.flattenToString()),
            swipeLabel = context.getString(R.string.swipe_widget_label, "At a glance")
        )
        layout(listOf(swiped))
        showHome()
        val icon = device.wait(Until.findObject(By.desc(app.label)), WAIT_MS)
            ?: error("${app.label} isn't on the home screen")
        val at = icon.visibleCenter
        device.swipe(at.x, at.y, at.x, at.y - device.displayHeight / ICON_SWIPE_SHARE, ICON_SWIPE_STEPS)
        val date = glanceDate()
        check(device.wait(Until.hasObject(By.text(date)), WAIT_MS)) { "a swipe up on ${app.label} opened no widget" }
        shot("widget-panel")
        device.pressBack()
        check(device.wait(Until.gone(By.text(date)), WAIT_MS)) { "Back left the panel open" }
        return "a swipe up on ${app.label} opened the glance widget by it, and Back closed it"
    }

    // #11: the drawer over the blurred wallpaper. The drawer's background is
    // let through a little, as the blur shows only through what isn't solid.
    private fun blur(): String {
        setPrefs {
            it[booleanPreferencesKey(Pref.blurWallpaper.key.name)] = true
            it[intPreferencesKey(Pref.blurStrength.key.name)] = FULL_BLUR
            it[floatPreferencesKey(Pref.drawerBgOpacity.key.name)] = SEE_THROUGH
        }
        val blurs = context.getSystemService(WindowManager::class.java).isCrossWindowBlurEnabled
        showHome()
        check(openDrawer()) { "the drawer didn't open" }
        shot("blur-drawer")
        return if (blurs) {
            "the drawer opened with blur on (see the picture)"
        } else {
            "this emulator turns cross-window blur off, so nothing can blur here"
        }
    }

    // The drawer's row of recent apps pages sideways through older ones (a
    // phone tester found it wouldn't swipe).
    private fun recentsRow(): String {
        val opened = apps.filter { it.packageName != appId }.distinctBy { it.packageName }.take(RECENTS_SEEDED)
        // Oldest first, so the last is the newest.
        runBlocking {
            opened.forEach { app ->
                graph.preferences.recordLaunch("${app.userSerial}/${app.packageName}/${app.className}")
                SystemClock.sleep(TAP_MS)
            }
        }
        showHome()
        check(openDrawer()) { "the drawer didn't open" }
        val row = device.wait(Until.findObject(By.res(appId, "drawerFrequentRow")), WAIT_MS)
            ?: error("the drawer has no row of recent apps")
        val before = cellLabels(row)
        shot("recents-first-page")
        val area = row.visibleBounds
        val edge = area.width() / EDGE_SHARE
        device.swipe(area.right - edge, area.centerY(), area.left + edge, area.centerY(), FLICK_STEPS)
        SystemClock.sleep(SETTLE_MS)
        val after = device.findObject(By.res(appId, "drawerFrequentRow"))?.let(::cellLabels).orEmpty()
        shot("recents-next-page")
        check(after.isNotEmpty() && after.none { it in before }) { "a swipe on the row went from $before to $after" }
        return "the row showed ${before.joinToString()}; a swipe turned it to ${after.joinToString()}"
    }

    // Rotate in place (#20): the phone held on its side, as its sensor would
    // report it, turns the home screen's icons and widget and the drawer's
    // tiles upright where they are; the window stays in portrait.
    private fun rotateInPlace(): String {
        allowWidgets()
        val id = bind(glance)
        setPrefs {
            it[stringPreferencesKey(Pref.homeOrientation.key.name)] = "AUTO_ROTATE"
            it[booleanPreferencesKey(Pref.rotateInPlace.key.name)] = true
        }
        val widget = LauncherItem(
            id = "tour-turned-glance", itemType = ItemType.WIDGET, container = ContainerType.WORKSPACE,
            page = 0, cellX = 0, cellY = 0, spanX = cols, spanY = 2,
            appWidgetId = id, widgetProvider = glance.flattenToString(), label = "At a glance"
        )
        layout(listOf(widget, appItem(app(*SETTINGS), 0, ROW), appItem(app(*CLOCKS, *CONTACTS), 1, ROW)))
        showHome()
        shot("rotate-upright")
        try {
            onLauncher { it.holdTurn(HELD_ON_SIDE) }
            SystemClock.sleep(SETTLE_MS)
            shot("rotate-turned")
            val home = turnedViews()
            check(home.icons > 0 && home.icons == home.turned) { "${home.turned} of ${home.icons} views turned" }
            check(home.widgetTurned) { "the widget didn't turn on its cells" }
            check(openDrawer()) { "the drawer didn't open" }
            SystemClock.sleep(SETTLE_MS)
            shot("rotate-drawer")
            val drawer = turnedViews()
            check(drawer.turned > home.turned) { "the drawer's tiles didn't turn" }
            device.pressBack()
            onLauncher { it.holdTurn(0) }
            SystemClock.sleep(SETTLE_MS)
            val back = turnedViews()
            check(back.turned == 0 && !back.widgetTurned) { "${back.turned} views stayed turned" }
            return "held on its side, ${home.turned} home icons and the widget turned in place, " +
                "then ${drawer.turned - home.turned} drawer tiles; upright again, all turned back"
        } finally {
            onLauncher(required = false) { it.holdTurn(null) }
        }
    }

    private class Turned(val icons: Int, val turned: Int, val widgetTurned: Boolean)

    // The launcher's views that turn in place, and how many are turned.
    private fun turnedViews(): Turned {
        var result = Turned(0, 0, false)
        onLauncher { activity ->
            val marked = mutableListOf<View>()
            var widgetTurned = false
            fun walk(view: View) {
                if (view.getTag(R.id.tag_turns) == true && view !is com.novaredux.launcher.ui.WorkspaceCanvas) {
                    if (view.isShown) marked += view
                } else if (view is android.appwidget.AppWidgetHostView) {
                    widgetTurned = widgetTurned || (view.isShown && view.rotation != 0f && view.width < view.height)
                }
                if (view is ViewGroup) (0 until view.childCount).forEach { walk(view.getChildAt(it)) }
            }
            walk(activity.window.decorView)
            result = Turned(marked.size, marked.count { it.rotation != 0f }, widgetTurned)
        }
        return result
    }

    // On the main thread, with the launcher in front; a throw there would
    // take the app down, so a missing launcher is reported back here.
    private fun onLauncher(required: Boolean = true, action: (LauncherActivity) -> Unit) {
        var found = false
        instrumentation.runOnMainSync {
            val resumed = ActivityLifecycleMonitorRegistry.getInstance().getActivitiesInStage(Stage.RESUMED)
            resumed.filterIsInstance<LauncherActivity>().firstOrNull()?.let { launcher ->
                found = true
                action(launcher)
            }
        }
        check(found || !required) { "the launcher isn't in front" }
    }

    private fun cellLabels(row: UiObject2): List<String> =
        row.findObjects(By.clickable(true)).mapNotNull { it.contentDescription }

    // #5: a double tap bound to the power menu, a screenshot and the torch.
    private fun gestureActions(): String {
        enableAccessibility()
        layout(emptyList())
        bindDoubleTap("POWER_MENU")
        showHome()
        doubleTapMiddle()
        check(device.wait(Until.hasObject(By.text(POWER_MENU)), WAIT_MS)) { "a double tap opened no power menu" }
        shot("power-menu")
        device.pressBack()
        bindDoubleTap("SCREENSHOT")
        showHome()
        val before = screenshotCount()
        doubleTapMiddle()
        val taken = waitFor { screenshotCount() > before }
        shot("screenshot-taken")
        check(taken) { "a double tap took no screenshot" }
        bindDoubleTap("TORCH")
        showHome()
        return "a double tap opened the power menu and took a screenshot; " + torch()
    }

    // The torch, as the camera service reports it: on with a double tap, off
    // with the next.
    private fun torch(): String {
        val watch = TorchWatch(context)
        try {
            if (!watch.hasFlash) {
                doubleTapMiddle()
                shot("torch")
                return "this emulator has no flash, so the torch couldn't be tried"
            }
            doubleTapMiddle()
            check(waitFor { watch.lit }) { "a double tap didn't turn the torch on" }
            shot("torch")
            doubleTapMiddle()
            check(waitFor { !watch.lit }) { "a second double tap didn't turn the torch off" }
            return "the torch went on with a double tap and off with the next"
        } finally {
            watch.close()
        }
    }

    // #12: an app pair's icon opens both apps side by side: from Android 12L
    // with no accessibility service, which this checks by turning it off;
    // below, with the launcher's.
    private fun appPairs(): String {
        val needsService = Build.VERSION.SDK_INT < Build.VERSION_CODES.S_V2
        if (needsService) enableAccessibility() else disableAccessibility()
        // The system's split screen notes, for a report if it doesn't split.
        device.executeShellCommand("dumpsys activity service SystemUIService WMShell protolog enable-text $SPLIT_LOG")
        val first = app(*SETTINGS)
        val second = app(*CLOCKS, *CONTACTS)
        val label = "${first.label} + ${second.label}"
        layout(listOf(appItem(first, 0, ROW)))
        showHome()
        val sheetMs = pairThroughMenu(first, second)
        val icon = device.wait(Until.findObject(By.desc(label)), WAIT_MS)
            ?: error("picking ${second.label} made no pair (did a list of its shortcuts come up?)")
        shot("pair-icon")
        icon.click()
        val both = waitFor(PAIR_WAIT_MS) { setOf(first.packageName, second.packageName).all { it in windowPackages() } }
        shot("pair-opened")
        val seen = windowPackages()
        val tops = windowTops()
        device.pressHome()
        check(both) { "after the tap the screen showed $seen. ${launchNotes()}" }
        check(appId !in seen) { "the pair's own screen stayed up: $seen" }
        check((tops[first.packageName] ?: 0) < (tops[second.packageName] ?: 0)) {
            "${first.label} wasn't in the upper half: $tops"
        }
        return "paired through the icon's menu (the app list was up ${sheetMs} ms after the tap); " +
            "$label opened both apps side by side, ${first.label} in the upper half" +
            if (needsService) "" else ", with accessibility off"
    }

    // As a person pairs: a long press on the icon, Pair with another app,
    // then the app. Returns how long the app list took to come up.
    private fun pairThroughMenu(first: LaunchableApp, second: LaunchableApp): Long {
        val plain = device.wait(Until.findObject(By.desc(first.label)), WAIT_MS)
            ?: error("${first.label} isn't on the home screen")
        plain.longClick()
        val pairWith = context.getString(R.string.pair_with)
        val row = device.wait(Until.findObject(By.text(pairWith)), WAIT_MS) ?: error("the icon's menu has no $pairWith")
        row.click()
        val tapped = SystemClock.uptimeMillis()
        check(waitFor { device.hasObject(By.text(second.label)) }) { "the app list didn't show ${second.label}" }
        val sheetMs = SystemClock.uptimeMillis() - tapped
        shot("pair-picker")
        device.findObject(By.text(second.label)).click()
        return sheetMs
    }

    // #15: a chosen app's label shows its newest notification.
    private fun notificationText(): String {
        allowNotifications()
        val own = ownApp()
        setPrefs {
            it[stringSetPreferencesKey(Pref.notificationTextApps.key.name)] =
                setOf(NotificationLabels.key(own.userSerial, own.packageName, own.className))
        }
        layout(listOf(appItem(own, 0, ROW)))
        showHome()
        post(TEXT_ID, "Anna", "See you at 7")
        val line = "Anna: See you at 7"
        check(device.wait(Until.hasObject(By.text(line)), WAIT_MS)) { "the label didn't change to \"$line\"" }
        shot("notification-text")
        notifications.cancel(TEXT_ID)
        check(device.wait(Until.hasObject(By.text(own.label)), WAIT_MS)) { "the name didn't come back" }
        shot("notification-text-gone")
        return "${own.label}'s label read \"$line\" and went back to its name"
    }

    // #16: a notification from a held app waits for the next delivery hour.
    private fun notificationSummary(): String {
        allowNotifications()
        val own = ownApp()
        val hour = (LocalTime.now().hour + HOURS_AHEAD) % SummaryRules.HOURS_PER_DAY
        setPrefs {
            it[booleanPreferencesKey(Pref.notificationSummary.key.name)] = true
            it[stringSetPreferencesKey(Pref.summaryApps.key.name)] = setOf(SummaryRules.appKey(own.userSerial, appId))
            it[stringPreferencesKey(Pref.summaryHours.key.name)] = hour.toString()
        }
        // The listener reads its rules from the settings as they change.
        SystemClock.sleep(SETTLE_MS)
        showHome()
        // One from an app the summary doesn't hold, the shell, beside it: the
        // shade shows that one and not the held one. (A snoozed notification
        // still counts as active to the app that posted it, so the shade is
        // where to look.)
        device.executeShellCommand("cmd notification post -t $CONTROL_TITLE $CONTROL_TAG $CONTROL_TEXT")
        post(SUMMARY_ID, HELD_TITLE, "Your order shipped")
        SystemClock.sleep(SETTLE_MS)
        device.openNotification()
        val shadeShows = device.wait(Until.hasObject(By.text(CONTROL_TITLE)), WAIT_MS)
        val heldShows = device.hasObject(By.text(HELD_TITLE))
        shot("summary-shade")
        device.pressBack()
        // Cancelled, a snoozed notification doesn't come back at the hour.
        notifications.cancel(SUMMARY_ID)
        check(shadeShows) { "the shade didn't show the shell's notification" }
        check(!heldShows) { "the shade showed ${own.label}'s notification" }
        return "the shade showed the shell's notification but not ${own.label}'s, held for the $hour:00 delivery"
    }

    // #17: the screen time card asks for usage access, then shows the day.
    private fun screenTime(): String {
        // As Settings leaves it with Usage access turned off. (By default it
        // follows the permission, which the test's install grants.)
        device.executeShellCommand("appops set $appId GET_USAGE_STATS ignore")
        setPrefs {
            it[booleanPreferencesKey(Pref.feedEnabled.key.name)] = true
            it[booleanPreferencesKey(Pref.feedShowScreenTime.key.name)] = true
        }
        showHome()
        openFeed()
        val grant = context.getString(R.string.feed_grant_access)
        check(device.wait(Until.hasObject(By.text(grant)), WAIT_MS)) { "the card didn't ask for usage access" }
        shot("screen-time-ask")
        device.executeShellCommand("appops set $appId GET_USAGE_STATS allow")
        val today = context.getString(R.string.feed_screen_time_total, "")
        check(device.wait(Until.hasObject(By.textEndsWith(today)), WAIT_MS)) {
            "the card didn't show the day once usage access was on"
        }
        shot("screen-time")
        return "the card asked for usage access, then showed the day's time as soon as it was on"
    }

    // #4: Hidden apps asks for the phone's lock first.
    private fun hiddenAppsLock(): String {
        device.executeShellCommand("locksettings set-pin $PIN")
        try {
            val hidden = app(*CONTACTS, *CLOCKS)
            setPrefs {
                it[booleanPreferencesKey(Pref.hiddenAppsLock.key.name)] = true
                it[stringSetPreferencesKey(Pref.hiddenApps.key.name)] =
                    setOf("${hidden.userSerial}/${hidden.packageName}/${hidden.className}")
            }
            startSettings(R.string.settings_section_drawer, R.string.hidden_apps)
            val row = device.wait(Until.findObject(By.text(context.getString(R.string.hidden_apps))), WAIT_MS)
                ?: error("no Hidden apps row")
            row.click()
            check(device.wait(Until.hasObject(By.text(context.getString(R.string.hidden_apps_unlock))), WAIT_MS)) {
                "Hidden apps opened without asking for the phone's lock"
            }
            shot("lock-prompt")
            device.executeShellCommand("input text $PIN")
            device.executeShellCommand("input keyevent KEYCODE_ENTER")
            check(device.wait(Until.hasObject(By.text(hidden.label)), WAIT_MS)) {
                "the PIN didn't open the hidden apps list"
            }
            shot("lock-open")
            device.pressBack()
            return "Hidden apps asked for the phone's PIN, and opened once it was entered"
        } finally {
            device.executeShellCommand("locksettings clear --old $PIN")
        }
    }

    // Calm mode (#29, #35) turned on while home is up, as its tile or a schedule
    // would: names only and the grey screen, then the drawer opened, flung
    // (photographed as it runs) and an app dragged out of it by its name. A
    // phone tester saw the screens break up with names only; what the log
    // says goes in the result, and a crash fails it.
    private fun calmMode(): String {
        device.executeShellCommand("logcat -c")
        layout(listOf(appItem(app(*SETTINGS), 0, ROW), appItem(app(*CLOCKS), 1, ROW)))
        showHome()
        check(openDrawer()) { "the drawer didn't open" }
        shot("calm-drawer-before")
        device.pressBack()
        setPrefs {
            it[booleanPreferencesKey(Pref.modeCalm.key.name)] = true
            it[booleanPreferencesKey(Pref.modeCalmNamesOnly.key.name)] = true
            it[booleanPreferencesKey(Pref.modeCalmGrey.key.name)] = true
        }
        shot("calm-home")
        check(openDrawer()) { "the drawer didn't open with Calm mode on" }
        val names = drawerNames()
        check(names.isNotEmpty()) { "the drawer showed no names" }
        val icons = drawerIcons()
        check(icons == 0) { "the drawer showed $icons icons with names only" }
        shot("calm-drawer")
        val list = device.findObject(By.res(appId, "drawerRecycler"))?.visibleBounds ?: error("no drawer list")
        val margin = list.height() / EDGE_SHARE
        device.swipe(list.centerX(), list.bottom - margin, list.centerX(), list.top + margin, FLICK_STEPS)
        snap("calm-drawer-flinging")
        shot("calm-drawer-flung")
        val dragged = dragOutOfDrawer()
        shot("calm-dragged")
        val log = loggedTrouble()
        check(log.none { "FATAL EXCEPTION" in it }) { "it crashed: ${log.joinToString(" | ")}" }
        return "names only: ${names.size} names and no icons; flung, and $dragged dragged out. " +
            if (log.isEmpty()) "The log has no errors." else "The log: ${log.joinToString(" | ")}"
    }

    // Calm mode's list drawer under drawer tabs: room between the tab names
    // and the first row, and names at a list's size, with names alone and
    // beside icons; photographed both ways.
    private fun calmTabs(): String {
        val settings = app(*SETTINGS)
        val clock = app(*CLOCKS)
        fun key(app: LaunchableApp) = "${app.userSerial}/${app.packageName}/${app.className}"
        setPrefs {
            it[stringSetPreferencesKey(Pref.drawerGroups.key.name)] = setOf(
                DrawerGroup("Work", setOf(key(settings)), order = 0).encode(),
                DrawerGroup("Tools", setOf(key(clock)), order = 1).encode()
            )
            it[booleanPreferencesKey(Pref.modeCalm.key.name)] = true
            it[booleanPreferencesKey(Pref.modeCalmNamesOnly.key.name)] = true
        }
        showHome()
        check(openDrawer()) { "the drawer didn't open" }
        val tabs = device.findObject(By.res(appId, "drawerTabs"))?.visibleBounds ?: error("no drawer tabs")
        val row = device.findObject(By.res(appId, "drawerRecycler"))?.findObject(By.res(appId, "appLabel"))
            ?.parent?.visibleBounds ?: error("no row in the drawer list")
        val density = context.resources.displayMetrics.density
        val gap = (row.top - tabs.bottom) / density
        val names = firstNameSp()
        shot("calm-tabs-names")
        check(gap >= TAB_GAP_LEAST_DP) { "the first row starts ${gap}dp under the tabs" }
        check(names >= NAME_LEAST_SP) { "names alone at ${names}sp" }
        device.pressBack()
        setPrefs { it[booleanPreferencesKey(Pref.modeCalmNamesOnly.key.name)] = false }
        check(openDrawer()) { "the drawer didn't open with icons" }
        val withIcons = firstNameSp()
        shot("calm-tabs-icons")
        check(withIcons >= NAME_LEAST_SP) { "names beside icons at ${withIcons}sp" }
        return "the first row ${gap}dp under the tabs; names ${names}sp alone, ${withIcons}sp beside icons"
    }

    // The drawer list's first name's size, in sp.
    private fun firstNameSp(): Float {
        var sp = 0f
        onLauncher { launcher ->
            val list = launcher.findViewById<ViewGroup>(R.id.drawerRecycler)
            val label = (0 until list.childCount).firstNotNullOfOrNull {
                list.getChildAt(it).findViewById<android.widget.TextView>(R.id.appLabel)
            }
            val scale = launcher.resources.displayMetrics.density * launcher.resources.configuration.fontScale
            sp = (label?.textSize ?: 0f) / scale
        }
        return sp
    }

    // Calm mode's chosen apps (#34): the rest leave home and the drawer while
    // the mode is on, and come back once it goes off.
    private fun calmChosenApps(): String {
        val chosen = app(*SETTINGS)
        val other = app(*CLOCKS)
        check(chosen.packageName != other.packageName) { "no second app to leave out" }
        layout(listOf(appItem(chosen, 0, ROW), appItem(other, 1, ROW)))
        setPrefs {
            it[booleanPreferencesKey(Pref.modeCalm.key.name)] = true
            it[booleanPreferencesKey(Pref.modeCalmOnlyChosen.key.name)] = true
            it[stringSetPreferencesKey(Pref.modeCalmChosenApps.key.name)] =
                setOf("${chosen.userSerial}/${chosen.packageName}/${chosen.className}")
        }
        showHome()
        check(device.wait(Until.hasObject(By.desc(chosen.label)), WAIT_MS)) { "${chosen.label} left home" }
        check(!device.hasObject(By.desc(other.label))) { "${other.label}, not chosen, stayed on home" }
        shot("calm-chosen-home")
        check(openDrawer()) { "the drawer didn't open" }
        val listed = drawerNames()
        check(chosen.label in listed) { "${chosen.label} isn't in the drawer: $listed" }
        check(other.label !in listed) { "${other.label}, not chosen, is in the drawer" }
        shot("calm-chosen-drawer")
        device.pressBack()
        setPrefs { it[booleanPreferencesKey(Pref.modeCalm.key.name)] = false }
        check(device.wait(Until.hasObject(By.desc(other.label)), WAIT_MS)) {
            "${other.label} didn't come back once Calm mode went off"
        }
        shot("calm-chosen-off")
        return "with ${chosen.label} chosen, the drawer listed ${listed.joinToString()} and home left out " +
            "${other.label}, back once Calm mode went off"
    }

    // Calm mode's Grey screen with Android's own greyscale (#36): with Do Not
    // Disturb access, given here as a shell can, NovaRedux's mode is on with
    // greyscale and blocks nothing while Grey screen is in effect, off when
    // Calm mode goes off, and gone when Grey screen does.
    private fun calmGreyscale(): String {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.VANILLA_ICE_CREAM) return "skipped before Android 15"
        val manager = context.getSystemService(NotificationManager::class.java)
        device.executeShellCommand("cmd notification allow_dnd $appId")
        try {
            setPrefs {
                it[booleanPreferencesKey(Pref.modeCalm.key.name)] = true
                it[booleanPreferencesKey(Pref.modeCalmGrey.key.name)] = true
            }
            showHome()
            check(waitFor { greyRule(manager)?.let { manager.getAutomaticZenRuleState(it) } == STATE_ON }) {
                "NovaRedux's greyscale mode didn't come on"
            }
            val rule = manager.getAutomaticZenRule(greyRule(manager) ?: error("the greyscale mode went"))
            check(rule.deviceEffects?.shouldDisplayGrayscale() == true) { "the mode doesn't grey the display" }
            val all = NotificationManager.INTERRUPTION_FILTER_ALL
            check(rule.interruptionFilter == all) { "the mode blocks notifications" }
            check(manager.currentInterruptionFilter == all) { "Do Not Disturb came on" }
            Log.i(TAG, "color_display with the mode on:\n" + device.executeShellCommand("dumpsys color_display"))
            shot("calm-greyscale")
            setPrefs { it[booleanPreferencesKey(Pref.modeCalm.key.name)] = false }
            check(waitFor { greyRule(manager)?.let { manager.getAutomaticZenRuleState(it) } == STATE_OFF }) {
                "NovaRedux's greyscale mode stayed on with Calm mode off"
            }
            setPrefs { it[booleanPreferencesKey(Pref.modeCalmGrey.key.name)] = false }
            check(waitFor { greyRule(manager) == null }) { "the mode stayed with Grey screen off" }
            return "with Do Not Disturb access: on with greyscale and no notification blocked, off with Calm mode, " +
                "gone with Grey screen"
        } finally {
            device.executeShellCommand("cmd notification disallow_dnd $appId")
        }
    }

    // Calm mode's Grey screen through color correction (#37): once given
    // WRITE_SECURE_SETTINGS, as the command Settings copies does, color
    // correction is Grayscale while Grey screen is in effect, and as it was
    // (here Deuteranomaly) once Calm mode goes off. A filter picked by hand
    // while grey stays. The Android mode isn't made, access or not.
    private fun calmColorCorrection(): String {
        val before = secure(DALTONIZER_ENABLED) to secure(DALTONIZER)
        device.executeShellCommand("settings put secure $DALTONIZER_ENABLED 1")
        device.executeShellCommand("settings put secure $DALTONIZER $DEUTERANOMALY")
        device.executeShellCommand("pm grant $appId $WRITE_SECURE_SETTINGS")
        device.executeShellCommand("cmd notification allow_dnd $appId")
        try {
            setPrefs {
                it[booleanPreferencesKey(Pref.modeCalm.key.name)] = true
                it[booleanPreferencesKey(Pref.modeCalmGrey.key.name)] = true
            }
            showHome()
            // Without Advanced's switch, the permission alone changes nothing.
            SystemClock.sleep(SETTLE_MS)
            check(secure(DALTONIZER) == DEUTERANOMALY) { "color correction changed with the switch off" }
            setPrefs { it[booleanPreferencesKey(Pref.modeSystemColor.key.name)] = true }
            check(waitFor { secure(DALTONIZER_ENABLED) == "1" && secure(DALTONIZER) == GRAYSCALE_FILTER }) {
                "color correction didn't go to Grayscale: ${secure(DALTONIZER_ENABLED)}/${secure(DALTONIZER)}"
            }
            Log.i(TAG, "color_display with color correction:\n" + device.executeShellCommand("dumpsys color_display"))
            shot("calm-color")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM) {
                val manager = context.getSystemService(NotificationManager::class.java)
                check(greyRule(manager) == null) { "the Android mode was made as well" }
            }
            setPrefs { it[booleanPreferencesKey(Pref.modeCalm.key.name)] = false }
            check(waitFor { secure(DALTONIZER_ENABLED) == "1" && secure(DALTONIZER) == DEUTERANOMALY }) {
                "color correction didn't come back: ${secure(DALTONIZER_ENABLED)}/${secure(DALTONIZER)}"
            }
            setPrefs { it[booleanPreferencesKey(Pref.modeCalm.key.name)] = true }
            check(waitFor { secure(DALTONIZER) == GRAYSCALE_FILTER }) { "Grayscale didn't come on again" }
            device.executeShellCommand("settings put secure $DALTONIZER $PROTANOMALY")
            setPrefs { it[booleanPreferencesKey(Pref.modeCalm.key.name)] = false }
            SystemClock.sleep(SETTLE_MS)
            check(secure(DALTONIZER) == PROTANOMALY) { "the filter picked while grey was undone" }
            return "nothing without Advanced's switch; with it, Grayscale while in effect, Deuteranomaly back " +
                "after, a filter picked meanwhile kept, no Android mode"
        } finally {
            setPrefs { it[booleanPreferencesKey(Pref.modeCalm.key.name)] = false }
            SystemClock.sleep(SETTLE_MS)
            putSecure(DALTONIZER_ENABLED, before.first)
            putSecure(DALTONIZER, before.second)
            device.executeShellCommand("cmd notification disallow_dnd $appId")
            device.executeShellCommand("pm revoke $appId $WRITE_SECURE_SETTINGS")
        }
    }

    // Easy mode (#38): home's icons and labels bigger, on a plain white
    // screen with black labels; the drawer four across. Measured on an icon
    // and its label as the mode goes on, photographed for the rest.
    private fun easy(): String {
        val app = app(*SETTINGS)
        layout(listOf(appItem(app, 0, ROW), appItem(app(*CLOCKS), 1, ROW)))
        showHome()
        val icon = partSize(app.label, "icon")
        val label = partSize(app.label, "label")
        check(icon > 0 && label > 0) { "${app.label} isn't on the home screen" }
        shot("easy-before")
        setPrefs { it[booleanPreferencesKey(Pref.modeEasy.key.name)] = true }
        check(waitFor { partSize(app.label, "icon") >= icon * GROWN }) {
            "${app.label}'s icon didn't grow: $icon px, now ${partSize(app.label, "icon")}"
        }
        var bigger = 0
        var taller = 0
        waitFor {
            bigger = partSize(app.label, "icon")
            taller = partSize(app.label, "label")
            bigger > 0 && taller > 0
        }
        check(taller >= label * GROWN) { "${app.label}'s label didn't grow: $label px tall, now $taller" }
        shot("easy-home")
        check(openDrawer()) { "the drawer didn't open" }
        shot("easy-drawer")
        return "${app.label}'s icon $icon px wide, $bigger with the mode; its label $label px tall, $taller; " +
            "plain screen and drawer photographed"
    }

    // Color blind mode (#39): NovaRedux's windows filtered; with Advanced's
    // switch and the permission, Android's color correction set to the
    // mode's filter too, Grey screen's Grayscale winning while both are on,
    // and color correction back off after.
    private fun colorBlind(): String {
        val before = secure(DALTONIZER_ENABLED) to secure(DALTONIZER)
        device.executeShellCommand("settings put secure $DALTONIZER_ENABLED 0")
        device.executeShellCommand("pm grant $appId $WRITE_SECURE_SETTINGS")
        try {
            setPrefs {
                it[booleanPreferencesKey(Pref.modeColorBlind.key.name)] = true
                it[intPreferencesKey(Pref.modeColorBlindFilter.key.name)] = TRITANOMALY.toInt()
            }
            showHome()
            var filtered = false
            onLauncher { filtered = it.window.decorView.getTag(R.id.tag_mode_filter) == true }
            check(filtered) { "home has no filter" }
            shot("color-blind")
            SystemClock.sleep(SETTLE_MS)
            check(secure(DALTONIZER_ENABLED) == "0") { "color correction changed without Advanced's switch" }
            setPrefs { it[booleanPreferencesKey(Pref.modeSystemColor.key.name)] = true }
            check(waitFor { secure(DALTONIZER_ENABLED) == "1" && secure(DALTONIZER) == TRITANOMALY }) {
                "color correction isn't the mode's filter: ${secure(DALTONIZER_ENABLED)}/${secure(DALTONIZER)}"
            }
            setPrefs {
                it[booleanPreferencesKey(Pref.modeCalm.key.name)] = true
                it[booleanPreferencesKey(Pref.modeCalmGrey.key.name)] = true
            }
            check(waitFor { secure(DALTONIZER) == GRAYSCALE_FILTER }) { "Grey screen didn't win" }
            setPrefs {
                it[booleanPreferencesKey(Pref.modeCalm.key.name)] = false
                it[booleanPreferencesKey(Pref.modeColorBlind.key.name)] = false
            }
            check(waitFor { secure(DALTONIZER_ENABLED) == "0" }) { "color correction didn't go back off" }
            return "home filtered; with Advanced's switch, color correction Blue-yellow, Grayscale with Grey " +
                "screen on as well, off again after"
        } finally {
            setPrefs {
                it[booleanPreferencesKey(Pref.modeColorBlind.key.name)] = false
                it[booleanPreferencesKey(Pref.modeSystemColor.key.name)] = false
                it[booleanPreferencesKey(Pref.modeCalm.key.name)] = false
            }
            SystemClock.sleep(SETTLE_MS)
            putSecure(DALTONIZER_ENABLED, before.first)
            putSecure(DALTONIZER, before.second)
            device.executeShellCommand("pm revoke $appId $WRITE_SECURE_SETTINGS")
        }
    }

    // Minimal mode (#40): every app A-Z by name over the home pages, which
    // it hides; a hold on a name opens the app's menu; the list scrolls.
    private fun minimal(): String {
        setPrefs { it[booleanPreferencesKey(Pref.modeMinimal.key.name)] = true }
        showHome()
        val list = device.wait(Until.findObject(By.res(appId, "minimalList")), WAIT_MS) ?: error("no list on home")
        var pagesHidden = false
        onLauncher { pagesHidden = it.findViewById<View>(R.id.workspacePager).visibility != View.VISIBLE }
        check(pagesHidden) { "the home pages still show" }
        val names = minimalNames()
        val sorted = names.sortedWith(String.CASE_INSENSITIVE_ORDER)
        check(names.size > MIN_NAMES && names == sorted) { "the list isn't every app A-Z: $names" }
        shot("minimal")
        val first = device.findObject(By.res(appId, "minimalAppName")) ?: error("no name in the list")
        val held = first.text
        first.longClick()
        val info = context.getString(R.string.app_info)
        check(device.wait(Until.hasObject(By.text(info)), WAIT_MS)) { "a hold on $held opened no menu" }
        shot("minimal-menu")
        device.pressBack()
        settle()
        list.scroll(androidx.test.uiautomator.Direction.DOWN, 1f)
        settle()
        val later = minimalNames()
        shot("minimal-scrolled")
        check(later.isNotEmpty() && later.first() != names.first()) { "the list didn't scroll" }
        return "${names.size} names on screen from ${names.first()}, A-Z; $info on a hold of $held; " +
            "scrolled to ${later.first()}"
    }

    // Tile mode (#41): Start over the home pages, a tile per home item, one
    // made wide from its menu, and every app a swipe left.
    private fun tiles(): String {
        val app = app(*SETTINGS)
        layout(listOf(appItem(app, 0, ROW), appItem(app(*CLOCKS), 1, ROW)))
        setPrefs { it[booleanPreferencesKey(Pref.modeTile.key.name)] = true }
        showHome()
        val tile = device.wait(Until.findObject(By.desc(app.label)), WAIT_MS) ?: error("no tile for ${app.label}")
        val medium = tile.visibleBounds.width()
        shot("tile-start")
        tile.longClick()
        val wide = device.wait(Until.findObject(By.text(context.getString(R.string.tile_wide))), WAIT_MS)
            ?: error("a hold on the tile offered no sizes")
        wide.click()
        check(waitFor { (device.findObject(By.desc(app.label))?.visibleBounds?.width() ?: 0) > medium * WIDENED }) {
            "the tile didn't widen from $medium px"
        }
        val widened = device.findObject(By.desc(app.label)).visibleBounds.width()
        shot("tile-wide")
        // A swipe at a finger's pace. A quick one reaches the slow emulator
        // as one batch that the pager takes only at the lift, so it settles
        // back (traced on 4 Dec: dragging, then settling on Start).
        val width = device.displayWidth
        val height = device.displayHeight
        device.swipe(width * 4 / 5, height / 2, width / 5, height / 2, SLOW_STEPS)
        check(device.wait(Until.hasObject(By.res(appId, "tileAppsList")), WAIT_MS)) { "a swipe left showed no app list" }
        settle()
        val names = minimalNames()
        shot("tile-apps")
        check(names.size > MIN_NAMES) { "the app list shows ${names.size} names" }
        device.pressBack()
        check(waitFor { tilePage() == 0 }) { "Back left the app list up" }
        device.findObject(By.res(appId, "tileAllApps"))?.click() ?: error("no All apps link under the tiles")
        check(waitFor { tilePage() == 1 }) { "All apps didn't turn to the list" }
        return "a tile per home item; ${app.label} $medium px wide, $widened once Wide; " +
            "${names.size} apps a swipe left, from ${names.first()}; Back to Start; All apps to the list again"
    }

    private fun tilePage(): Int {
        var page = -1
        onLauncher { page = it.findViewById<androidx.viewpager2.widget.ViewPager2>(R.id.tilePager).currentItem }
        return page
    }

    // Minimal mode after Niagara (#40): the clock it starts with, and the
    // wave a finger raises on the letters, with the list at the letter
    // under it: the first, one mid-strip, then down to the last (a short
    // list stops at its end, so the last letters may share a place).
    private fun minimalWave(): String {
        setPrefs { it[booleanPreferencesKey(Pref.modeMinimal.key.name)] = true }
        showHome()
        val time = device.wait(Until.findObject(By.res(appId, "minimalTime")), WAIT_MS) ?: error("no clock on home")
        val clock = time.text.orEmpty()
        check(Regex("\\d{1,2}:\\d{2}").matches(clock)) { "the clock shows '$clock'" }
        val date = device.findObject(By.res(appId, "minimalDate"))?.text.orEmpty()
        check(date.isNotBlank()) { "no date under the clock" }
        check(!device.hasObject(By.res(appId, "minimalAddWidget"))) { "the Add widget link shows under the clock" }
        shot("minimal-clock")
        val strip = device.findObject(By.res(appId, "minimalAlphabet"))?.visibleBounds ?: error("no letters")
        val density = context.resources.displayMetrics.density
        val x = strip.right - STRIP_MIDDLE_DP * density
        // Under the search button, above the first letter.
        val head = strip.top + SEARCH_CLEAR_DP * density
        val middle = strip.exactCenterY()
        val foot = strip.bottom - 1f
        val down = SystemClock.uptimeMillis()
        touch(down, down, MotionEvent.ACTION_DOWN, x, head)
        SystemClock.sleep(WAVE_MS)
        val atHead = minimalNames()
        var atTop = false
        onLauncher { atTop = it.findViewById<View>(R.id.minimalHeader).visibility != View.VISIBLE }
        slide(down, x, head, middle)
        val atMiddle = minimalNames()
        val brightMiddle = brightLetters()
        snap("minimal-wave")
        slide(down, x, middle, foot)
        val atFoot = minimalNames()
        val brightFoot = brightLetters()
        snap("minimal-wave-foot")
        touch(down, SystemClock.uptimeMillis(), MotionEvent.ACTION_UP, x, foot)
        val first = atHead.firstOrNull() ?: error("no names under the first letter")
        check(atTop) { "the first letter left the clock up, with the list at $first" }
        check(atMiddle.isNotEmpty() && atMiddle.first() != first) {
            "a finger mid-strip didn't move the list: $first still first"
        }
        check(atFoot.isNotEmpty() && String.CASE_INSENSITIVE_ORDER.compare(atFoot.first(), atMiddle.first()) >= 0) {
            "the list went back up: ${atMiddle.first()} then ${atFoot.firstOrNull()}"
        }
        check(brightMiddle.size == 1 && brightFoot.size == 1 && brightMiddle != brightFoot) {
            "the apps standing out were of $brightMiddle mid-strip and $brightFoot at the foot, not one letter's"
        }
        check(waitFor { brightLetters().size > 2 }) { "the rest stayed faint once let go: only ${brightLetters()}" }
        shot("minimal-wave-settled")
        return "clock $clock, $date; under a finger the list was at $first on the first letter, " +
            "${atMiddle.first()} mid-strip and ${atFoot.first()} at its foot; the apps of $brightMiddle, " +
            "then $brightFoot, stood out"
    }

    // The first letters of the names on screen that aren't faint.
    private fun brightLetters(): Set<String> {
        val bright = mutableSetOf<String>()
        onLauncher { launcher ->
            val list = launcher.findViewById<android.view.ViewGroup>(R.id.minimalList)
            for (i in 0 until list.childCount) {
                val row = list.getChildAt(i)
                val name = row.findViewById<android.widget.TextView>(R.id.minimalAppName)?.text?.toString().orEmpty()
                if (row.alpha > 0.9f && name.isNotEmpty()) bright += name.take(1).toString().uppercase()
            }
        }
        return bright
    }

    // A held finger moved from `from` to `to` at a finger's pace, then left
    // there long enough for the wave and the list to catch up.
    private fun slide(down: Long, x: Float, from: Float, to: Float) {
        for (step in 1..SLOW_STEPS) {
            val y = from + (to - from) * step / SLOW_STEPS
            touch(down, SystemClock.uptimeMillis(), MotionEvent.ACTION_MOVE, x, y)
            SystemClock.sleep(TAP_MS)
        }
        SystemClock.sleep(WAVE_MS)
    }

    // Minimal mode's search button over the letters (#40) opens the search,
    // and the clock's menu hides it, leaving the Add widget link.
    private fun minimalSearch(): String {
        setPrefs { it[booleanPreferencesKey(Pref.modeMinimal.key.name)] = true }
        showHome()
        val button = device.wait(Until.findObject(By.desc(context.getString(R.string.minimal_search))), WAIT_MS)
            ?: error("no search button")
        button.click()
        check(device.wait(Until.hasObject(By.res(appId, "searchInput").focused(true)), WAIT_MS)) {
            "the search button opened no search"
        }
        settle()
        // Just the bar: no apps, folders or shortcuts under it.
        val calendar = app(*CALENDARS).label
        check(!device.hasObject(By.res(appId, "searchResults").hasDescendant(By.text(calendar)))) {
            "the empty search lists the apps"
        }
        shot("minimal-search-empty")
        retype("cal")
        SystemClock.sleep(QUERY_MS)
        shot("minimal-search")
        device.pressBack()
        if (device.hasObject(By.res(appId, "searchInput"))) device.pressBack()
        check(device.wait(Until.gone(By.res(appId, "searchInput")), WAIT_MS)) { "the search didn't close" }
        val time = device.wait(Until.findObject(By.res(appId, "minimalTime")), WAIT_MS) ?: error("no clock")
        time.longClick()
        val hide = device.wait(Until.findObject(By.text(context.getString(R.string.minimal_hide_clock))), WAIT_MS)
            ?: error("a hold on the clock offered no Hide clock")
        shot("minimal-clock-menu")
        hide.click()
        check(device.wait(Until.gone(By.res(appId, "minimalTime")), WAIT_MS)) { "the clock stayed" }
        check(device.wait(Until.hasObject(By.res(appId, "minimalAddWidget")), WAIT_MS)) {
            "no Add widget link once the clock went"
        }
        shot("minimal-no-clock")
        return "search opened from the button and took a query; the clock hid from its menu, " +
            "and the Add widget link came"
    }

    // Minimal mode's look (#40): a light background of its own takes dark
    // text, a dark gradient white; the Customize page opens from the clock.
    private fun minimalLook(): String {
        setPrefs {
            it[booleanPreferencesKey(Pref.modeMinimal.key.name)] = true
            it[stringPreferencesKey(Pref.modeMinimalBackground.key.name)] = "COLOR"
            it[stringPreferencesKey(Pref.modeMinimalColor.key.name)] = "#FFF5F0E6"
            it[stringPreferencesKey(Pref.modeMinimalClockStyle.key.name)] = "STACKED"
            it[stringPreferencesKey(Pref.modeMinimalFont.key.name)] = "SERIF"
        }
        showHome()
        check(device.wait(Until.hasObject(By.res(appId, "minimalAppName")), WAIT_MS)) { "no list on home" }
        val onLight = minimalNameColor()
        shot("minimal-look-light")
        setPrefs {
            it[stringPreferencesKey(Pref.modeMinimalBackground.key.name)] = "GRADIENT"
            it[stringPreferencesKey(Pref.modeMinimalColor.key.name)] = "#FF0B1026"
            it[stringPreferencesKey(Pref.modeMinimalColorEnd.key.name)] = "#FF5B2A6E"
            it[stringPreferencesKey(Pref.modeMinimalLetterColor.key.name)] = "#FFFDD835"
            it[stringPreferencesKey(Pref.modeMinimalClockStyle.key.name)] = "BOLD"
            it[intPreferencesKey(Pref.modeMinimalTextSize.key.name)] = 28
            it[intPreferencesKey(Pref.modeMinimalIconSize.key.name)] = 44
        }
        showHome()
        check(waitFor { minimalNameColor() != onLight }) { "the names kept their colour on a dark gradient" }
        val onDark = minimalNameColor()
        shot("minimal-look-gradient")
        check(onLight == MinimalLook.DARK_TEXT && onDark == MinimalLook.LIGHT_TEXT) {
            "names ${Integer.toHexString(onLight)} on light, ${Integer.toHexString(onDark)} on dark"
        }
        val time = device.wait(Until.findObject(By.res(appId, "minimalTime")), WAIT_MS) ?: error("no clock")
        time.longClick()
        val title = context.getString(R.string.mode_minimal_customize)
        val row = device.wait(Until.findObject(By.text(title)), WAIT_MS) ?: error("the clock's menu has no $title")
        row.click()
        check(device.wait(Until.hasObject(By.text(context.getString(R.string.minimal_background))), WAIT_MS)) {
            "$title opened no page"
        }
        settle()
        shot("minimal-customize")
        device.pressBack()
        return "dark names on a light colour, white on a dark gradient; $title opened from the clock"
    }

    // Minimal mode's own photo (#40): taken in as a picked one is, it fills
    // the screen under the list, takes dark names, and white once dimmed.
    private fun minimalPhoto(): String {
        val picture = android.graphics.Bitmap.createBitmap(1200, 900, android.graphics.Bitmap.Config.ARGB_8888)
        picture.eraseColor(PHOTO_COLOR)
        val file = File(context.cacheDir, "tour-photo.png")
        file.outputStream().use { picture.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) }
        val stamp = MinimalPhoto.import(context, Uri.fromFile(file)) ?: error("the photo wasn't taken in")
        setPrefs {
            it[booleanPreferencesKey(Pref.modeMinimal.key.name)] = true
            it[stringPreferencesKey(Pref.modeMinimalPhoto.key.name)] = stamp
            it[stringPreferencesKey(Pref.modeMinimalBackground.key.name)] = "PHOTO"
        }
        showHome()
        check(waitFor { minimalNameColor() == MinimalLook.DARK_TEXT }) { "names aren't dark on a light photo ($stamp)" }
        settle()
        shot("minimal-photo")
        val seen = automation.takeScreenshot().getPixel(device.displayWidth / 2, PHOTO_AT_Y)
        val off = maxOf(
            Math.abs(Color.red(seen) - Color.red(PHOTO_COLOR)),
            Math.abs(Color.blue(seen) - Color.blue(PHOTO_COLOR))
        )
        check(off < PIXEL_TOLERANCE) { "the photo doesn't show: ${Integer.toHexString(seen)}" }
        setPrefs { it[intPreferencesKey(Pref.modeMinimalDim.key.name)] = 70 }
        check(waitFor { minimalNameColor() == MinimalLook.LIGHT_TEXT }) { "names stayed dark on a dimmed photo" }
        settle()
        shot("minimal-photo-dimmed")
        return "a photo ($stamp) behind the list, names dark on it and white once dimmed by 70%"
    }

    // Minimal mode's stack (#40): two widgets in one spot, turned by a
    // sideways swipe, with a hold's menu for the one showing, which moves it.
    private fun minimalWidgets(): String {
        allowWidgets()
        val other = otherWidget() ?: error("no widget but NovaRedux's own to stack")
        val first = bind(glance)
        val second = bind(other.provider)
        val key = stringPreferencesKey(Pref.modeMinimalWidgets.key.name)
        setPrefs {
            it[booleanPreferencesKey(Pref.modeMinimal.key.name)] = true
            it[key] = "$first:${glance.flattenToString()},$second:${other.provider.flattenToString()}"
        }
        showHome()
        val date = glanceDate()
        val area = device.wait(Until.findObject(By.res(appId, "minimalWidgets")), WAIT_MS)?.visibleBounds
            ?: error("no widgets at the top")
        check(waitFor { glanceShown(first) }) { "the glance widget isn't the one in view" }
        shot("minimal-stack")
        val y = area.centerY()
        device.swipe(area.left + area.width() * 4 / 5, y, area.left + area.width() / 5, y, FLICK_STEPS)
        check(waitFor { !glanceShown(first) }) { "a sideways swipe didn't turn the stack" }
        settle()
        check(!device.hasObject(By.text(context.getString(R.string.minimal_remove_widget)))) { "the swipe opened the menu" }
        shot("minimal-stack-turned")
        device.swipe(area.centerX(), y, area.centerX(), y, HOLD_STEPS)
        val earlier = device.wait(Until.findObject(By.text(context.getString(R.string.minimal_widget_earlier))), WAIT_MS)
            ?: error("a hold on the second widget offered no Move earlier")
        shot("minimal-stack-menu")
        earlier.click()
        check(waitFor { storedPref(key)?.startsWith("$second:") == true }) { "it didn't move: ${storedPref(key)}" }
        setPrefs { it[intPreferencesKey(Pref.modeMinimalWidgetHeight.key.name)] = 240 }
        val tall = 240 * context.resources.displayMetrics.density
        check(waitFor { minimalWidgetHeight() >= tall - 1 }) { "at 240 dp it is ${minimalWidgetHeight()} px tall" }
        shot("minimal-stack-tall")
        return "$date and ${other.loadLabel(context.packageManager)} in one spot, turned by a swipe; " +
            "a hold moved one earlier; ${minimalWidgetHeight()} px tall at 240 dp"
    }

    // Minimal mode's widgets (#40) stay when home is made again, which used to
    // sweep their ids away; one whose id is gone is bound anew in its place.
    private fun minimalWidgetsKept(): String {
        allowWidgets()
        val other = otherWidget() ?: error("no widget but NovaRedux's own")
        val first = bind(glance)
        val second = bind(other.provider)
        val key = stringPreferencesKey(Pref.modeMinimalWidgets.key.name)
        val stored = "$first:${glance.flattenToString()},$second:${other.provider.flattenToString()}"
        setPrefs {
            it[booleanPreferencesKey(Pref.modeMinimal.key.name)] = true
            it[key] = stored
        }
        showHome()
        check(waitFor { minimalWidgetHeight() > 0 }) { "no widgets at the top" }
        val manager = AppWidgetManager.getInstance(context)
        // Nothing saved under a widget's id, which another view may share.
        val saved = android.util.SparseArray<android.os.Parcelable>()
        onLauncher { it.findViewById<View>(R.id.minimalWidgets).saveHierarchyState(saved) }
        check(saved.indexOfKey(first) < 0 && saved.indexOfKey(second) < 0) { "a widget's state is saved under its id" }
        repeat(2) { remakeHome() }
        check(manager.getAppWidgetInfo(first) != null && manager.getAppWidgetInfo(second) != null) {
            "home made again deleted them"
        }
        check(storedPref(key) == stored && minimalWidgetHeight() > 0) { "they left the home screen: ${storedPref(key)}" }
        shot("minimal-widgets-kept")
        NovaReduxWidgetHost(context.applicationContext, NovaReduxWidgetHost.HOST_ID).deleteAppWidgetId(second)
        remakeHome()
        val name = other.provider.flattenToString()
        check(waitFor { storedPref(key)?.endsWith(":$name") == true && storedPref(key) != stored }) {
            "the lost one wasn't bound anew: ${storedPref(key)}"
        }
        val anew = storedPref(key).orEmpty().substringAfter(',').substringBefore(':').toInt()
        check(manager.getAppWidgetInfo(anew) != null) { "its new id $anew is bound to nothing" }
        shot("minimal-widgets-rebound")
        return "both kept over two remakes of home; one whose id was gone came back in its place ($second, now $anew)"
    }

    // Minimal mode's widgets (#40) get the height they are made for, clear of
    // the stack's dots, and are told the size they really have.
    private fun minimalWidgetsSize(): String {
        allowWidgets()
        val tallest = widgetWithRows(2) ?: error("no installed widget is made for two rows")
        val first = bind(tallest.provider)
        val second = bind(glance)
        setPrefs {
            it[booleanPreferencesKey(Pref.modeMinimal.key.name)] = true
            it[stringPreferencesKey(Pref.modeMinimalWidgets.key.name)] =
                "$first:${tallest.provider.flattenToString()},$second:${glance.flattenToString()}"
        }
        showHome()
        check(waitFor { minimalWidgetHeight() > 0 }) { "no widgets at the top" }
        settle()
        shot("minimal-widgets-size")
        val density = context.resources.displayMetrics.density
        var width = 0f
        var height = 0f
        var room = 0f
        onLauncher {
            val view = widgetHost(it.window.decorView, first) ?: return@onLauncher
            width = view.width / density
            height = view.height / density
            room = it.findViewById<View>(R.id.minimalWidgets).height / density
        }
        check(height >= 200f) { "a widget made for two rows has ${height}dp" }
        check(room - height >= 13f) { "the dots have ${room - height}dp under it" }
        val told = AppWidgetManager.getInstance(context).getAppWidgetOptions(first)
        val toldWidth = told.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH)
        val toldHeight = told.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT)
        check(Math.abs(toldWidth - width) <= 2 && Math.abs(toldHeight - height) <= 2) {
            "it is $width x $height dp, and was told $toldWidth x $toldHeight"
        }
        return "${tallest.loadLabel(context.packageManager)}, made for two rows, is $width x $height dp, " +
            "was told $toldWidth x $toldHeight, and the dots are under it"
    }

    // The clock and widgets (#40) go up and away with the names, from a drag
    // on a widget too, and come back; the letters have the whole edge.
    private fun minimalScroll(): String {
        allowWidgets()
        val tall = widgetWithRows(2) ?: error("no installed widget is made for two rows")
        val id = bind(tall.provider)
        val favorites = stringPreferencesKey(Pref.modeMinimalFavorites.key.name)
        setPrefs {
            it[booleanPreferencesKey(Pref.modeMinimal.key.name)] = true
            it[stringPreferencesKey(Pref.modeMinimalWidgets.key.name)] = "$id:${tall.provider.flattenToString()}"
        }
        showHome()
        check(waitFor { minimalWidgetHeight() > 0 }) { "no widget at the top" }
        settle()
        val strip = device.findObject(By.res(appId, "minimalAlphabet"))?.visibleBounds ?: error("no letters")
        val widget = device.findObject(By.res(appId, "minimalWidgets")).visibleBounds
        // The search button and the letters start under the widget.
        val under = lettersStart()
        val button = device.findObject(By.res(appId, "minimalSearch")).visibleBounds
        check(strip.top + under >= widget.bottom && button.top >= widget.bottom) {
            "the letters start at ${strip.top + under} and the search button at ${button.top}, the widget ends at " +
                "${widget.bottom}"
        }
        val x = widget.centerX()
        val first = minimalNames().first()
        shot("minimal-scroll-top")
        device.swipe(x, widget.centerY(), x, widget.centerY() - widget.height() / 2, SLOW_STEPS)
        SystemClock.sleep(WAVE_MS)
        shot("minimal-scroll-part")
        val part = headerShift()
        check(part < 0f) { "a drag up on the widget left it where it was" }
        check(lettersStart() == under + part.toInt()) { "the letters didn't go up with the widget: ${lettersStart()}" }
        device.swipe(x, device.displayHeight * 3 / 4, x, device.displayHeight / 4, SLOW_STEPS)
        check(waitFor { !device.hasObject(By.res(appId, "minimalTime")) }) { "the clock stayed up" }
        check(waitFor { lettersStart() == 0 }) { "the letters didn't take the whole edge: ${lettersStart()}" }
        shot("minimal-scroll-away")
        showHome()
        check(waitFor { headerShift() == 0f && lettersStart() == under }) {
            "the home button didn't bring the top back, or the letters under it: ${lettersStart()}"
        }
        // With favorites, the whole list comes in without the clock.
        setPrefs { it[favorites] = MinimalFavorites.key(app(*SETTINGS)) }
        showHome()
        showHome()
        check(waitFor { minimalNames().size == 1 && headerShift() == 0f }) { "home isn't on the favorite" }
        device.swipe(x, device.displayHeight * 9 / 10, x, device.displayHeight / 10, SLOW_STEPS)
        check(waitFor { minimalNames().contains(first) && !device.hasObject(By.res(appId, "minimalTime")) }) {
            "a swipe up showed ${minimalNames()}"
        }
        settle()
        shot("minimal-scroll-all")
        device.pressBack()
        check(waitFor { device.hasObject(By.res(appId, "minimalTime")) && headerShift() == 0f }) { "Back left the top away" }
        settle()
        shot("minimal-scroll-back")
        return "letters from $under px down, under the widget; a drag on the widget moved the top and them " +
            "${part.toInt()} px, a swipe took it away and gave them the edge, home brought it back; every app came " +
            "in without it, and Back returned"
    }

    // How far down the edge Minimal mode's letters start.
    private fun lettersStart(): Int {
        var start = -1
        onLauncher { start = it.findViewById<WaveAlphabetView>(R.id.minimalAlphabet).startAt }
        return start
    }

    // Minimal mode's widgets (#40) from a backup loaded where none of its
    // widget ids means anything, as after an uninstall and install. Where
    // Android binds unasked each comes back in its place by itself; where it
    // doesn't, each waits there as a line to tap, and the first one allowed
    // brings the others back with it.
    private fun minimalWidgetsRestore(): String {
        allowWidgets()
        val other = otherWidget() ?: error("no widget but NovaRedux's own")
        val key = stringPreferencesKey(Pref.modeMinimalWidgets.key.name)
        val stored = "${bind(glance)}:${glance.flattenToString()}," +
            "${bind(other.provider)}:${other.provider.flattenToString()}"
        setPrefs {
            it[booleanPreferencesKey(Pref.modeMinimal.key.name)] = true
            it[key] = stored
        }
        showHome()
        check(waitFor { minimalWidgetHeight() > 0 }) { "no widgets at the top" }
        val backup = runBlocking { graph.repository.exportBackup(graph.preferences.stored()) }
        val manager = AppWidgetManager.getInstance(context)
        fun ids() = MinimalWidgets.parse(storedPref(key).orEmpty()).map { it.id }
        fun live() = ids().size == 2 && ids().all { it > 0 && manager.getAppWidgetInfo(it) != null }
        fun load() = runBlocking {
            val mine = graph.preferences.stored()
            graph.repository.importBackup(backup, mine, { _, _ -> true }, { _, _ -> false }, snapshotFirst = false)
        }
        val told = load().widgetsNeedingRebind
        check(waitFor { live() && storedPref(key) != stored }) { "they weren't bound anew: ${storedPref(key)}" }
        check(waitFor { minimalWidgetHeight() > 0 }) { "bound anew, they don't show" }
        shot("minimal-widgets-restored")
        device.executeShellCommand("appwidget revokebind --package $appId --user 0")
        load()
        val line = context.getString(R.string.widget_finish_setup, "").trim()
        val tap = device.wait(Until.findObject(By.textContains(line)), WAIT_MS)
            ?: error("no line to tap for a widget Android wouldn't bind: ${storedPref(key)}")
        check(ids().size == 2 && ids().all { it < 0 }) { "they aren't waiting in their places: ${storedPref(key)}" }
        shot("minimal-widgets-waiting")
        allowWidgets()
        tap.click()
        check(waitFor { live() }) { "a tap on the first didn't bring both back: ${storedPref(key)}" }
        check(waitFor { !device.hasObject(By.textContains(line)) }) { "the line to tap stayed up" }
        shot("minimal-widgets-allowed")
        return "the import said $told widgets wait; allowed, both came back by themselves; not allowed, both waited " +
            "as a line to tap, and a tap on the first brought both back"
    }

    private fun headerShift(): Float {
        var shift = 0f
        onLauncher { shift = it.findViewById<View>(R.id.minimalHeader).translationY }
        return shift
    }

    // An installed widget made for that many rows that needs no setup.
    private fun widgetWithRows(rows: Int): AppWidgetProviderInfo? =
        AppWidgetManager.getInstance(context).installedProviders.firstOrNull {
            it.targetCellHeight == rows && it.configure == null
        }

    private fun remakeHome() {
        onLauncher { it.recreate() }
        SystemClock.sleep(SETTLE_MS * 2)
        showHome()
        settle()
    }

    // Minimal mode's favorites (#40): added from an app's menu, home opens on
    // them in their order; a swipe up and the letters bring every app, Back
    // and a home press the favorites.
    private fun minimalFavorites(): String {
        val key = stringPreferencesKey(Pref.modeMinimalFavorites.key.name)
        val first = app(*SETTINGS)
        val second = app(*CLOCKS)
        setPrefs {
            it[booleanPreferencesKey(Pref.modeMinimal.key.name)] = true
            it[key] = "${MinimalFavorites.key(first)}\n${MinimalFavorites.key(second)}"
        }
        showHome()
        val wanted = listOf(first.label, second.label)
        check(waitFor { minimalNames() == wanted || pressHomeAnd { minimalNames() == wanted } }) {
            "home shows ${minimalNames()}, not $wanted"
        }
        shot("minimal-favorites")
        val x = device.displayWidth / 3
        val height = device.displayHeight
        device.swipe(x, height * 4 / 5, x, height * 2 / 5, SLOW_STEPS)
        check(waitFor { minimalNames().size > wanted.size }) { "a swipe up left ${minimalNames()}" }
        shot("minimal-favorites-all")
        device.pressBack()
        check(waitFor { minimalNames() == wanted }) { "Back left ${minimalNames()}" }
        val strip = device.findObject(By.res(appId, "minimalAlphabet"))?.visibleBounds ?: error("no letters")
        val at = strip.right - STRIP_MIDDLE_DP * context.resources.displayMetrics.density
        val down = SystemClock.uptimeMillis()
        touch(down, down, MotionEvent.ACTION_DOWN, at, strip.exactCenterY())
        SystemClock.sleep(WAVE_MS)
        val underFinger = minimalNames()
        touch(down, SystemClock.uptimeMillis(), MotionEvent.ACTION_UP, at, strip.exactCenterY())
        check(underFinger.size > wanted.size) { "the letters left the favorites up: $underFinger" }
        showHome()
        check(waitFor { minimalNames() == wanted }) { "the home button left ${minimalNames()}" }
        settle()
        device.findObject(By.text(second.label)).longClick()
        val up = device.wait(Until.findObject(By.text(context.getString(R.string.move_up))), WAIT_MS)
            ?: error("${second.label}'s menu has no Move up")
        shot("minimal-favorites-menu")
        up.click()
        check(waitFor { minimalNames() == wanted.reversed() }) { "Move up left ${minimalNames()}" }
        device.findObject(By.text(first.label)).longClick()
        device.wait(Until.findObject(By.text(context.getString(R.string.minimal_favorite_remove))), WAIT_MS)?.click()
            ?: error("${first.label}'s menu has no way out of the favorites")
        check(waitFor { minimalNames() == listOf(second.label) }) { "it stayed: ${minimalNames()}" }
        return "home opened on $wanted; a swipe up and the letters brought every app; Back and home " +
            "the favorites; Move up and removal from the menu"
    }

    // Minimal mode's recent apps (#40): under the favorites, newest first,
    // none that is a favorite, and following each launch; with no favorites
    // home opens on them alone.
    private fun minimalRecents(): String {
        val favorite = app(*SETTINGS)
        val opened = apps.filter { it.packageName != appId && it.packageName != favorite.packageName }
            .distinctBy { it.packageName }.distinctBy { it.label }.take(4)
        fun open(app: LaunchableApp) = runBlocking {
            graph.preferences.recordLaunch(MinimalFavorites.key(app))
            SystemClock.sleep(TAP_MS)
        }
        // Oldest first; the favorite is opened too, and not repeated.
        (opened.take(3) + favorite).forEach(::open)
        val favorites = stringPreferencesKey(Pref.modeMinimalFavorites.key.name)
        setPrefs {
            it[booleanPreferencesKey(Pref.modeMinimal.key.name)] = true
            it[favorites] = MinimalFavorites.key(favorite)
            it[intPreferencesKey(Pref.modeMinimalRecents.key.name)] = 3
        }
        val names = opened.map { it.label }
        val first = listOf(favorite.label, names[2], names[1], names[0])
        showHome()
        check(waitFor { minimalNames() == first || pressHomeAnd { minimalNames() == first } }) {
            "home shows ${minimalNames()}, not $first"
        }
        check(device.hasObject(By.text(context.getString(R.string.search_apps_recent)))) { "no title over them" }
        shot("minimal-recents")
        open(opened[3])
        val next = listOf(favorite.label, names[3], names[2], names[1])
        check(waitFor { minimalNames() == next }) { "after opening ${names[3]}: ${minimalNames()}, not $next" }
        setPrefs { it[favorites] = "" }
        showHome()
        check(waitFor { minimalNames().size == 3 }) { "with no favorites: ${minimalNames()}" }
        shot("minimal-recents-alone")
        return "$first, then $next once ${names[3]} was opened; with no favorites ${minimalNames()}"
    }

    // More favorites than fit (#40): they end above the All apps link, and
    // the last scrolls all the way into view.
    private fun minimalMany(): String {
        val many = apps.distinctBy { it.label }
        setPrefs {
            it[booleanPreferencesKey(Pref.modeMinimal.key.name)] = true
            it[stringPreferencesKey(Pref.modeMinimalFavorites.key.name)] =
                MinimalFavorites.encode(many.map(MinimalFavorites::key))
        }
        showHome()
        val link = waitForLink() ?: error("no All apps link")
        shot("minimal-many")
        // Names there are drawn no further than the link: seen in the picture.
        val opened = launches()
        device.click(device.displayWidth * 2 / 3, link.centerY())
        settle()
        check(launches() == opened && device.hasObject(By.res(appId, "minimalList"))) { "a tap beside the link opened a name" }
        val x = device.displayWidth / 3
        val last = many.last().label
        repeat(MANY_SWIPES) {
            val end = device.findObject(By.res(appId, "minimalAppName").text(last))
            if (end == null || end.visibleBounds.bottom > link.top) device.swipe(x, link.top - 200, x, link.top - 800, SLOW_STEPS)
            settle()
        }
        check(minimalNames().contains(last)) { "$last never came into view: ${minimalNames()}" }
        shot("minimal-many-end")
        return "${many.size} favorites; the link starts at ${link.top}; $last came into view"
    }

    private fun launches(): Any = runBlocking { graph.preferences.launchCountsFlow.first() }

    // Every app and back (#40): the favorites come back as they were left,
    // the widgets scrolled away, by Back, by home and under a finger; a
    // second press goes to the top.
    private fun minimalReturn(): String {
        val many = apps.distinctBy { it.label }.take(RETURN_FAVORITES)
        setPrefs {
            it[booleanPreferencesKey(Pref.modeMinimal.key.name)] = true
            it[stringPreferencesKey(Pref.modeMinimalFavorites.key.name)] =
                MinimalFavorites.encode(many.map(MinimalFavorites::key))
        }
        showHome()
        val link = waitForLink() ?: error("no All apps link")
        val x = device.displayWidth / 3
        device.swipe(x, link.top - 200, x, link.top - 1100, SLOW_STEPS)
        settle()
        val (left, header) = minimalNames() to headerShift()
        check(header < 0f) { "the top didn't scroll" }
        shot("minimal-return-left")
        fun back(how: String) {
            check(waitFor { minimalNames() == left && headerShift() == header }) {
                "$how left ${minimalNames()} with the top at ${headerShift()}, not $left at $header"
            }
        }
        val all = device.findObject(By.res(appId, "minimalAllApps")) ?: error("the link went")
        all.click()
        check(waitFor { minimalNames() != left }) { "All apps did nothing" }
        settle()
        shot("minimal-return-all")
        device.pressBack()
        back("Back")
        val strip = device.findObject(By.res(appId, "minimalAlphabet")).visibleBounds
        val at = strip.right - STRIP_MIDDLE_DP * context.resources.displayMetrics.density
        val down = SystemClock.uptimeMillis()
        touch(down, down, MotionEvent.ACTION_DOWN, at, strip.exactCenterY())
        SystemClock.sleep(WAVE_MS)
        touch(down, SystemClock.uptimeMillis(), MotionEvent.ACTION_UP, at, strip.exactCenterY())
        check(waitFor { minimalNames() != left }) { "the letters did nothing" }
        settle()
        showHome()
        back("Home")
        // Under a finger, past half way to every app.
        device.swipe(x, device.displayHeight * 4 / 5, x, device.displayHeight / 2, SLOW_STEPS)
        settle()
        shot("minimal-return-between")
        device.pressBack()
        back("Back from between")
        device.pressBack()
        check(waitFor { headerShift() == 0f }) { "the next Back left the top at ${headerShift()}" }
        return "favorites left at ${left.first()} with the top ${header.toInt()} px up; Back from every app and home " +
            "from a letter both came back to that; the next Back went to the top"
    }

    private fun waitForLink(): android.graphics.Rect? {
        waitFor { device.hasObject(By.res(appId, "minimalAllApps")) || pressHomeAnd { false } }
        return device.findObject(By.res(appId, "minimalAllApps"))?.visibleBounds
    }

    private fun pressHomeAnd(test: () -> Boolean): Boolean {
        showHome()
        return test()
    }

    private fun glanceShown(id: Int): Boolean {
        var shown = false
        onLauncher { shown = widgetHost(it.window.decorView, id)?.visibility == View.VISIBLE }
        return shown
    }

    private fun minimalWidgetHeight(): Int {
        var height = 0
        onLauncher { height = it.findViewById<View>(R.id.minimalWidgets).height }
        return height
    }

    private fun storedPref(key: Preferences.Key<String>): String? =
        runBlocking { context.novaReduxStore.data.first()[key] }

    private fun minimalNameColor(): Int {
        var color = 0
        onLauncher { color = it.findViewById<android.widget.TextView>(R.id.minimalAppName)?.currentTextColor ?: 0 }
        return color
    }

    // Empty while the list is redrawn under the finder.
    private fun minimalNames(): List<String> = try {
        device.findObjects(By.res(appId, "minimalAppName")).mapNotNull { it.text }
    } catch (stale: StaleObjectException) {
        Log.i(TAG, "redrawn under the finder: ${stale.message}")
        emptyList()
    }

    // An icon's or label's size on the home screen (width for the icon,
    // height for the label), or 0 if it isn't there.
    private fun partSize(label: String, part: String): Int {
        // Gone stale under the finder as the mode redraws home: not there yet.
        val bounds = try {
            device.findObject(By.desc(label))?.findObject(By.res(appId, part))?.visibleBounds
        } catch (stale: StaleObjectException) {
            Log.i(TAG, "redrawn under the finder: ${stale.message}")
            null
        }
        return when {
            bounds == null -> 0
            part == "icon" -> bounds.width()
            else -> bounds.height()
        }
    }

    private fun secure(name: String): String = device.executeShellCommand("settings get secure $name").trim()

    // "null" is how settings prints one the phone doesn't have.
    private fun putSecure(name: String, value: String) {
        val command = if (value == "null") "settings delete secure $name" else "settings put secure $name $value"
        device.executeShellCommand(command)
    }

    // NovaRedux's greyscale mode among its rules, by its condition.
    private fun greyRule(manager: NotificationManager): String? =
        manager.automaticZenRules.entries.firstOrNull { it.value.conditionId.toString() == GREY_CONDITION }?.key

    private fun waitFor(test: () -> Boolean): Boolean {
        val until = SystemClock.uptimeMillis() + WAIT_MS
        while (!test()) {
            if (SystemClock.uptimeMillis() > until) return false
            SystemClock.sleep(TAP_MS)
        }
        return true
    }

    // E-ink mode with Calm mode's names only (#33): the drawer in pages,
    // each a column of names (a phone tester found icons there).
    private fun einkCalmNames(): String {
        setPrefs {
            it[booleanPreferencesKey(Pref.modeEink.key.name)] = true
            it[booleanPreferencesKey(Pref.modeCalm.key.name)] = true
            it[booleanPreferencesKey(Pref.modeCalmNamesOnly.key.name)] = true
        }
        showHome()
        check(openDrawer()) { "the drawer didn't open" }
        val pager = device.wait(Until.findObject(By.res(appId, "drawerPager")), WAIT_MS)?.visibleBounds
            ?: error("the drawer isn't in pages")
        val first = drawerNames()
        check(first.size > 1) { "the first page has ${first.size} names" }
        check(drawerIcons() == 0) { "a page of names shows icons" }
        shot("eink-names")
        val edge = pager.width() / EDGE_SHARE
        device.swipe(pager.right - edge, pager.centerY(), pager.left + edge, pager.centerY(), FLICK_STEPS)
        settle()
        val next = drawerNames()
        shot("eink-names-next")
        check(next.isNotEmpty() && next.first() != first.first()) { "a swipe didn't turn to the next page" }
        return "pages of names, no icons: ${first.size} on the first, from ${first.first()}; " +
            "the next from ${next.first()}"
    }

    // E-ink mode turned off after the home screen was made while it was on,
    // as after a restart, an update or a theme change with it on (#35). A
    // phone tester saw every animation on the home screen leave its frames
    // behind, like e-ink ghosting, with the mode long off. Closing the
    // drawer must leave home as it was.
    private fun einkOff(): String {
        layout(listOf(appItem(app(*SETTINGS), 0, ROW), appItem(app(*CLOCKS), 1, ROW)))
        setPrefs { it[booleanPreferencesKey(Pref.modeEink.key.name)] = true }
        showHome()
        onLauncher { it.recreate() }
        SystemClock.sleep(SETTLE_MS)
        check(device.wait(Until.hasObject(By.res(appId, "workspacePager")), WAIT_MS)) { "home didn't come back" }
        shot("eink-off-made")
        setPrefs { it[booleanPreferencesKey(Pref.modeEink.key.name)] = false }
        val before = shot("eink-off-home")
        check(openDrawer()) { "the drawer didn't open" }
        shot("eink-off-drawer")
        device.pressBack()
        val after = shot("eink-off-closed")
        val changed = changedShare(before, after)
        val share = String.format(Locale.ROOT, "%.1f%%", changed * PERCENT)
        check(changed < MOST_CHANGED) { "the drawer closed, and $share of the home screen stayed changed" }
        return "with E-ink mode on while home was made, then off: the drawer closed and $share of home changed"
    }

    // E-ink mode's drawer, in pages, on home made while the mode was on (as
    // after an update): a finger dragged slowly sideways, then up the page,
    // each photographed with the finger still down. A phone tester found
    // the drawer wouldn't scroll.
    private fun einkDrawer(): String {
        // Pages of 3 by 3, so the emulator's apps fill several.
        setPrefs {
            it[booleanPreferencesKey(Pref.modeEink.key.name)] = true
            it[intPreferencesKey(Pref.drawerColumns.key.name)] = SMALL_GRID
            it[intPreferencesKey(Pref.drawerRows.key.name)] = SMALL_GRID
        }
        showHome()
        onLauncher { it.recreate() }
        SystemClock.sleep(SETTLE_MS)
        check(device.wait(Until.hasObject(By.res(appId, "workspacePager")), WAIT_MS)) { "home didn't come back" }
        check(openDrawer()) { "the drawer didn't open" }
        val pager = device.wait(Until.findObject(By.res(appId, "drawerPager")), WAIT_MS)?.visibleBounds
            ?: error("the drawer isn't in pages")
        val first = drawerNames()
        var dots = false
        onLauncher { dots = it.findViewById<View>(R.id.drawerPageIndicator)?.visibility == View.VISIBLE }
        check(dots) { "the pages show no page dots" }
        shot("eink-drawer")
        val edge = pager.width() / EDGE_SHARE
        drag(pager.right - edge, pager.centerY(), pager.left + edge, pager.centerY(), "eink-drawer-sideways")
        val turned = drawerNames()
        shot("eink-drawer-turned")
        drag(pager.centerX(), pager.bottom - edge, pager.centerX(), pager.top + edge, "eink-drawer-up")
        val after = drawerNames()
        shot("eink-drawer-after-up")
        check(first.isNotEmpty() && turned.isNotEmpty() && turned.first() != first.first()) {
            "a slow sideways drag didn't turn the page: ${first.firstOrNull()} then ${turned.firstOrNull()}"
        }
        // More rows set than a page holds at the tiles' own height, as a
        // grid set for the scrolling drawer: they share the page out, every
        // tile whole. A phone tester's last row was cut off, out of reach.
        setPrefs { it[intPreferencesKey(Pref.drawerRows.key.name)] = TALL_GRID_ROWS }
        settle()
        val cut = tilesCutOff()
        shot("eink-drawer-rows")
        check(cut == 0) { "with $TALL_GRID_ROWS rows set, $cut tiles ran past the bottom of the page" }
        // Scrolling drawer: the drawer's own style, a list that scrolls (3
        // rows in view, so the emulator's apps run past them).
        setPrefs {
            it[booleanPreferencesKey(Pref.modeEinkScrollDrawer.key.name)] = true
            it[intPreferencesKey(Pref.drawerRows.key.name)] = SMALL_GRID
        }
        settle()
        val paged = device.hasObject(By.res(appId, "drawerPager"))
        check(device.hasObject(By.res(appId, "drawerRecycler")) && !paged) {
            "Scrolling drawer left the drawer in pages"
        }
        val list = device.findObject(By.res(appId, "drawerRecycler")).visibleBounds
        val top = drawerNames().firstOrNull()
        device.swipe(list.centerX(), list.bottom - edge, list.centerX(), list.top + edge, SLOW_SWIPE_STEPS)
        settle()
        val scrolled = drawerNames().firstOrNull()
        shot("eink-drawer-scrolling")
        check(top != null && scrolled != top) { "Scrolling drawer's list didn't scroll: $top, then $scrolled" }
        return "page dots showed; a slow drag turned the page from ${first.first()} to ${turned.first()}, " +
            "a drag up left ${after.firstOrNull()} in view; $TALL_GRID_ROWS rows set fit the page whole; " +
            "Scrolling drawer scrolled from $top to $scrolled"
    }

    // E-ink mode for color e-paper: grey and still at first, Show color
    // brings the icons' colours back and leaves it still, and Allow
    // animations the motion, whose frames the drawer mustn't leave behind.
    private fun einkColor(): String {
        layout(listOf(appItem(app(*SETTINGS), 0, ROW), appItem(app(*CLOCKS), 1, ROW)))
        setPrefs { it[booleanPreferencesKey(Pref.modeEink.key.name)] = true }
        showHome()
        val grey = colouredShare(shot("eink-color-off"))
        check(grey == 0.0) { "E-ink mode's home shows colour without Show color" }
        setPrefs { it[booleanPreferencesKey(Pref.modeEinkColor.key.name)] = true }
        val before = shot("eink-color-on")
        val colour = colouredShare(before)
        check(colour > 0.0) { "Show color left home grey" }
        check(graph.preferences.latest?.disableAnimations == true) { "Show color let the animations play" }
        setPrefs { it[booleanPreferencesKey(Pref.modeEinkAnimations.key.name)] = true }
        check(waitFor { graph.preferences.latest?.disableAnimations == false }) { "the animations stayed held" }
        check(openDrawer()) { "the drawer didn't open" }
        shot("eink-color-drawer")
        device.pressBack()
        val changed = changedShare(before, shot("eink-color-closed"))
        check(changed < MOST_CHANGED) { "the drawer's animation left ${changed * PERCENT}% of home changed" }
        return String.format(
            Locale.ROOT, "no colour at first, %.2f%% of home with Show color; animations back, %.1f%% left behind",
            colour * PERCENT, changed * PERCENT
        )
    }

    // The share of the screen below the status bar that is in colour.
    private fun colouredShare(picture: File): Double {
        val bitmap = BitmapFactory.decodeFile(picture.path) ?: error("can't read ${picture.name}")
        var seen = 0
        var coloured = 0
        for (y in bitmap.height / STATUS_SHARE until bitmap.height step SAMPLE_STEP) {
            for (x in 0 until bitmap.width step SAMPLE_STEP) {
                seen++
                val p = bitmap.getPixel(x, y)
                val parts = listOf(Color.red(p), Color.green(p), Color.blue(p))
                if (parts.max() - parts.min() > PIXEL_TOLERANCE) coloured++
            }
        }
        return coloured.toDouble() / seen.coerceAtLeast(1)
    }

    // The tiles of the drawer's page in view that run past its bottom,
    // counted from the views themselves; -1 with no page to look at.
    private fun tilesCutOff(): Int {
        var cut = -1
        onLauncher { launcher ->
            val pager = launcher.findViewById<androidx.viewpager2.widget.ViewPager2>(R.id.drawerPager)
            val pages = pager?.getChildAt(0) as? androidx.recyclerview.widget.RecyclerView
            val page = pages?.layoutManager?.findViewByPosition(pager.currentItem)
                as? androidx.recyclerview.widget.RecyclerView
            if (page != null) cut = (0 until page.childCount).count { page.getChildAt(it).bottom > page.height }
        }
        return cut
    }

    // A finger pressed, moved in steps and lifted, photographed halfway.
    private fun drag(fromX: Int, fromY: Int, toX: Int, toY: Int, name: String) {
        val down = SystemClock.uptimeMillis()
        touch(down, down, MotionEvent.ACTION_DOWN, fromX.toFloat(), fromY.toFloat())
        (1..DRAG_STEPS).forEach { step ->
            val x = fromX + (toX - fromX) * step / DRAG_STEPS.toFloat()
            val y = fromY + (toY - fromY) * step / DRAG_STEPS.toFloat()
            touch(down, SystemClock.uptimeMillis(), MotionEvent.ACTION_MOVE, x, y)
            SystemClock.sleep(TAP_MS)
            if (step == DRAG_STEPS / 2) snap(name)
        }
        touch(down, SystemClock.uptimeMillis(), MotionEvent.ACTION_UP, toX.toFloat(), toY.toFloat())
        settle()
    }

    // The share of the screen below the status bar (its clock moves) that
    // differs between two pictures, sampled every few pixels.
    private fun changedShare(first: File, second: File): Double {
        val a = BitmapFactory.decodeFile(first.path) ?: error("can't read ${first.name}")
        val b = BitmapFactory.decodeFile(second.path) ?: error("can't read ${second.name}")
        check(a.width == b.width && a.height == b.height) { "pictures of two sizes" }
        var compared = 0
        var changed = 0
        for (y in a.height / STATUS_SHARE until a.height step SAMPLE_STEP) {
            for (x in 0 until a.width step SAMPLE_STEP) {
                compared++
                val p = a.getPixel(x, y)
                val q = b.getPixel(x, y)
                val distance = Math.abs(Color.red(p) - Color.red(q)) + Math.abs(Color.green(p) - Color.green(q)) +
                    Math.abs(Color.blue(p) - Color.blue(q))
                if (distance > PIXEL_TOLERANCE) changed++
            }
        }
        return changed.toDouble() / compared.coerceAtLeast(1)
    }

    // The names the drawer shows, and how many icons: on the screen only, as
    // the pages either side of a paged drawer's are laid out too.
    private fun drawerNames(): List<String> = drawerShown("appLabel").mapNotNull { it.text }

    private fun drawerIcons(): Int = drawerShown("appIcon").size

    private fun drawerShown(id: String): List<UiObject2> =
        device.findObject(By.res(appId, "drawerSheet"))?.findObjects(By.res(appId, id))
            ?.filter { !it.visibleBounds.isEmpty }.orEmpty()

    // A long press on the drawer's first name, then up the screen and let
    // go, photographed on the way: which app it was.
    private fun dragOutOfDrawer(): String {
        val label = device.findObject(By.res(appId, "drawerSheet"))?.findObject(By.res(appId, "appLabel"))
            ?: error("no name to press")
        val name = label.text
        val from = label.visibleCenter
        val down = SystemClock.uptimeMillis()
        touch(down, down, MotionEvent.ACTION_DOWN, from.x.toFloat(), from.y.toFloat())
        SystemClock.sleep(HOLD_MS)
        val to = device.displayHeight / DRAG_TO_SHARE
        (1..DRAG_STEPS).forEach { step ->
            val y = from.y - (from.y - to) * step / DRAG_STEPS.toFloat()
            touch(down, SystemClock.uptimeMillis(), MotionEvent.ACTION_MOVE, from.x.toFloat(), y)
            SystemClock.sleep(TAP_MS)
            if (step == DRAG_STEPS / 2) snap("calm-dragging")
        }
        snap("calm-drag-held")
        touch(down, SystemClock.uptimeMillis(), MotionEvent.ACTION_UP, from.x.toFloat(), to.toFloat())
        return name
    }

    // Errors and crashes the log has from the launcher since it was cleared.
    private fun loggedTrouble(): List<String> {
        val pid = Process.myPid()
        val crashes = device.executeShellCommand("logcat -d -b crash").lines().filter { it.isNotBlank() }
        val errors = device.executeShellCommand("logcat -d --pid=$pid *:E").lines()
            .filter { it.isNotBlank() && !it.startsWith("-----") }
        return (crashes + errors).takeLast(LOG_LINES_KEPT)
    }

    // ---- Setting up ---------------------------------------------------------

    // As the Screens tour sets up: the first-run layout, the fresh search bar,
    // onboarding done, and a Home press that does nothing of its own.
    private fun prepare() = runBlocking {
        // `adb install -g` grants it, and with it Grey screen would use
        // color correction: only calm-color gives it, as a user's command
        // does (#37).
        device.executeShellCommand("pm revoke $appId $WRITE_SECURE_SETTINGS")
        val prefs = graph.preferences.snapshot()
        // Planted whatever the seed's claim says: the first-run wizard, up
        // as the app became the home app, can claim it and be stopped
        // before it plants, as the tour's start restarts the app. The
        // claim keeps a wizard started later from planting a second.
        if (graph.repository.modelFlow.first().items.isEmpty()) {
            graph.preferences.claimDefaultLayoutSeed()
            graph.repository.seedDefaultLayout(
                DefaultLayoutBuilder.buildItems(context, graph.catalog, prefs.gridCols, prefs.gridRows, prefs.dockCount)
            )
            graph.preferences.set(
                Pref.searchBarConfig, SearchBarConfig(desktop = DesktopSearchBarConfig.FRESH).encode()
            )
        }
        graph.preferences.markOnboardingDone()
        context.novaReduxStore.edit { it[stringPreferencesKey(Pref.homeButtonAction.key.name)] = "NONE" }
        storeBefore = context.novaReduxStore.data.first()
        homeItems = graph.repository.modelFlow.first().items
        cols = prefs.gridCols
    }

    // The settings and the home screen as prepare() left them.
    private fun reset() {
        repeat(2) { device.pressBack() }
        runBlocking {
            context.novaReduxStore.edit { store ->
                store.clear()
                store += storeBefore
            }
            graph.repository.replantDefaultLayout(homeItems)
        }
    }

    // Only these on the first page; the dock as planted.
    private fun layout(items: List<LauncherItem>) = runBlocking {
        val dock = homeItems.filter { it.container == ContainerType.DOCK }
        val dockIds = dock.mapTo(HashSet()) { it.id }
        val inDockFolders = homeItems.filter { it.container == ContainerType.FOLDER && it.folderId in dockIds }
        graph.repository.replantDefaultLayout(dock + inDockFolders + items)
    }

    private fun setPrefs(change: (MutablePreferences) -> Unit) {
        runBlocking { context.novaReduxStore.edit { change(it) } }
    }

    private fun appItem(app: LaunchableApp, cellX: Int, cellY: Int) = LauncherItem(
        id = "tour-${app.packageName}-$cellX-$cellY", itemType = ItemType.APP, container = ContainerType.WORKSPACE,
        page = 0, cellX = cellX, cellY = cellY, label = app.label, packageName = app.packageName,
        className = app.className, userSerial = app.userSerial
    )

    // The first of these packages installed, else any other app.
    private fun app(vararg packages: String): LaunchableApp =
        packages.firstNotNullOfOrNull { name -> apps.firstOrNull { it.packageName == name } }
            ?: apps.first { it.packageName != appId }

    private fun ownApp(): LaunchableApp =
        apps.filter { it.packageName == appId }.minByOrNull { if (it.className.endsWith("LauncherActivity")) 0 else 1 }
            ?: error("this build has no icon of its own")

    private fun bindDoubleTap(action: String) =
        setPrefs { it[stringSetPreferencesKey(Pref.gestureBindings.key.name)] = setOf("DOUBLE_TAP:$action") }

    private fun enableAccessibility() {
        val service = "$appId/${NovaReduxAccessibilityService::class.java.name}"
        device.executeShellCommand("settings put secure enabled_accessibility_services $service")
        device.executeShellCommand("settings put secure accessibility_enabled 1")
        SystemClock.sleep(SERVICE_WAIT_MS)
    }

    private fun disableAccessibility() {
        device.executeShellCommand("settings delete secure enabled_accessibility_services")
        SystemClock.sleep(SERVICE_WAIT_MS)
    }

    private fun allowNotifications() {
        val listener = "$appId/${NovaReduxNotificationListener::class.java.name}"
        device.executeShellCommand("cmd notification allow_listener $listener")
        SystemClock.sleep(SERVICE_WAIT_MS)
    }

    private fun post(id: Int, title: String, text: String) {
        notifications.createNotificationChannel(
            NotificationChannel(CHANNEL, "Feature tour", NotificationManager.IMPORTANCE_DEFAULT)
        )
        notifications.notify(
            id,
            Notification.Builder(context, CHANNEL)
                .setSmallIcon(android.R.drawable.ic_dialog_info)
                .setContentTitle(title)
                .setContentText(text)
                .build()
        )
    }

    // A local calendar with one event tomorrow, written with the shell's
    // calendar access, as this app has none to write with.
    private fun addCalendarEvent(title: String) {
        automation.adoptShellPermissionIdentity(Manifest.permission.WRITE_CALENDAR, Manifest.permission.READ_CALENDAR)
        try {
            val account = "NovaRedux tour"
            val calendars = CalendarContract.Calendars.CONTENT_URI.buildUpon()
                .appendQueryParameter(CalendarContract.CALLER_IS_SYNCADAPTER, "true")
                .appendQueryParameter(CalendarContract.Calendars.ACCOUNT_NAME, account)
                .appendQueryParameter(CalendarContract.Calendars.ACCOUNT_TYPE, CalendarContract.ACCOUNT_TYPE_LOCAL)
                .build()
            val calendar = context.contentResolver.insert(
                calendars,
                ContentValues().apply {
                    put(CalendarContract.Calendars.ACCOUNT_NAME, account)
                    put(CalendarContract.Calendars.ACCOUNT_TYPE, CalendarContract.ACCOUNT_TYPE_LOCAL)
                    put(CalendarContract.Calendars.NAME, account)
                    put(CalendarContract.Calendars.CALENDAR_DISPLAY_NAME, account)
                    put(CalendarContract.Calendars.CALENDAR_COLOR, CALENDAR_COLOR)
                    put(CalendarContract.Calendars.CALENDAR_ACCESS_LEVEL, CalendarContract.Calendars.CAL_ACCESS_OWNER)
                    put(CalendarContract.Calendars.OWNER_ACCOUNT, account)
                    put(CalendarContract.Calendars.VISIBLE, 1)
                    put(CalendarContract.Calendars.SYNC_EVENTS, 1)
                }
            ) ?: error("the calendar provider took no calendar")
            val start = System.currentTimeMillis() + DateUtils.DAY_IN_MILLIS
            context.contentResolver.insert(
                CalendarContract.Events.CONTENT_URI,
                ContentValues().apply {
                    put(CalendarContract.Events.CALENDAR_ID, ContentUris.parseId(calendar))
                    put(CalendarContract.Events.TITLE, title)
                    put(CalendarContract.Events.EVENT_LOCATION, "Main Street clinic")
                    put(CalendarContract.Events.DTSTART, start)
                    put(CalendarContract.Events.DTEND, start + DateUtils.HOUR_IN_MILLIS)
                    put(CalendarContract.Events.EVENT_TIMEZONE, TimeZone.getDefault().id)
                }
            ) ?: error("the calendar provider took no event")
        } finally {
            automation.dropShellPermissionIdentity()
        }
    }

    // ---- Widgets ------------------------------------------------------------

    private fun allowWidgets() {
        device.executeShellCommand("appwidget grantbind --package $appId --user 0")
    }

    // A widget bound to the launcher's own host, as its add flow binds one.
    private fun bind(provider: ComponentName): Int {
        val id = NovaReduxWidgetHost(context.applicationContext, NovaReduxWidgetHost.HOST_ID).allocateAppWidgetId()
        check(AppWidgetManager.getInstance(context).bindAppWidgetIdIfAllowed(id, provider)) {
            "binding ${provider.flattenToShortString()} was refused"
        }
        return id
    }

    // Another app's widget that needs no setup, a clock's if there is one.
    private fun otherWidget(): AppWidgetProviderInfo? =
        AppWidgetManager.getInstance(context).installedProviders
            .filter { it.provider.packageName != appId && it.configure == null }
            .minByOrNull { if ("clock" in it.provider.packageName) 0 else 1 }

    // What the glance widget's date line says today.
    private fun glanceDate(): String = DateUtils.formatDateTime(
        context, System.currentTimeMillis(),
        DateUtils.FORMAT_SHOW_WEEKDAY or DateUtils.FORMAT_SHOW_DATE or DateUtils.FORMAT_ABBREV_MONTH
    )

    // ---- Moving about -------------------------------------------------------

    // By class: this build may not be the default home app.
    private fun showHome() {
        context.startActivity(
            Intent(context, LauncherActivity::class.java)
                .setAction(Intent.ACTION_MAIN)
                .addCategory(Intent.CATEGORY_HOME)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        )
        // The home pages, or a mode's own home over them (#40, #41).
        check(waitFor { HOMES.any { device.hasObject(By.res(appId, it)) } }) { "the home screen didn't draw" }
        repeat(2) { if (device.hasObject(By.res(appId, "drawerSheet"))) device.pressBack() }
        settle()
    }

    private fun search(query: String) {
        val bar = device.wait(Until.findObject(By.res(appId, "desktopSearchBar")), WAIT_MS)
            ?: error("no search bar on the home screen")
        bar.click()
        retype(query)
    }

    private fun retype(query: String) {
        val field = device.wait(Until.findObject(By.focused(true).clazz(EditText::class.java)), WAIT_MS)
            ?: error("no search field to type in")
        field.text = query
        SystemClock.sleep(QUERY_MS)
    }

    // A pull up from above the dock, past half the screen.
    private fun openDrawer(): Boolean {
        val x = device.displayWidth / 2
        val height = device.displayHeight
        device.swipe(x, height * PULL_FROM / PULL_SHARES, x, height * PULL_TO / PULL_SHARES, SLOW_SWIPE_STEPS)
        return device.wait(Until.hasObject(By.res(appId, "drawerSheet")), WAIT_MS)
    }

    // A slow pull rightward across the first page.
    private fun openFeed() {
        val y = device.displayHeight / 2
        val edge = device.displayWidth / EDGE_SHARE
        device.swipe(edge, y, device.displayWidth - edge, y, SLOW_SWIPE_STEPS)
        SystemClock.sleep(FEED_WAIT_MS)
    }

    private fun startSettings(section: Int, highlight: Int) {
        context.startActivity(
            Intent(context, SettingsActivity::class.java)
                .putExtra(SettingsActivity.EXTRA_SECTION_TITLE_RES, section)
                .putExtra(SettingsActivity.EXTRA_HIGHLIGHT_TITLE_RES, highlight)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
        check(device.wait(Until.hasObject(By.res(appId, "settingsCoordinator")), WAIT_MS)) { "Settings didn't open" }
    }

    // Two taps in the middle of the empty first page, close enough together
    // to be a double tap.
    private fun doubleTapMiddle() {
        val x = device.displayWidth / 2f
        val y = device.displayHeight / 2f
        repeat(2) {
            val down = SystemClock.uptimeMillis()
            touch(down, down, MotionEvent.ACTION_DOWN, x, y)
            SystemClock.sleep(TAP_MS)
            touch(down, SystemClock.uptimeMillis(), MotionEvent.ACTION_UP, x, y)
            SystemClock.sleep(TAP_GAP_MS)
        }
    }

    private fun touch(downTime: Long, eventTime: Long, action: Int, x: Float, y: Float) {
        val event = MotionEvent.obtain(downTime, eventTime, action, x, y, 0)
        event.source = InputDevice.SOURCE_TOUCHSCREEN
        automation.injectInputEvent(event, true)
        event.recycle()
    }

    private fun screenshotCount(): Int =
        device.executeShellCommand("ls /sdcard/Pictures/Screenshots").lines().count { it.endsWith(".png") }

    // What the system log says of launches it stopped or split, for a step
    // that failed.
    private fun launchNotes(): String {
        val lines = device.executeShellCommand("logcat -d -t $LOG_LINES").lines()
            .filter { line -> LAUNCH_NOTES.any { it in line } }
            .takeLast(LOG_LINES_KEPT)
        return if (lines.isEmpty()) "The log says nothing of it." else lines.joinToString(" | ")
    }

    // How far down the screen each app's window starts.
    private fun windowTops(): Map<String, Int> = automation.windows.mapNotNull { window ->
        window.root?.packageName?.toString()?.let { it to Rect().also(window::getBoundsInScreen).top }
    }.toMap()

    // The packages of the windows on screen.
    private fun windowPackages(): Set<String> =
        automation.windows.mapNotNullTo(HashSet()) { it.root?.packageName?.toString() }

    // Whether a flash is lit, as the camera service tells every app.
    private class TorchWatch(context: Context) : CameraManager.TorchCallback() {
        private val camera = context.getSystemService(CameraManager::class.java)
        private val modes = ConcurrentHashMap<String, Boolean>()
        val hasFlash = camera.cameraIdList.any {
            camera.getCameraCharacteristics(it).get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
        }
        val lit: Boolean get() = modes.values.any { it }

        init {
            camera.registerTorchCallback(context.mainExecutor, this)
        }

        override fun onTorchModeChanged(cameraId: String, enabled: Boolean) {
            modes[cameraId] = enabled
        }

        fun close() = camera.unregisterTorchCallback(this)
    }

    private fun waitFor(timeoutMs: Long = WAIT_MS, condition: () -> Boolean): Boolean {
        val end = SystemClock.uptimeMillis() + timeoutMs
        while (SystemClock.uptimeMillis() < end) {
            if (condition()) return true
            SystemClock.sleep(POLL_MS)
        }
        return condition()
    }

    private fun settle() {
        device.waitForIdle()
        SystemClock.sleep(SETTLE_MS)
    }

    private fun shot(name: String): File {
        settle()
        return snap(name)
    }

    // As it is this moment, moving or not.
    private fun snap(name: String): File {
        shots += 1
        val file = File(dir, String.format(Locale.ROOT, "%02d-%s.png", shots, name))
        device.takeScreenshot(file)
        return file
    }

    private companion object {
        const val TAG = "FeatureTour"
        const val WAIT_MS = 8_000L
        const val SETTLE_MS = 1_500L
        const val QUERY_MS = 2_000L
        const val FEED_WAIT_MS = 3_000L
        const val SERVICE_WAIT_MS = 3_000L
        const val PAIR_WAIT_MS = 10_000L
        const val POLL_MS = 250L
        const val TAP_MS = 40L
        const val TAP_GAP_MS = 90L
        const val SLOW_SWIPE_STEPS = 60
        const val FLICK_STEPS = 12
        // A second with no move: past a long press.
        const val HOLD_STEPS = 200
        const val MANY_SWIPES = 4
        const val RETURN_FAVORITES = 12
        // A light photo for Minimal mode, and a height clear of the status
        // bar and above the clock's text.
        const val PHOTO_COLOR = 0xFFF2D7A0.toInt()
        const val PHOTO_AT_Y = 180
        const val ICON_SWIPE_STEPS = 10
        const val ICON_SWIPE_SHARE = 6
        const val PULL_SHARES = 20
        const val PULL_FROM = 15
        const val PULL_TO = 1
        const val EDGE_SHARE = 10
        const val HOLD_MS = 900L
        const val SMALL_GRID = 3
        const val GREY_CONDITION = "novaredux://modes/calm/grey"
        const val WRITE_SECURE_SETTINGS = "android.permission.WRITE_SECURE_SETTINGS"
        const val GROWN = 1.2f
        const val MIN_NAMES = 3
        val HOMES = listOf("workspacePager", "minimalHome", "tileHome")
        const val WIDENED = 1.5f
        const val SLOW_STEPS = 60
        // The wave alphabet's touch band's middle, in from the edge
        // (WaveAlphabetView's BAND_DP / 2), and long enough for its wave.
        const val STRIP_MIDDLE_DP = 24
        // A scroll on a stack: the stand-in list's rows; a drag's steps and
        // their spacing (a finger's pace), a press held past a long press
        // before its drag, and how many Backs may close what one left up.
        const val LIST_ROWS = 40
        const val FINGER_STEPS = 30
        const val FRAME_MS = 16L
        const val HELD_MS = 700L
        const val MAX_BACKS = 4
        // A real finger's swipe: a sixth of the screen in six moves, and a
        // tap above a sheet at a tenth of the height.
        const val SWIPE_SHARE = 6
        const val QUICK_STEPS = 6
        const val TOP_TAP_SHARE = 10
        // How far into the sheet a finger takes it: its title row, below
        // the handle (a drag down from the handle of an open sheet starts
        // under the status bar's edge, where the shade takes it).
        const val SHEET_GRIP_PX = 130
        const val SEARCH_CLEAR_DP = 52
        const val WAVE_MS = 400L
        // Calm mode's list: room under the tabs, and names a list's size.
        const val TAB_GAP_LEAST_DP = 8
        const val NAME_LEAST_SP = 16
        const val DALTONIZER_ENABLED = "accessibility_display_daltonizer_enabled"
        const val DALTONIZER = "accessibility_display_daltonizer"
        const val GRAYSCALE_FILTER = "0"
        const val PROTANOMALY = "11"
        const val DEUTERANOMALY = "12"
        const val TRITANOMALY = "13"
        // Condition.STATE_TRUE and STATE_FALSE, as the rule states read.
        const val STATE_ON = 1
        const val STATE_OFF = 0
        // More rows than fit a page of the emulator's at a tile's own height.
        const val TALL_GRID_ROWS = 9
        // The status bar's share of the height is under 1/STATUS_SHARE.
        const val STATUS_SHARE = 16
        const val SAMPLE_STEP = 4
        const val PIXEL_TOLERANCE = 48
        const val MOST_CHANGED = 0.05
        const val PERCENT = 100.0
        const val DRAG_STEPS = 24
        const val DRAG_TO_SHARE = 3
        const val ROW = 3
        const val FULL_BLUR = 100
        const val SEE_THROUGH = 0.6f
        const val HOURS_AHEAD = 3
        const val RECENTS_SEEDED = 15
        // OrientationEventListener's reading for a phone on its side, its
        // left edge up.
        const val HELD_ON_SIDE = 90
        const val TEXT_ID = 41
        const val SUMMARY_ID = 42
        const val HELD_TITLE = "Shop"
        // Single words: the shell command isn't parsed by a shell.
        const val CONTROL_TITLE = "Elsewhere"
        const val CONTROL_TAG = "feature_tour_control"
        const val CONTROL_TEXT = "Unheld"
        const val CHANNEL = "feature_tour"
        const val LOG_LINES = 1500
        const val LOG_LINES_KEPT = 10
        const val SPLIT_LOG = "WM_SHELL_SPLIT_SCREEN"
        val LAUNCH_NOTES = listOf(
            "Background activity launch blocked", "Abort background activity", "BAL_BLOCK", "LAUNCH_ADJACENT",
            "ShellSplitScreen", "AppPairActivity"
        )
        const val PIN = "1234"
        const val CALENDAR_COLOR = 0xFF3F72AF.toInt()
        const val SYSTEM_FONTS = "/system/fonts"
        val FONTS = listOf("DancingScript-Regular.ttf", "ComingSoon.ttf", "CutiveMono.ttf", "NotoSerif-Regular.ttf")
        const val CALL = "Call "
        const val OPEN = "Open "
        val POWER_MENU: Pattern = Pattern.compile("(?i)power off|restart")
        val SETTINGS = arrayOf("com.android.settings")
        val CLOCKS = arrayOf("com.google.android.deskclock", "com.android.deskclock")
        val CALENDARS = arrayOf("com.google.android.calendar", "com.android.calendar")
        val CONTACTS = arrayOf("com.google.android.contacts", "com.android.contacts")
    }
}
