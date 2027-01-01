# NovaRedux

A free, open-source Android launcher that aims to match **Nova Launcher as it was before its 2022 sale**. No ads, no trackers, no account and no internet permission.

NovaRedux is a fork of [Supernova Launcher](https://github.com/tanujnotes/Supernova) by [Tanuj](https://github.com/tanujnotes). Supernova already covers most of Nova. NovaRedux closes the remaining gaps one feature at a time, and offers fixes back upstream where they fit.

> **Modified version.** This repository is a modified version of Supernova Launcher, licensed under the GNU Affero General Public License v3.0 or later. The NovaRedux contributors began changing it on 21 November 2026; the commit history records every change.

## Why

- For a decade, Nova Launcher was the go-to custom launcher on Android.
- Branch Metrics bought Nova in July 2022. Its last developer left in September 2025, and the open-source release he had been preparing was stopped.
- Instabridge bought Nova in January 2026 and added ads and ad trackers to the free version.

NovaRedux keeps what made Nova great and leaves out everything that came after the sale.

## What "Nova parity" means here

- **Target:** Nova 7.0.57 (December 2021), the last stable release before the sale, plus the Nova 8.0 beta of 15 July 2022.
- **Out of scope:** Branch's search and app-discovery features, and Instabridge's ads, trackers and AI assistant.
- **No paid tier:** everything that needed Nova Launcher Prime is free.
- **Offline by design:** like Supernova, NovaRedux has no internet permission. A Nova feature that needs the network only comes in if it can work through another app on the phone: weather comes from [Breezy Weather](https://github.com/breezy-weather/breezy-weather), and web suggestions from NovaRedux Connect (below).

## Status

NovaRedux is built on upstream Supernova v0.2.8 (commit `5b63c43`), with Supernova's fixes through v0.2.9 ported, and adds the Nova features in the tracker below. Its first release, v1.0.0, is on the [Releases page](https://github.com/revelationnow/NovaRedux/releases) and installs through [Obtainium](docs/OBTAINIUM.md). It isn't on F-Droid yet; [upstream Supernova is](https://f-droid.org/packages/com.supernova.launcher/).

Releases install and update through [Obtainium](https://github.com/ImranR98/Obtainium) once they're out; the badge opens it with NovaRedux's settings filled in, and [docs/OBTAINIUM.md](docs/OBTAINIUM.md) has NovaRedux Connect and how to add either by hand.

[<img src="docs/images/badge_obtainium.png" alt="Get it on Obtainium" height="60">](https://apps.obtainium.imranr.dev/redirect?r=obtainium://app/%7B%22id%22%3A%22io.github.revelationnow.novaredux%22%2C%22url%22%3A%22https%3A%2F%2Fgithub.com%2Frevelationnow%2FNovaRedux%22%2C%22author%22%3A%22revelationnow%22%2C%22name%22%3A%22NovaRedux%22%2C%22additionalSettings%22%3A%22%7B%5C%22filterReleaseTitlesByRegEx%5C%22%3A%5C%22%5ENovaRedux%20v%5C%22%7D%22%7D)

## Nova parity tracker

Every Nova feature through 7.0.58 and the pre-sale 8.0 beta, grouped the way Nova Settings grouped them. **Since** is the Nova version that added the feature, where a changelog or store listing says so; `1.x` means it was already in the 2012 listings. **Prime** marks features that needed Nova Launcher Prime.

The statuses come from reading the Supernova source, not from using it. Every ✅ still needs a side-by-side check against a phone running Nova 7.0.57.

Legend: ✅ done · 🟡 partial · ❌ missing · ❔ needs a check on a device · ⛔ won't do. Priority: **P0** defines Nova, **P1** important, **P2** nice to have.

<!-- parity:start -->

| Status | Features |
| --- | --- |
| ✅ Done | 178 |
| 🟡 Partial | 9 |
| ❌ Missing | 0 |
| ❔ Needs a check on a device | 0 |
| ⛔ Won't do | 2 |
| **Total** | **189** |

<details>
<summary><b>Home screen</b> · 23 features · ✅ 23</summary>

| Status | Feature | Since | Prime | Priority | What Nova did | Notes |
| --- | --- | --- | --- | --- | --- | --- |
| ✅ | Desktop grid, rows by columns | 1.x |  | P0 | Any grid from very small to very dense | grid_rows, grid_cols (up to 24) |
| ✅ | Subgrid positioning |  |  | P0 | Icons and widgets snap halfway between cells | subgrid; widgets resize to half a cell |
| ✅ | Icon size | 6.0 |  | P0 | Free since 6.0 (was Prime) | icon_scale |
| ✅ | Icon labels: show or hide, font, colour, shadow, two lines |  |  | P1 | Per-surface label styling | label_* prefs |
| ✅ | Width and height padding |  |  | P1 | Space between the grid and the screen edges | desktop_padding_h, desktop_padding_v |
| ✅ | Persistent search bar on the desktop | 4.1 |  | P1 | A search bar that stays on every page | Bar sits outside the pages: top, above or below the dock, or at the bottom |
| ✅ | Search bar placement: top of page, or dock above or below icons | 5.5 |  | P1 | Choose where the desktop bar sits | TOP, DOCK_ABOVE and DOCK_BELOW, plus PERSISTENT at the bottom without a dock |
| ✅ | Replace the dock search bar with any widget | 5.5 |  | P2 | Long-press the bar, then Replace | Long-press the bar: Replace picks any widget for its slot, Restore brings the bar back |
| ✅ | Page indicator style and colour | 5.0 |  | P2 | Dots, line or none, in any colour | IndicatorStyle NONE, DOTS, CIRCLE, LINE |
| ✅ | Swipe-to-drawer indicator | 5.0 |  | P2 | Arrow hinting that a swipe opens the drawer | drawer_swipe_indicator |
| ✅ | Infinite scroll | 1.x |  | P1 | Last page wraps to the first | infinite_scroll |
| ✅ | Scroll effects: Simple, Cube, Card stack | 1.x |  | P1 | Free page transitions | ScrollEffect enum |
| ✅ | More scroll effects: Tablet, Revolving door, Flip, Flip vertical, In and out, Accordion, Glass, Zoom fade, Throw, Wipe | 1.x | Prime | P2 | Prime page transitions | All present in ScrollEffect |
| ✅ | Wallpaper scrolling modes | 1.x |  | P2 | On, off, reverse; early builds also static-only and delayed | On, off and reverse, the values Nova 7 stores (wallpaper_scrolling; the Nova importer reads them); the early builds' static-only and delayed modes aren't offered |
| ✅ | Lock layout | 7.0.15 |  | P1 | Stops accidental moves and removals | desktop_locked |
| ✅ | Overlap when placing |  |  | P1 | Icons and widgets may overlap | overlap_when_placing, widget_overlap |
| ✅ | Top and bottom shadow |  |  | P2 | Shade behind the status bar and dock | show_scrims |
| ✅ | Add new apps to the home screen |  |  | P2 | New installs placed automatically | auto_add_apps |
| ✅ | Default page; Home returns to it |  |  | P1 | Home button jumps to the chosen page | home_return_to_default_page |
| ✅ | Desktop previews: add, remove, reorder, set default page |  |  | P1 | Page overview for editing | Page drag and default-page controls |
| ✅ | Screen rotation |  |  | P1 | Portrait, landscape or auto-rotate | HomeOrientation. With Auto-rotate, Rotate in place (#20) keeps the window upright and turns the items where they are instead, as Smart Launcher does |
| ✅ | Tablet and foldable layouts | 8.0 beta |  | P1 | 8.0 beta moved to the Android 12L launcher base | Checked on tablet (2560x1600) and foldable (2208x1840) emulators: home, drawer (11 and 7 columns), search and settings fit the width, the drawer opens by swipe and by tap, and the accessibility audit is clean. DeviceProfile.isWide, WideScreen |
| ✅ | Edge-to-edge display support | 7.0.37 |  | P2 | Layouts that respect curved and edge displays | Lays out behind the system bars with insets. Checked on the emulator with a tall cutout in landscape (home, the dock beside the search bar, the drawer) and curved (waterfall) edges in portrait: the chrome stays clear, the wallpaper runs edge to edge |

</details>

<details>
<summary><b>Widgets</b> · 5 features · ✅ 5</summary>

| Status | Feature | Since | Prime | Priority | What Nova did | Notes |
| --- | --- | --- | --- | --- | --- | --- |
| ✅ | Resize any widget |  |  | P0 | Including widgets that don't declare resizing | Resize from any edge; check non-resizable widgets |
| ✅ | Widget padding |  |  | P1 | Per-widget padding from the long-press menu | widget_padding |
| ✅ | Widget corner radius | 7.0.39 |  | P2 | Custom corner radius for widgets | widget_corner_radius |
| ✅ | Widget long-press menu: remove, padding, resize, app info | 7.0.11 |  | P2 | App info target added in 7.0.11 | Resize, Padding, Bring to front, Send to back, Remove, App info and Widget settings |
| ✅ | Desktop gestures work on top of widgets | 7.0.41 | Prime | P2 | Two-finger gestures over widgets | Home gestures over any widget; a second finger takes the stream from a widget, a list widget included, for two-finger swipes, pinches and rotations |

</details>

<details>
<summary><b>Dock</b> · 14 features · ✅ 14</summary>

| Status | Feature | Since | Prime | Priority | What Nova did | Notes |
| --- | --- | --- | --- | --- | --- | --- |
| ✅ | Dock on or off | 1.x |  | P0 | Dock toggle | dock_enabled |
| ✅ | Dock pages | 1.x |  | P0 | One to five swipeable dock pages | dock_pages, up to 5 |
| ✅ | Icons per dock page | 1.x |  | P0 | Up to 7 per page in Nova | dock_count, 3 to 12 |
| ✅ | Dock icon layout |  |  | P1 | Icon size and labels set separately | dock_icon_scale, dock_labels, dock_match_desktop |
| ✅ | Dock infinite scroll |  |  | P2 | Dock pages wrap around | dock_infinite_scroll |
| ✅ | Dock width and height padding |  |  | P2 | Space around dock icons | dock_padding_h, dock_padding_v |
| ✅ | Dock as overlay |  |  | P2 | Dock drawn over the page | dock_overlay |
| ✅ | Close the overlay dock after launching an app |  |  | P2 | Needs dock as overlay | dock_auto_close |
| ✅ | Remember the dock page |  |  | P2 | Return to the last dock page used | dock_remember_position |
| ✅ | Dock background shapes: rectangle, rounded, arc, platform |  |  | P2 | Four shapes | Rectangle (rounded by the radius), Arc and Platform; the Nova importer maps all four |
| ✅ | Dock background colour and transparency |  |  | P2 | Tint presets or any colour | dock_bg_opacity and colours |
| ✅ | Dock background image |  |  | P2 | From the gallery, dock theme apps or an icon pack | From the gallery or an icon pack's pictures, in the dock's shape and opacity, kept in backups |
| ✅ | Dock background behind the navigation bar | 5.0 |  | P2 | Background extends under the nav bar | dock_bg_behind_nav |
| ✅ | Dock swipe actions | 1.x | Prime | P1 | A swipe on a dock icon runs a second action | Icon swipe actions; check on the dock |

</details>

<details>
<summary><b>App drawer</b> · 27 features · ✅ 27</summary>

| Status | Feature | Since | Prime | Priority | What Nova did | Notes |
| --- | --- | --- | --- | --- | --- | --- |
| ✅ | Drawer style: horizontal pages, vertical grid, list | 1.x |  | P0 | Horizontal style returned in 7.0.10 | DrawerStyle; the pages have page dots below them (a line past half the width's worth); the list's names a few sizes above the grid's labels, with room under drawer tabs |
| ✅ | Drawer grid, separate from the desktop |  |  | P0 | Its own rows and columns | drawer_columns, drawer_rows |
| ✅ | Landscape drawer grid |  |  | P2 | Separate grid in landscape | Drawer settings: Landscape columns and rows, 0 scales the portrait grid as before |
| ✅ | Drawer icon layout; match the desktop | 6.0 |  | P1 | Icon size and labels, or follow the desktop | drawer_icon_scale, drawer_match_desktop |
| ✅ | Card or immersive background | 5.0 |  | P1 | A card panel, or a full-screen drawer | A card panel (inset 8dp, rounded, its own colour) or edge to edge, with colour and opacity |
| ✅ | Background colour and transparency | 1.x |  | P1 | Any colour, any transparency | drawer_bg_color, drawer_bg_opacity |
| ✅ | Swipe up to open the drawer | 5.0 |  | P0 | Pixel-style swipe from the desktop | Gesture |
| ✅ | Open animation: circle reveal, slide up, zoom, fade | 2014 beta |  | P2 | Drawer transition choice | Slide up, Zoom, Fade and Circle (a reveal from the bottom middle) |
| ✅ | Drawer scroll effects in paged mode | 1.x |  | P2 | Same effects as the desktop | drawer_page_effect |
| ✅ | Fast scroller and scroll accent colour | 4.2 beta |  | P2 | Letter scrubber along the edge | drawer_fast_scroller, drawer_scrubber_color |
| ✅ | Frequently used apps row | 4.2 beta |  | P2 | Most-used apps at the top | drawer_frequent_row. The recently opened apps a grid row to a page: a sideways swipe turns to older ones (RecentAppsPager, #19) |
| ✅ | Search bar in the drawer | 4.2 beta |  | P1 | Persistent bar at the top of the drawer | Drawer bar. The drawer opens without the keyboard, as Nova's did; Show keyboard when opened is an option, off by default |
| ✅ | Drawer search bar styled like the desktop bar | 6.0 |  | P2 | Same style options as the desktop bar | Radius, filled or outline, glass, hint, top or bottom, opacity, shadow, colour from Styles and the same buttons as the home bar |
| ✅ | Search and tab bars at the bottom | 7.0 beta |  | P1 | Easier reach on tall phones | DrawerTabBar TOP, BOTTOM |
| ✅ | Pull to search | 7.0.11 |  | P2 | Pull down in the drawer to search | drawer_pull_to_search |
| ✅ | Tab bar on or off, and its style |  |  | P1 | Tab styles such as colour blocks or small tabs | DrawerTabStyle; styles differ from Nova |
| ✅ | Scrolling tab bar and tab menu action icons | 7.0.10 |  | P2 | Many tabs scroll; icons in the tab menu | Scrollable TabLayout; every tab-menu row has an icon |
| ✅ | Custom tabs (drawer groups) |  | Prime | P0 | Unlimited custom tabs | drawer_groups |
| ✅ | Apps only in their tab, or also in All apps |  | Prime | P1 | Per-tab choice | drawer_isolate_tabs |
| ✅ | Category tabs | 7.0 beta | Prime | P2 | Tabs sorted by app category | A tab or folder can take its apps from a category (Apps from a category, on its page) and keeps up as apps install and go; a Smart Folder turned into a tab keeps updating |
| ✅ | Folders in the drawer |  | Prime | P0 | Drawer folders, inside tabs too | Nested drawer folders. A-Z as Nova shows them, imported ones too, or in the order dragged on the Drawer groups page; Sort A-Z there puts them back |
| ✅ | Hide apps | 1.x | Prime | P0 | Hidden without uninstalling | hidden_apps |
| ✅ | Hide from the long-press menu | 7.0.10 | Prime | P2 | One-tap hide | PopupExtraRow HIDE |
| ✅ | Work-profile apps in their own tab | 7.0.39 |  | P1 | Separate work tab | drawer_work_tab |
| ✅ | Recent and new or updated apps | 5.0 |  | P2 | Frequent, Recent and New/Updated tabs in the search view | Recent, Frequent and New tabs above the empty search window's row of apps; the last tab picked is kept. The row, and the suggested shortcuts above it, can each be turned off (search_show_apps_row, search_suggested_shortcuts) |
| ✅ | Drawer greys out behind a windowed folder | 7.0.37 |  | P2 | Content fades to grayscale | The drawer fades to grey behind a windowed folder opened in it (Grey out the drawer behind, on by default) |
| ✅ | Widget drawer |  |  | P1 | Browse and place widgets | WidgetPickerSheet |

</details>

<details>
<summary><b>Search</b> · 14 features · ✅ 13 · ⛔ 1</summary>

| Status | Feature | Since | Prime | Priority | What Nova did | Notes |
| --- | --- | --- | --- | --- | --- | --- |
| ✅ | App search | 2014 beta |  | P0 | Instant search over installed apps | Search package, 54 unit tests |
| ✅ | Web search with a choice of provider | 6.0 |  | P1 | Google, DuckDuckGo and others | Ten engines and a custom address; suggestions while typing come through NovaRedux Connect (see Web suggestions) |
| ✅ | Web suggestions while typing | 7.0.37 |  | P2 | Autocomplete, e.g. with DuckDuckGo | Through NovaRedux Connect (connect/), the companion app that alone has internet access: the chosen engine's suggestions from the second letter, off by default; a weekly workflow checks every engine |
| ✅ | Play Store search from results |  |  | P2 | Jump to a Play Store search | SearchChip PLAY_STORE |
| ✅ | Calculator |  |  | P2 | Sums answered in the search box | search_calculator |
| ✅ | Contacts in search | 5.4 |  | P2 | Arrived with the Sesame integration | search_contacts |
| ✅ | App shortcuts in search | 5.4 |  | P2 | Shortcuts in the results | search_shortcuts |
| ✅ | Search bar style: shape, colour, logo, content | 4.3 |  | P1 | Bar style, colour and logo style choices; pill (5.0) and round (5.21) bars | Radius, opacity, outline, shadow, glass, hint, logo (magnifier, none or the browser's icon) and buttons, colour from Styles. The search window's bar has its own corners, opacity, glass and outline, the home bar's until set |
| ✅ | Voice and Assistant buttons in the bar | 6.0 |  | P2 | Assistant launch from the search widget | VOICE and ASSISTANT buttons, beside DATE, PLAY_STORE and SETTINGS |
| ✅ | Weather in the search bar | 7.0.54 |  | P2 | Was a Labs option before 7.0.54 | A Weather button on the home bar, read from Breezy Weather's content provider with a permission the user grants; NovaRedux stays offline |
| ✅ | Search apps from the desktop Google bar | 6.0 |  | P2 | The bar opens Nova search | Tapping the bar opens the drawer with its search ready |
| ✅ | Search window: windowed or immersive | 7.0 beta |  | P2 | More search window options | SearchWindowMode; the window's bar has a look of its own, and its "Search" text can go (search_window_hint) |
| ✅ | Search in Nova Settings | 6.0 |  | P1 | Find any setting by name | Settings search |
| ⛔ | Sesame deep shortcuts | 5.4 |  | Skip | Proprietary; now owned by Branch | Out of scope |

</details>

<details>
<summary><b>Folders</b> · 11 features · ✅ 11</summary>

| Status | Feature | Since | Prime | Priority | What Nova did | Notes |
| --- | --- | --- | --- | --- | --- | --- |
| ✅ | Folder preview: grid, fan, stack, line, radial | 7.0 beta |  | P1 | Radial arrived in Nova 7 | FolderPreviewStyle |
| ✅ | Folder icon shapes match the icon shapes | 6.0 |  | P1 | Round, squircle and the rest | folder_icon_shape |
| ✅ | Folder icon colour |  |  | P2 | Background colour of the folder icon | folder_bg_color, folder_plate_color |
| ✅ | Replace the folder icon | 1.x |  | P2 | Any icon or image | setFolderIcon |
| ✅ | Windowed or immersive folders | 6.0 |  | P1 | Two window styles | FolderMode WINDOW, IMMERSIVE |
| ✅ | Folder window colour and transparency |  |  | P2 | Window background | folder colour prefs |
| ✅ | Bottom-aligned immersive folders | 8.0 beta |  | P2 | Align bottom option | Align to the bottom, for full-screen folders |
| ✅ | Scroll vertically or horizontally; vertical paging | 6.0 |  | P2 | Paginated vertical scrolling came in 7 | FolderScroll |
| ✅ | Folder grid and icon layout |  |  | P2 | Columns, icon size, labels | folder_columns, folder_icon_scale |
| ✅ | Folder open transition |  |  | P2 | Zoom or circle | Zoom out of the folder's icon, or Circle (Folder animation) |
| ✅ | Swipe to open (tap opens the first app) |  | Prime | P1 | Hidden folders | setFolderSwipeToOpen |

</details>

<details>
<summary><b>Look and feel</b> · 24 features · ✅ 24</summary>

| Status | Feature | Since | Prime | Priority | What Nova did | Notes |
| --- | --- | --- | --- | --- | --- | --- |
| ✅ | Icon packs | 1.x |  | P0 | Thousands of third-party icon themes | icon_pack; packs are found by the actions and categories Nova, ADW, Apex, GO, Lawnchair and others ask for, and Nova's Apply intent is taken |
| ✅ | Edit an icon: pack icon or image, custom label |  |  | P0 | Per-icon edits | AppEditSheet |
| ✅ | Adaptive icon shapes | 5.5 |  | P1 | System, round, squircle and more | IconShape |
| ✅ | Custom icon shape | 6.0 |  | P2 | Draw your own shape | IconShape CUSTOM |
| ✅ | Flower, pebble, vessel, pentagon, hexagon, heptagon, octagon shapes | 7.0.4 |  | P2 | Android 11 shapes plus polygons | All in IconShape |
| ✅ | Reshape legacy icons | 5.5 |  | P1 | Only adaptive icons, or force all | ReshapeLegacy OFF, AUTO, ON |
| ✅ | Normalize icon size | 4.1 |  | P2 | Even out icon sizes | icon_normalize |
| ✅ | Reshape themed icons, toggle per icon | 7.0.39 |  | P2 | Per-icon reshape switch | themed_icons, reshape_legacy; themed_icons_normalize draws every app's shipped glyph at one size |
| ✅ | Adaptive icon animations |  |  | P2 | Animated adaptive icons | While dragged, an app's adaptive icon parts its layers under its shape on a spring, after Launcher3; an icon from a pack, themed, glass or picked is carried as its picture |
| ✅ | Bypass system icon theme |  |  | P2 | Labs: skip OEM icon frames | Labs: Bypass system icon theme shows each app's own icon without the OEM frame |
| ✅ | Night mode: off, always, auto by sunrise, set times | 4.3 |  | P1 | Schedules for the dark theme | ThemeMode, theme_schedule_* |
| ✅ | Night mode follows the system dark theme | 6.2.2 |  | P1 | Android 10 dark theme | ThemeMode SYSTEM |
| ✅ | Night mode per element: search bar, drawer, folders | 4.3 |  | P2 | Pick what turns dark | Night mode can leave the home search bar, the drawer, folders, or menus and cards in day colours (Style tab) |
| ✅ | Night mode shades: dark, darker, darkest | 6.1.x |  | P2 | Three dark colours | Night shade: Dark, Darker or Black (for OLED screens), on the theme's own surfaces |
| ✅ | Accent colour with full colour picker | 1.x |  | P1 | Launcher accent colour | accent_color |
| ✅ | Colours for labels, folders, badges, tabs, backgrounds |  |  | P1 | Colour controls | Any surface colour |
| ✅ | Material You colours | 8.0 beta |  | P1 | Colours from the wallpaper | palette_source, palette_seed |
| ✅ | App open animation | 6.0 |  | P2 | Includes the Android Pie style | LaunchAnimation |
| ✅ | Animation speed |  |  | P2 | Relaxed or fast | AnimationSpeed RELAXED, FAST, SYSTEM |
| ✅ | Popup menu style | 5.5 |  | P2 | Android 8.1 block style or pills | PopupMenuStyle |
| ✅ | Status bar: show or hide, transparent, dark icons |  |  | P2 | Notification bar options | hide_status_bar, transparent_status, dark_status_icons |
| ✅ | Haptic toggle for the notification swipe | 7.0 beta |  | P2 | Turn off the buzz on swipe-down | swipe_down_haptic |
| ✅ | Save APK in the long-press menu | 7.0 beta |  | P2 | Export an app's APK | PopupExtraRow SAVE_APK |
| ✅ | Shortcut and work badges toggle in Edit icon | 7.0.41 |  | P2 | Hide the small badges on an icon | Edit icon: Work badge switch for work apps; placed shortcuts carry no app badge in NovaRedux |

</details>

<details>
<summary><b>Notification badges</b> · 7 features · ✅ 6 · ⛔ 1</summary>

| Status | Feature | Since | Prime | Priority | What Nova did | Notes |
| --- | --- | --- | --- | --- | --- | --- |
| ✅ | Badge type: dynamic, dots, numeric dots, none | 5.1 |  | P1 | Dynamic 5.1, dots 5.21, numeric dots 6.1 | BadgeStyle DOTS, NUMERIC, DYNAMIC |
| ✅ | Numeric dots | 6.1 | Prime | P1 | Counts tied to the notifications | BadgeStyle NUMERIC |
| ✅ | Badge position and size | 5.21 |  | P2 | Corner and size | badge_position, badge_scale |
| ✅ | Badge colours |  |  | P2 | Badge and text colour | badge_color, badge_text_color |
| ✅ | Notifications in the long-press menu | 5.5 |  | P1 | Oreo-style notification popup | popup_notifications |
| ✅ | Dynamic badges on folders show the app's icon | 5.1 |  | P2 | A small app icon on the folder | A folder's Dynamic badge shows the icon of the member app with the newest notification, on its colour; Dots and Numeric sum the counts |
| ⛔ | TeslaUnread unread counts | 1.x | Prime | Skip | Legacy plugin, pulled from the Play Store in 2019 | Replaced by notification access |

</details>

<details>
<summary><b>Gestures</b> · 15 features · ✅ 15</summary>

| Status | Feature | Since | Prime | Priority | What Nova did | Notes |
| --- | --- | --- | --- | --- | --- | --- |
| ✅ | Swipe up and down | 1.x | Prime | P0 | Desktop gestures | Gesture SWIPE_UP, SWIPE_DOWN |
| ✅ | Pinch in and out | 1.x | Prime | P1 | Desktop gestures | PINCH_IN, PINCH_OUT |
| ✅ | Double tap |  | Prime | P1 | Often used to lock the screen | DOUBLE_TAP |
| ✅ | Double tap and swipe up or down | 5.0 | Prime | P2 | Double-tap-swipe gestures | DOUBLE_TAP_SWIPE_UP, DOUBLE_TAP_SWIPE_DOWN |
| ✅ | Two-finger swipe up and down | 1.x | Prime | P2 | Two-finger gestures | TWO_FINGER_SWIPE_UP, TWO_FINGER_SWIPE_DOWN |
| ✅ | Two-finger rotate |  | Prime | P2 | Clockwise and counter-clockwise | TWO_FINGER_ROTATE_CW, TWO_FINGER_ROTATE_CCW |
| ✅ | Swipe left and right | 8.0 beta | Prime | P2 | New desktop gestures | SWIPE_LEFT, SWIPE_RIGHT |
| ✅ | Home button action |  |  | P1 | What Home does on the home screen | home_button_action |
| ✅ | Gesture targets: Nova actions, apps, shortcuts |  |  | P0 | Three tabs of targets | GestureAction |
| ✅ | Nova Actions | 4.2 beta |  | P0 | Drawer, notifications, quick settings, recents, lock, search, voice, default page, settings, toggle dock or status bar, previews | GestureAction enum |
| ✅ | Lock screen through device admin or accessibility | 4.2 beta |  | P1 | Screen-off action | LockMethod ACCESSIBILITY, DEVICE_ADMIN |
| ✅ | Lock screen through root |  |  | P2 | Root screen-off method | Lock method Root: the power key pressed through su; a phone without root is told so |
| ✅ | Timeout screen-lock method | 5.0 |  | P2 | Blacks the screen and shortens the timeout | Lock method Timeout: a black screen and a short screen timeout (needs Modify system settings), restored when the screen goes off |
| ✅ | Icon swipe up action | 1.x | Prime | P0 | Second action on any icon or folder | swipeAction |
| ✅ | Icon swipe down action | 7.0 beta | Prime | P1 | Third action, different from swipe up | swipeActionDown |

</details>

<details>
<summary><b>Shortcuts</b> · 3 features · ✅ 3</summary>

| Status | Feature | Since | Prime | Priority | What Nova did | Notes |
| --- | --- | --- | --- | --- | --- | --- |
| ✅ | App shortcuts on long-press | 5.0 |  | P0 | Android 7.1 launcher shortcuts | Popup shortcuts |
| ✅ | Activities picker |  |  | P1 | Launch any app activity | ActivitiesPickerSheet |
| ✅ | Nova Actions as desktop shortcuts |  |  | P2 | Place an action on the home screen | ActionShortcut |

</details>

<details>
<summary><b>Integrations</b> · 2 features · ✅ 2</summary>

| Status | Feature | Since | Prime | Priority | What Nova did | Notes |
| --- | --- | --- | --- | --- | --- | --- |
| ✅ | Google Discover page |  |  | P2 | Needs the Nova Google Companion app | Feed > Page: another app's page over the home screen, through the launcher overlay protocol. The Google app's Discover comes through a bridge app (AIDL Bridge, Lawnfeed), as Nova's came through its Google Companion; test builds reach it directly (seen on the CI emulator) |
| ✅ | Discover theme: light, dark, follow night mode | 6.1 |  | P2 | Dark Discover cards | Feed > Page theme: follow night mode, light or dark, sent to the page with the home window; the Google app's Discover follows it (seen dark on the CI emulator) |

</details>

<details>
<summary><b>Backup and setup</b> · 4 features · ✅ 4</summary>

| Status | Feature | Since | Prime | Priority | What Nova did | Notes |
| --- | --- | --- | --- | --- | --- | --- |
| ✅ | Backup and restore | 1.x |  | P0 | Layout and settings in one file | exportBackup, importBackup |
| ✅ | Quick start | 5.0 |  | P2 | Pick theme, drawer and dock style in one place | Onboarding wizard |
| ✅ | Import from other launchers |  |  | P1 | Start from your current home screen | Lawnchair and other launchers built on Launcher3 (their favorites table), and Smart Launcher (its own layout tables: drawer categories become tabs, drawer folders folders in them, the App page button the drawer action), checked against a real Smart Launcher backup. BackupLayouts, DrawerGroupTables |
| ✅ | Reset to defaults |  |  | P2 | Start over | resetToDefaults |

</details>

<details>
<summary><b>Labs</b> · 4 features · ✅ 4</summary>

| Status | Feature | Since | Prime | Priority | What Nova did | Notes |
| --- | --- | --- | --- | --- | --- | --- |
| ✅ | Hidden Labs menu |  |  | P2 | Held volume-down in Nova Settings | labs_enabled |
| ✅ | Big grid sizes |  |  | P2 | Lifts the grid caps | labs_big_grid |
| ✅ | Permissions list |  |  | P2 | Review the launcher's permissions | LabsPermission |
| ✅ | Debug tools: clear icon cache, send device info |  |  | P2 | Troubleshooting | Clear icon cache in Labs; About's version row copies the device details, and Report an issue fills them in |

</details>

<details>
<summary><b>Beyond Nova</b> · 29 features · ✅ 23 · 🟡 6</summary>

| Status | Feature | Since | Prime | Priority | What Nova did | Notes |
| --- | --- | --- | --- | --- | --- | --- |
| ✅ | Import a Nova backup |  |  | P0 | Bring a whole Nova setup across | favorites table, drawer groups (from appgroups, or the layout rows Nova 8 keeps them in), and drawer folders put on the home screen |
| ✅ | Import Nova's other settings |  |  | P1 | Look, gestures, badges and the rest | Grids, dock, drawer, folders, search bars, gestures, home button, scroll effects, night mode and more, from Nova's preferences file (NovaSettings) |
| ✅ | At a Glance via Smartspacer |  |  | P1 | Common add-on for Nova users | Smartspacer's own At a Glance widget, hosted like any widget, as Nova hosted Google's; its client SDK isn't needed |
| ✅ | Private space (Android 15+) |  |  | P1 | Private apps in their own container | ACCESS_HIDDEN_PROFILES |
| ✅ | Feed page with cards |  |  | P2 | Calendar, media, contacts and widget cards | Feed package |
| ✅ | Automatic backups and recovery |  |  | P2 | Restored if the store breaks | writeAutoBackup, StoreRecovery |
| ✅ | Bring to front, send to back |  |  | P2 | Stacking order for overlaps | restackItem |
| ✅ | Fine widget placement |  |  | P2 | Nova's subgrid stopped at half cells | Widgets move and resize in sixteenths of a cell, pulled onto whole and half cells nearby (FinePlacement); off by default, under Home screen > Editing. Another launcher's widgets placed between half cells come in that way |
| ✅ | Lock on hidden apps |  |  | P1 | Smart Launcher locks its hidden apps with a PIN or fingerprint | #4. Hidden apps can ask for the phone's fingerprint, face or screen lock before they show (HiddenAppsLock, DeviceAuth); off by default, under App drawer > Hidden apps. On an Android 15 emulator (FeatureTour) it asked for the PIN before the list showed; not yet tried on a phone |
| ✅ | Gesture actions: screenshot, power menu, split screen, torch |  |  | P2 | Kvaesitso and phone makers' own gestures have them | #5. Four more actions for gestures, icon swipes and action icons; the first three go through the accessibility service, the torch through the camera (Torch). Android 12L dropped the split-screen action, so from there it isn't offered and one already set opens Recents. On an Android 15 emulator a double tap opened the power menu, took a screenshot and turned the torch on and off; not yet tried on a phone |
| ✅ | A font file for icon labels |  |  | P2 | Lawnchair takes OTF and TTF files; Nova kept to the system font | #6. Label font > Font file… copies an OTF or TTF file in and checks it loads (FontFiles). Seen on an Android 15 emulator (FeatureTour) |
| ✅ | Calendar events in search |  |  | P2 | Kvaesitso searches the phone's calendar events | #7. Search finds events by title or place, 30 days back to a year ahead, with calendar access (CalendarSearchProvider); off by default. Seen on an Android 15 emulator (FeatureTour) |
| ✅ | Unit conversion in search |  |  | P2 | Kvaesitso's unit converter | #8. Volume, speed, area, energy and pressure joined the calculator's length, weight and temperature (UnitTable). Seen on an Android 15 emulator (FeatureTour) |
| ✅ | Actions on typed numbers and addresses in search |  |  | P2 | Smart Launcher's quick actions in search | #9. A typed phone number, web address or email gets Call, Message, Open, Email and Add contact rows (TypedText); off by default. Seen on an Android 15 emulator (FeatureTour) |
| ✅ | Widget stacks |  |  | P1 | One UI, Niagara, Action Launcher and Smart Launcher | #10. A widget's menu adds another widget to its stack; a sideways swipe turns it (WidgetStacks, WidgetStackView), claimed past the touch slop, before the page pager's paging slop. On an Android 15 emulator the glance widget stacked on a clock widget and a swipe turned it without changing the page. Anoop, on his phone (19 Dec): an up or down scroll on a stack brought up a list of widgets that wouldn't close. It was edit mode's widget sheet, dragged up because the stack had blocked and then unblocked its parents' intercepts mid-stream; reproduced on the emulator (FeatureTour stack-swipe) and fixed, and the sheet now drags only in edit mode |
| ✅ | Blur behind the drawer and folders |  |  | P2 | Smart Launcher's blurred surfaces | #11. Android 12 and up: the wallpaper blurs as the drawer or a folder opens, with a strength slider (WallpaperBlur); off by default. It shows through a drawer that isn't fully opaque. Seen on an Android 15 emulator; not yet tried on a phone |
| ✅ | App pairs |  |  | P2 | Android 15's app pairs; the Splitz app | #12. An app's menu pairs it with another; the icon opens both in split screen, the first app in the upper or left half (AppPairs). From Android 12L through a screen of its own that opens the second app beside itself and then the first in its place (AppPairActivity), as 12L dropped the split-screen action and the launcher can no longer split the screen from the background; below 12L through the accessibility service (AppPairLauncher). On an Android 15 emulator Settings + Clock opened side by side with accessibility off; not yet tried on a phone |
| ✅ | A built-in glance widget |  |  | P2 | Lawnchair's At a Glance | #13. NovaRedux's own widget: the date, the next event and alarm, and Breezy Weather's weather (GlanceWidget). On an Android 15 emulator it showed the date and the next calendar event; not yet tried on a phone |
| ✅ | A widget behind an icon swipe |  |  | P2 | Action Launcher's Shutters | #14. Show a widget, among an icon's swipe actions: one of the app's widgets by the icon over the dimmed home screen (ShutterWidgets, WidgetPanel). On an Android 15 emulator a swipe up opened the glance widget and Back closed it; not yet tried on a phone |
| ✅ | Notification text on home screen icons |  |  | P2 | Niagara shows messages on its home screen | #15. Picked apps show their newest notification in place of their name, under Notification badges (NotificationLabels). On an Android 15 emulator the label read the message and went back to the name when it was cleared; not yet tried on a phone |
| ✅ | Notification summary |  |  | P2 | Niagara's notification summary | #16. Picked apps' notifications wait for set hours through Android's own snooze, under Notification badges (SummaryRules, NotificationSummary); off by default. On an Android 15 emulator a held app's notification stayed out of the shade beside another app's; not yet tried on a phone |
| ✅ | Screen time card on the feed |  |  | P2 | Microsoft Launcher's screen time | #17. A ready-made feed card: today's screen time, the top three apps and the unlocks, with usage access (ScreenTime, ScreenTimeCardSource). On an Android 15 emulator it asked for usage access, then showed the day as soon as access was on; not yet tried on a phone |
| ✅ | Rotate in place |  |  | P2 | Smart Launcher's Rotate on place | #20. Under Screen orientation when it is Auto-rotate (or Default on a tablet), off by default: the window stays upright and, as the phone turns on its side, each icon, folder and widget on the home screen and in the dock and each tile in the app drawer turns upright where it is; a widget is laid out on its cells' width and height swapped (RotateInPlace, WorkspaceCanvas.turn). Nothing turns while the phone's auto-rotate is off. On an Android 15 emulator, with the phone held on its side through a test hook, the home screen's icons and widget and the drawer's tiles turned and turned back; not yet tried on a phone |
| 🟡 | E-ink mode |  |  | P2 | The plain look of inkOS and the e-paper launchers | #26, #27. In Settings, Modes, off by default; the first run offers it once on a device from an e-paper maker (Onyx Boox, Mudita, Bigme, Meebook, Boyue). While it is on it holds the settings that smear or dither on e-paper (animations, scroll and page effects, see-through surfaces, blur and shadows, the wallpaper's motion) and gives them back when it goes off (ModeLayer, EinkMode). The drawer in pages, or its own scrolling style with Scrolling drawer. Black on white, or White on black, through a grey high-contrast filter (ModeWindows), with themed icons, and the labels, page indicator, clock, buttons and glance widget in black or white; Keep the wallpaper keeps it behind them. For color e-paper, Show color leaves out the filter and the themed icons, and Allow animations gives back the user's own motion, each by itself. A Toggle E-ink mode action for gestures and the home screen. A Refresh screen action flashes black then white to clear ghosting, and can run by itself on coming home from an app or after the drawer or a folder closes (EinkRefresh, #28); with Volume keys turn pages, the volume and page keys turn home's and the drawer's pages (EinkKeys). docs/EINK.md. Not yet tried on an e-paper device |
| 🟡 | Calm mode |  |  | P2 | The quiet, text-first home of Olauncher and inkOS; Android's Focus and Bedtime modes | #29, #33, #34, #36, #37. In Settings, Modes, off by default: no badges or notification text on icons, no frequent or suggested apps in the drawer and search, no web suggestions, no feed, and a list drawer, held over the user's settings and given back when it goes off (CalmMode). Options: a grey screen (the whole phone with Android's own greyscale on Android 15+ with Do Not Disturb access, or, for power users, through color correction's Grayscale on any Android, Samsung's included, with Modes > Advanced's switch on and WRITE_SECURE_SETTINGS granted over adb), names without icons in the drawer (a column of larger names where the icons would start; on each page with E-ink mode on), and only chosen apps: the rest hidden from home, the dock, folders, the drawer and search, NovaRedux's own Settings always kept. Schedules (days, a start and an end, several) turn it on by themselves; turned off in a scheduled stretch it stays off until the stretch ends. A Toggle Calm mode action and a Quick Settings tile. With E-ink mode on too, calm decides what shows and e-ink how it draws. A pause before apps marked as distracting, opened from NovaRedux: the app's name, today's opens and a countdown (3 to 30 s), then Open or Not now, and a few minutes' grace after (CalmPause, #30); their notifications held for Notification summary's hours, and a half-minute wait to turn it off, as options. docs/CALM.md. Daily limits are still to come (#30), and a calm home page (#32); not yet used for a week on a phone |
| 🟡 | Easy mode |  |  | P2 | Samsung's Easy mode and the big-icon senior launchers | #38. In Settings, Modes, off by default: icons on home, in the dock, drawer and folders a third bigger, labels at their largest (18 sp) and allowed two lines everywhere, the biggest outlined badges, page dots that stay, a drawer four across, a solid drawer; a plain white screen with black labels (or White on black), or the wallpaper kept with shadowed labels; the home screen locked unless that option is off (EasyMode). The home grid stays, so nothing moves or goes missing. Held over the user's settings and given back when it goes off. Checked on the API 35 emulator (FeatureTour easy); not yet on a phone. Later: bigger text in Settings and menus. |
| 🟡 | Color blind mode |  |  | P2 | Android's Color correction, for the launcher | #39. In Settings, Modes, off by default: a daltonization filter over everything NovaRedux draws, Red-green (deuteranomaly, the default), Green-red (protanomaly) or Blue-yellow (tritanomaly), the three Android's own Color correction has (ColorBlindMode, Daltonize). For power users, with Modes > Advanced's switch and WRITE_SECURE_SETTINGS granted over adb, Android's Color correction is set to the same filter while it is on and put back after (ColorCorrection). Grey (Calm mode's Grey screen, E-ink mode) goes over it. Checked on the API 35 emulator (FeatureTour color-blind); not yet on a phone. |
| 🟡 | Minimal mode |  |  | P2 | Niagara Launcher's list home | #40. In Settings, Modes, off by default: home becomes a clock (the time over the date, on from the start) and a stack of up to four widgets, a sideways swipe apart, above the favorites, with every app A-Z by name a swipe up or a touch on the letters away (every app at once while there are no favorites), and up to eight recent apps under the favorites where wanted, and no drawer (ui/minimal/MinimalHome, MinimalMode). Niagara's wave alphabet down the right edge: a finger swells the letters near it into a wave and the list jumps to the letter under it, a tick at each (WaveAlphabetView, WaveMath); a magnifier above the letters opens NovaRedux's search. A tap on the time opens the alarms, on the date the calendar; a hold on the clock adds a widget or hides it (Clock on the Customize page brings it back). A tap opens an app, a hold opens the drawer's app menu, with Add to favorites and a favorite's Move up and Move down; a hold on a widget moves it along the stack, removes it or adds another (bound as feed cards are, imported only if this phone has them). Customize Minimal mode: the wallpaper, a color, a gradient or a photo behind it, with dimming; colors for the names, clock and letters, automatic until picked, or the wallpaper's; text size, font, icon size, clock style and widget height. The home pages stay, hidden; the dock, home search bar, page dots and feed are held off; home gestures don't run while it shows. Checked on the API 35 emulator (FeatureTour minimal, minimal-wave, minimal-search, minimal-look, minimal-widgets, minimal-favorites, minimal-recents); not yet on a phone. |
| 🟡 | Tile mode |  |  | P2 | Windows Phone's Start screen and its launcher clones | #41. In Settings, Modes, off by default: home becomes a scrolling grid of flat tiles made from the home screen's items in order (pages, then the dock; no widgets), small, medium or wide from a tile's hold, packed four squares across first-fit (ui/tile/TileHome, TileGrid); each in the accent colour or, with App colors, its icon's own, darkened; a tap does what the home icon does, More is the home icon's menu; Live tiles (off by default) show a wide tile's newest notification. A swipe left is every app A-Z. The home pages stay, hidden; the dock, home search bar, page dots and feed are held off. Checked on the API 35 emulator (FeatureTour tiles); not yet on a phone. |

</details>

<details>
<summary><b>Project</b> · 7 features · ✅ 4 · 🟡 3</summary>

| Status | Feature | Since | Prime | Priority | What Nova did | Notes |
| --- | --- | --- | --- | --- | --- | --- |
| ✅ | CI on every pull request |  |  | P0 | Lint, detekt, unit tests and a debug APK | GitHub Actions workflow in #2; passing |
| ✅ | Own app ID, name and icon |  |  | P0 | Installs beside Supernova; no Nova branding | io.github.revelationnow.novaredux, named NovaRedux, with its own icon (a grid of apps with one gone nova), store icon and store screenshots |
| 🟡 | Release signing and F-Droid listing |  |  | P1 | Reproducible builds like upstream | Release workflow signs and publishes tagged builds; F-Droid metadata and docs/RELEASING.md ready. The signing key (repository secrets) and the fdroiddata merge request are the owner's |
| 🟡 | Translations |  |  | P1 | Nova shipped 74 languages | Machine-translated into Spanish, Brazilian Portuguese, French, German, Hindi and Russian as a start, corrections welcome; per-app language settings, partial translations allowed and checked, tools/i18n and docs/TRANSLATING.md |
| ✅ | TalkBack support |  |  | P1 | Accessible custom views | No accessibility lint findings; the Screens workflow's audit (-e a11y true) finds every clickable view named on phone, tablet and foldable. A pass with TalkBack on a device is still worth doing |
| 🟡 | Split LauncherActivity |  |  | P1 | Move UI state into controllers | About 3,480 lines (from 5,470). Their own classes now: the dock's chrome, margins and geometry (DockChrome, ChromeMargins, DockGeometry); the item menus (WorkspaceItemMenus, DrawerItemMenus, built from ItemMenuKit), Edit sheets and the swipe picker (ItemEdits), removals and their Undo bars (ItemRemoval), folder cards (FolderCards) and icon swipes (IconSwipes), reached through ItemSurfaces. Still in it: touch routing (about 400 lines), launching (200), and the search and feed setup (260) |
| ✅ | Give the layout its own store |  |  | P2 | Layout saves stop rewriting settings | The layout has its own store (novaredux_layout), moved over from the settings store on the first read; layout edits and setting changes no longer rewrite each other |

</details>

<!-- parity:end -->

The tracker is generated. To change a row, edit [`docs/parity/nova-parity.csv`](docs/parity/nova-parity.csv), then run:

```sh
python3 tools/parity_readme.py
```

## NovaRedux Connect

[`connect/`](connect) is a small, optional companion app, and the only part of NovaRedux with internet access. NovaRedux asks it, through a content provider that answers NovaRedux alone, for what its search engine suggests while a search is typed; it sends nothing else and stores nothing. Without it, NovaRedux works the same, minus web suggestions. [PRIVACY.md](PRIVACY.md) says exactly what it sends.

## Security

[SECURITY.md](SECURITY.md) says how to report a security problem privately, how to check that an APK was built from this repository, and what each app can and can't do.

## Building

You need JDK 17 or newer and the Android SDK with the compile SDK the project uses (37).

```sh
./gradlew :app:assembleDebug :connect:assembleDebug
```

The debug APKs land in `app/build/outputs/apk/debug/` and `connect/build/outputs/apk/debug/`. NovaRedux's debug build installs beside its release build, because it uses a `.debug` application ID suffix. Connect has one ID for both builds, and answers a NovaRedux signed with the same key as itself: a debug Connect answers a debug NovaRedux built on the same computer.

Gradle checks every plugin and library it fetches against [`gradle/verification-metadata.xml`](gradle/verification-metadata.xml). After adding or updating a dependency, run the Supply chain workflow (Actions tab) and commit the file it prints. Releases (signing, tags, F-Droid) are described in [docs/RELEASING.md](docs/RELEASING.md).

## Contributing

- Pick a ❌ or 🟡 row and open an issue before starting anything large.
- Translate NovaRedux into your language: [docs/TRANSLATING.md](docs/TRANSLATING.md).
- Have Nova 7.0.57 on a spare phone? Check ✅ rows side by side and correct their status.
- Keep the offline design: no internet permission in NovaRedux, no analytics. What truly needs the network goes through another app (Connect, or an app the user already has).
- If a change would suit Supernova too, offer it upstream as well. Supernova's own changes come over with [`tools/upstream_names.py`](tools/upstream_names.py), which renames them as NovaRedux names things ([docs/NAMES.md](docs/NAMES.md)).

## Credits and licence

- [Supernova Launcher](https://github.com/tanujnotes/Supernova) by Tanuj is the upstream project, licensed AGPL-3.0-or-later.
- NovaRedux's changes use the same licence; see [LICENSE](LICENSE).
- NovaRedux is not affiliated with Nova Launcher, TeslaCoil Software, Branch Metrics or Instabridge. Nova Launcher is a trademark of its owner.

## Sources for the tracker

- Release notes on APKMirror for Nova [5.0](https://apkmirror.com/apk/teslacoil-software/nova-launcher/nova-launcher-5-0-release), [6.0](https://www.apkmirror.com/apk/teslacoil-software/nova-launcher/nova-launcher-6-0-release/), [6.2.2](https://apkmirror.com/apk/teslacoil-software/nova-launcher/nova-launcher-6-2-2-release/nova-launcher-6-2-2-android-apk-download), [7.0.4](https://www.apkmirror.com/apk/teslacoil-software/nova-launcher/nova-launcher-7-0-4-release/nova-launcher-7-0-4-android-apk-download/), [7.0.10](https://apkmirror.com/apk/teslacoil-software/nova-launcher/nova-launcher-7-0-10-release), [7.0.11](https://apkmirror.com/apk/teslacoil-software/nova-launcher/nova-launcher-7-0-11-release), [7.0.15](https://www.apkmirror.com/apk/teslacoil-software/nova-launcher/nova-launcher-7-0-15-release/nova-launcher-7-0-15-android-apk-download/), [7.0.37](https://apkmirror.com/apk/teslacoil-software/nova-launcher/nova-launcher-7-0-37-release/nova-launcher-7-0-37-android-apk-download), [7.0.39](https://apkmirror.com/apk/teslacoil-software/nova-launcher/nova-launcher-7-0-39-release/nova-launcher-7-0-39-android-apk-download), [7.0.41](https://www.apkmirror.com/apk/teslacoil-software/nova-launcher/nova-launcher-7-0-41-release/), [7.0.54](https://apkmirror.com/apk/teslacoil-software/nova-launcher/nova-launcher-7-0-54-release/nova-launcher-7-0-54-android-apk-download), [7.0.58](https://apkmirror.com/apk/teslacoil-software/nova-launcher/nova-launcher-7-0-58-release) and the [8.0 beta](https://www.apkmirror.com/apk/teslacoil-software/nova-launcher/nova-launcher-8-0-release/)
- Nova's own [6.1 release page](https://novalauncher.com/versions/6-1) and its [beta changelog](https://novalauncher.com/beta/long/)
- Coverage of [4.2 beta](https://www.droid-life.com/2015/12/02/nova-launcher-beta-update-adds-gestures-for-double-tap-to-lock-google-now-more/), [4.3 night mode](https://www.androidauthority.com/nova-launcher-4-3-beta2-night-mode-683797), [5.0 beta](https://www.droid-life.com/?p=191465), [5.1 dynamic badges](https://www.notebookcheck.net/Nova-Launcher-beta-gets-Dynamic-Badges-feature.208744.0.html), [5.21 dots](https://9to5google.com/?p=179573), [5.4 Sesame](https://www.phonearena.com/news/Nova-Launcher-getting-Sesame-Shortcuts-integration-in-latest-update_id96387), [5.5](https://phandroid.com/2017/11/22/nova-launcher-adaptive-icons/), [6.0 beta](https://www.androidpolice.com/2018/08/07/nova-launcher-v6-0-beta-adds-search-settings-many-customization-options-apk-download/), [6.1 numeric dots](https://www.xda-developers.com/nova-launcher-stable-update-6dot1/), [night mode shades](https://droid-life.com/2019/06/17/nova-launcher-night-mode/amp) and the [Nova 7 beta](https://www.androidcentral.com/nova-launcher-7-completely-rewritten-heres-whats-new)
- Feature guides: [the dock](https://androidguys.com/featured/get-nova-launcher-customizing-dockcontest-included/), [Labs](https://android.gadgethacks.com/how-to/nova-launcher-101-unlock-hidden-labs-menu-for-experimental-features-0181743), [gestures](https://android.gadgethacks.com/how-to/nova-launcher-101-set-up-home-screen-gestures-0179904), [settings walkthrough](https://www.digitaltrends.com/phones/how-to-use-nova-launcher/), [Prime versus free](https://www.guidingtech.com/nova-launcher-prime-vs-nova-launcher/) and an [early Prime review](http://www.pnevroq.com/2012/06/review-nova-launcher-prime.html)
- Early store listings: [2012 Play listing](https://phandroid.com/2012/02/23/nova-launcher-officially-out-of-beta-comes-to-the-android-market-in-free-or-paid-version/) and [feature list](https://www.merlot.org/merlot/viewMaterial.htm?id=824720)
