# E-ink mode

E-ink mode makes NovaRedux suit an e-paper screen: an Onyx Boox, a Mudita Kompakt, a Bigme or Hisense e-ink phone, or any Android device with an e-paper panel. It is off until you turn it on, in **Settings › Modes**. On a device from an e-paper maker, the first run offers it once.

It has not been tried on an e-paper device yet. If you have one, a report of how it looks and behaves is very welcome ([new issue](https://github.com/revelationnow/NovaRedux/issues/new/choose)).

## What it changes

E-paper draws every frame of motion as a partial update that smears, dithers blur and soft shadows into grey noise, and shows the mess behind anything see-through. While E-ink mode is on, NovaRedux:

- turns off animations, scroll and page effects, and wallpaper scrolling and zoom
- shows the app drawer as pages, turned one at a time with a swipe sideways, instead of a scrolling list; dots below the pages show which page is open. **Scrolling drawer** keeps your own drawer style instead: smoother on a phone's screen, but scrolling can smear on e-paper
- turns off blur, see-through surfaces, glass, scrims and shadows
- uses themed (one-colour) icons and a light theme, or a dark one with **White on black**
- draws every screen through a grey, high-contrast filter
- shows a plain white (or black) screen in place of the wallpaper, unless you turn on **Keep the wallpaper**
- draws the labels, the page indicator, the status bar icons and the At a glance widget in black (or white)

Those settings show greyed in Settings, marked "Set by E-ink mode". E-ink mode never changes them: it lays its values over yours while it is on, so turning it off brings back everything as it was, and a backup holds your own settings, not the mode's.

## Color screens and animations

Two options under E-ink mode's switch, both off at first, are for color e-paper (Kaleido and the like) and for panels quick enough for motion. Each works without the other.

- **Show color** draws icons and screens in their own colors, without the themed icons and the grey, high-contrast filter. The plain screen, its black (or white) labels and the rest stay. Calm mode's Grey screen, if it is on, still turns NovaRedux grey.
- **Allow animations** brings back your own animation settings: animations, scroll and page effects, the page indicator's hiding, and the wallpaper's motion. If you turned animations off yourself, they stay off. The drawer still turns in pages unless **Scrolling drawer** is on.

## Refreshing the screen

E-paper keeps faint traces of what it showed before (ghosting). A screen of black and then of white makes the panel redraw every dot.

- **Refresh screen** is an action for any gesture, the home button or a home screen icon. It works with or without E-ink mode.
- **Refresh on coming home** flashes the screen when you come back to home from an app.
- **Refresh after closing** flashes it when the app drawer or a folder closes.

The refresh is generic: NovaRedux doesn't call any maker's own refresh, so it works the same on every panel. Boox devices also have their own refresh controls (a refresh button and per-app display settings); they work alongside it.

## Turning pages with keys

With **Volume keys turn pages** on, volume down (or an e-reader's page-forward button) turns to the next page of the home screen, or of the app drawer while it is open, and volume up (or page-back) goes back. With a folder or search open the volume keys change the volume as usual, and so they do in other apps.

## Toggle E-ink mode

**Toggle E-ink mode** is an action too, so a gesture or a home screen icon can switch it on and off, for a device you use both ways.

## Devices

- **Mudita Kompakt.** Its own launcher takes Home back. Owners report keeping another launcher by turning Mudita's off over ADB: `adb shell pm disable-user --user 0 com.mudita.launcher` (undo with `adb shell pm enable com.mudita.launcher`).
- **Onyx Boox.** NovaRedux doesn't use Onyx's own screen API, which is a hidden one shipped from Onyx's servers; the generic refresh above stands in for it.
