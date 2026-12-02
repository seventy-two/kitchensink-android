# kitchensink for Android

A native dashboard for a [kitchensink](https://github.com/seventy-two/kitchensink) server on phones, tablets and Android
TV: every monitor as a live panel, recent events alongside, and a
notification for each new event. It's Kotlin and Jetpack Compose, one APK
for all three.

- Draws whatever blocks a monitor sends (stats, tables, lists, checklists,
  text) and its summary (tiles, or chips underlined in their tone's
  colour, with the forecast's weather icons and chance-of-rain chart; a
  `lead` chip as plain text on one line; chips that send a `spark` (the
  watchlist) as plain blocks with a price line under them, dotted on
  through pre-market or after-hours trading, any `tag` small after the
  value), so new monitors appear without client changes. A chip with a
  `url` opens it when tapped. A stat marked `bar` is drawn as a bar
  filled to its `level`, in panels and summary tiles (in a tile, one line:
  label, bar, value, leaving out its detail); a summary of nothing but bars
  shares the line between them. A stats block marked `chips` is a grid of
  chips (the open watchlist's charts), with buttons to switch between its
  `views` (Today, 1W, 1M). A `subtitleHover` subtitle (Windows shows
  it on hover) is left out of the compact rows. A monitor that sends only
  a summary (no blocks) stays a row and never opens. The drawing follows
  the Windows client's.
- **Compact layout** (phones, tablets on their side, TVs): each monitor is
  one row of its summary, and full panels open beneath their rows, in panel
  order, as long as they fit the screen whole; one that doesn't stays a row.
  An open panel is always its full size, never cut short to fit: tap a row
  to open or close it yourself, and the column scrolls if it runs past the
  screen. Tall, wide screens (from about 840 x 900 dp)
  show every full panel in columns instead; there, a panel's chevron folds
  it to its summary row (tap the row to open it again), remembered and
  carried over to the compact layout.
- **Ultra compact** (settings → Layout): the compact layout at any screen
  size, the rows closer together, with every closed panel cut to one slim
  line: summaries as label and value pairs (chips underlined in their
  tone's colour, a small price line after the value when they have one),
  what doesn't fit counted as "+n", no subtitles, a short table's first row
  only, without headings or details, and smaller buttons. An open panel is
  always the full one, headings and all. Long-press a panel's row (or an
  open panel's chevron) to choose Compact or Ultra compact for that panel
  alone. A stat's `brief`, when the server sends one, replaces its value
  on these lines (Food names the day only up to tomorrow).
- **Order by what's new** (settings, on by default): a panel the server
  says matters now (a game on, an appointment soon) or that had an event
  in the last two hours rises to the top; one with neither an event nor a
  change to its summary for 12 hours sinks to the bottom, fades and doesn't
  open by itself (tap it to). A panel the server marks `calm` (Reddit,
  whose hot posts always turn over) doesn't count summary changes: it stays
  at the bottom unless it matters now or had an event in the last 12
  hours. Each keeps the set order among its own. When each monitor last
  had something new is kept in `news.json`, as on Windows.
- **Portrait and landscape**: from 720 dp wide, Recent is a column beside
  the panels; narrower, the panels and Recent are two pages, swiped between,
  with a dot on Recent's tab for anything new.
- **TV mode** (on by itself on Android TV, or on in settings for a tablet
  on the wall): stays on, full screen, with room for overscan on a TV, and
  on a TV everything a fifth smaller than Android TV's own size, so a big
  screen fits more. A
  remote's D-pad moves between rows, buttons and events, outlined in the
  accent colour, and select opens or closes a panel.
- **Notifications** for new events while the dashboard isn't on screen,
  filtered by priority, a burst becoming one. Each stays until the
  dashboard is opened: a later one never replaces it. High-priority events use
  their own channel, which can sound and pop up. To get them as things
  happen, the app can stay connected in the background (a foreground
  service with a silent, minimised notification); it restarts after the
  phone does. Settings has a button to stop Android putting it to sleep to
  save battery.
- **Home screen widget**: each monitor's summary in panel order, as chips
  or tiles like the compact rows, drawn as the app draws them: chips
  underlined in their tone's colour, watchlist chips with their price
  lines and tags, a lead chip as plain text, bars for stats marked bar, and
  the rows the app shows as ultra compact as slim lines with a "+n" for what
  doesn't fit. A widget can't draw lines or measure text, so price lines
  and bars are small bitmaps tinted with the theme's colours (they still
  follow the launcher's day and night), underlines are thin boxes, and a
  slim line's widths are guessed from its text. It scrolls when there are
  more rows than fit,
  in the app's theme. The app redraws it whenever the dashboard changes, so
  it's live while the background connection is on; otherwise it shows the
  last it heard, with how long ago. It leaves out private figures while
  they're hidden in the app. Tapping it opens the app.
- **Lights widget** ("kitchensink lights" in the widget picker): just the
  lights, as the app's lights card has them: one group a line, a room's own
  light at the head of its numbered ones (Hallway | 1 | 2), with bulbs lit
  in each light's colour (a warm white without one). The room's button
  takes the spare width and its numbered lights are narrow. Tap a light to
  switch it: it shows at once and the monitor is sent the same toggle the
  app sends, with the server's next update putting it right if it didn't
  take. Tap a light's bulb for its brightness and colour, in the same
  controls as the app's (a widget can't take a long press). The lines share the widget's height, from a comfortable tap on a
  phone to big buttons on a tablet, scrolling past that. It follows the
  app's theme and is redrawn whenever the dashboard changes.
- Checklists (the `todo` monitor) can be ticked, added to and deleted from;
  a tick shows at once, ahead of the server's update.
- Table cells with an `action` (Food's used-up cross, Big box's ignore,
  Reverb's reject) are a cross button; tapped, it sends the action and the
  row hides at once, ahead of the server's update.
- Checklist items with a `slider` or `colour` get a slider on a line of
  their own, sent when let go, and a round swatch that opens the presets
  and a colour wheel. A `switch` block (the `lights` monitor) draws each item as a
  slim row, flat on the panel: its title, its slider as a thin line (click or drag along it,
  sent when let go), a round colour swatch opening presets and a colour
  wheel, and an on/off switch. Tapping elsewhere on the row toggles it;
  a warning subtitle (e.g. unavailable) shows before the swatch. A `buttons` block (the lights'
  summary block, shown when the panel is short) is a row of small buttons,
  each with a bulb lit in the light's colour (a warm white without one)
  while on; tapping one turns it on or off, and a long press opens its
  tile (brightness and colour) in a dialog. Lights named alike but
  for a number at the end (Hallway 1, Hallway 2) are one joined button,
  the rest of the group named only by number, and a group wraps whole. The
  server's row for the whole room ("Hallway", switching them together)
  heads the group: Hallway | 1 | 2.
- Where Recent is a column (from 720 dp wide), the lights live at its foot
  as a small card that's always there, one group a line, the card's full
  width, as on Windows. On a phone's pages they're a panel like the rest.
- Keeps the event stream open, reconnects with backoff, and catches up on
  events missed while offline.
- The eye in the header, there when a monitor sends private figures, hides
  or shows them.
- Events leave Recent once past their `until` (or a temporary event's
  `expires`), checked each minute; ones already past when they arrive,
  e.g. replayed history, never show or notify.
- Swipe a Recent card away, or tap its ×, to clear it; the × by the heading
  clears them all. Cleared events stay cleared after a restart.
- **OLED care** and the **cat**, as on Windows: shift, true black, dim when
  idle (after ten minutes without a touch or key press), swap sides, and a
  black cat asleep above Recent, who wakes now and then to wash, scratch,
  slow-blink at you, pounce, drink from a bowl of milk or hunt a toy mouse.
- The moon in the header dims the screen at once, whatever happens, until
  it's tapped again (remembered), as on Windows.
- **Retro** theme, as on Windows: after the Weather Channel's 90s
  WeatherStar screens, with a blue sky fading to purple, bevelled panels,
  bold shadowed lettering, yellow headings, an amber rule under the title
  and a clock (with the date where there's room).
- Panel order is set in settings, with up and down buttons.
- Light, dark, retro or the system's theme. Settings live in the app's private
  storage; the token is encrypted with a key in the Android Keystore.

## Setting up

Enter the server's address (e.g. `https://example.com/kitchensink`) and
token in settings. On a TV, the Google TV app on a phone can type or paste
into the box, or with adb:

```sh
adb shell am start -n io.github.seventytwo.kitchensink/.MainActivity --es url https://example.com/kitchensink --es token …
```

That only works before it's set up, so another app can't repoint it.

## The lights app

A second, smaller app from the same source (the `lights` flavor, package
`io.github.seventytwo.kitchensink.lights`, called "lights" on the home
screen): nothing but the server's lights monitor, full screen. Each room
is a card, its own row (switching them all) above its numbered lights,
with lights in no room together on a card between; an "Everything" row at
the top switches, dims and colours every light at once (the monitor's
`all`). The rows are the dashboard's own: tap to switch, drag the line
for brightness, tap the swatch for presets and the colour wheel. Settings
are just the server, token and theme. It has no background service,
notifications or widgets, and lets go of the stream 15 seconds after it's
left. It installs beside the dashboard and is set up the same way,
including `--es url/token` on
`io.github.seventytwo.kitchensink.lights/io.github.seventytwo.kitchensink.lights.LightsActivity`.

## Building

Needs JDK 21 and the Android SDK (platform 37, build tools 37), with
`sdk.dir` in `local.properties` or `ANDROID_HOME` set.

```sh
./gradlew testFullDebugUnitTest testLightsDebugUnitTest assembleFullRelease assembleLightsRelease
```

The release APKs are in `app/build/outputs/apk/full/release/` (the
dashboard) and `app/build/outputs/apk/lights/release/` (the lights app).
Both are signed with
the key named by the `ks.keystore`, `ks.storePassword`, `ks.keyAlias` and
`ks.keyPassword` Gradle properties (put them in `~/.gradle/gradle.properties`,
not here), or the debug key without them. Keep using the same key, or
Android won't install an update over the last.

The tests cover the model, layout decisions, chips, the widget's data, the
SSE parser and the stream client (against a mock server). Screenshot tests
draw the dashboard from a made-up sample with Robolectric at phone, tablet
and TV sizes, and both widgets at a few home screen sizes and themes; to
look at them:

```sh
./gradlew testFullDebugUnitTest testLightsDebugUnitTest -Proborazzi.test.record=true   # then see app/build/screenshots/
```

## Layout

| File | What it does |
| --- | --- |
| `model/Model.kt` | snapshots and events parsed from JSON, private figures |
| `model/Dashboard.kt` | the dashboard's state built from the stream, clearing events |
| `model/Layout.kt` | panel order, which panels open in the compact layout, OLED care |
| `model/Chips.kt` | how summary chips share a row |
| `net/Sse.kt`, `net/StreamClient.kt` | server-sent events, and the client that keeps the stream open |
| `Hub.kt` | the app's state: settings, the stream, refreshes, ticks, notifications |
| `data/Config.kt` | settings and the encrypted token |
| `notify/Notifier.kt`, `service/LiveService.kt` | notifications, and staying connected in the background |
| `widget/WidgetData.kt`, `widget/DashboardWidget.kt` | what the home screen widget shows, saved for it, and the widget itself (Glance) |
| `widget/LightsData.kt`, `widget/LightsWidget.kt` | the lights widget's data, the widget, and its tap that switches a light |
| `widget/WidgetDraw.kt` | the widgets' price lines and bars, as bitmaps to tint |
| `ui/` | the screens: panels, blocks, summaries, Recent, settings |
| `draw/` | the weather icons and the cat, drawn from shapes |

## Licence

MIT
