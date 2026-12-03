# Calm mode

Calm mode makes the phone pull at you less. Much of what brings people back to a phone is colour, red dots and apps picked for them; with Calm mode on, NovaRedux shows none of those. It is off until you turn it on, in **Settings › Modes**, and it works offline on any phone.

## What it changes

While Calm mode is on, NovaRedux:

- shows no notification badges, and no notification text in place of icon labels
- leaves out the drawer's row of frequent apps, and the search window's row of apps and suggested shortcuts
- offers no web suggestions as you type
- leaves out the feed page
- shows the app drawer as a list

Those settings show greyed in Settings, marked "Set by Calm mode". Calm mode never changes them: it lays its values over yours while it is on, so turning it off brings everything back as it was, and a backup holds your own settings, not the mode's.

Options, under Calm mode:

- **Grey screen** takes the colour out of every NovaRedux screen. On Android 15 and up it greys the whole phone as well, with Android's own greyscale (the one Bedtime mode uses), once NovaRedux has Do Not Disturb access: **Grey the whole phone** under it opens that page, and notification access brings it too. NovaRedux then keeps one mode of its own, "NovaRedux Calm mode", which you'll see among Android's modes: its only effect is the greyscale, it silences nothing, and it is on exactly while Grey screen is. On older Android, or without the access, NovaRedux's screens go grey and the rest keep their colour.
- **Names only in the drawer** shows apps in the drawer by name, without their icons.
- **Only chosen apps** shows only the apps you pick under **Chosen apps**: everything else is hidden from the home screen, the dock, folders, the drawer and search while Calm mode is on, and back in its place when it goes off. A folder with none of them in it is hidden too; widgets stay. NovaRedux's own Settings always shows, so Calm mode turns off as it always does. With nothing chosen, every app shows.

With E-ink mode on too, Calm mode decides what shows and E-ink mode how things draw and move: the drawer stays in pages, and with names only each page is a column of names.

## Schedules

**Schedules** turn Calm mode on and off by itself: pick the days, then the time it starts and the time it ends. An end before the start runs past midnight, as a night does; an end at the start keeps it on all day. There can be several schedules.

Turned off while a schedule has it on, Calm mode stays off until that stretch ends, then follows its schedules again. Turned on by hand, it stays on until you turn it off.

## A pause before distracting apps

Mark apps under **Pause before apps**, and while Calm mode is on, opening one of them from NovaRedux waits on a short pause first: the app's name, how often you opened it today, and a countdown, then **Open** or **Not now**. A pause turns a reflex into a choice without locking anyone out. Once opened, the same app goes without a pause for a few minutes.

- **Pause length** sets the countdown, from 3 to 30 seconds (10 at first).
- **Hold their notifications**: while Calm mode is on, those apps' notifications wait for Notification summary's delivery times, beside any apps Notification summary holds already. It needs notification access, as Notification summary does.
- **Wait to turn off**: turning Calm mode off, from its switch, the action or the tile, takes half a minute first.

Only opens through NovaRedux pause: an app opened from a notification, Recents or another app opens at once. The counts of opens stay on the phone, in a file of their own, and never go into a backup.

## Turning it on and off

- the switch on the Modes page
- the **Toggle Calm mode** action, for any gesture, the home button or a home screen icon
- the **Calm mode** Quick Settings tile (edit your Quick Settings to add it)

## What it doesn't do

Calm mode only changes NovaRedux. It doesn't silence notifications, block apps or change other apps: an app hidden by Only chosen apps still opens from a gesture bound to it, a notification, Recents or another app; Android's own Focus mode and Bedtime mode do those where your phone has them. Still to come: daily limits that make the pause longer past a set time (#30), and a calm home page (#32).
