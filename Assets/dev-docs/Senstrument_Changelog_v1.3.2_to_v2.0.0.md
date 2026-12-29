# Senstrument 2.0.0: everything that changed since PhoneLab 1.3.2

`versionCode` 7. Still **no internet permission**, no ads and no accounts.

## ✨ Added

### Name, look and navigation
- PhoneLab is now **Senstrument**: new name, app icon, color scheme (also in the light theme) and monochrome themed icon.
- A one-time welcome dialog that explains the screens and the permissions.
- Five destinations instead of seven tabs: **Measure, Check, Record, Monitor, Device**. Settings and About moved to the toolbar; Tools opens from Measure.
- A bottom bar on phones and a side rail on wide screens, with more card columns on tablets.
- Only the screen you are on is attached, so hidden screens can't keep sensors running.
- New icons for the launcher shortcuts (record, benchmark, tools). Shortcuts pinned with 1.x still open the right screen.

### Measure
- One grid of every sensor, grouped: motion, orientation, environment, location, body, other and raw sensors. Hardware your phone doesn't have is left out instead of shown as an empty card.
- A live graph on every card; readings are redrawn together four times a second.
- Search.
- Reorder and hide cards by long press (also available by name to screen readers), and show hidden cards again.
- A full-screen view per sensor: graph with minimum, average and maximum, freeze and resume, reset, pinch to zoom and drag to scroll.
- **Barometric altitude** card, estimated from air pressure.
- A permission that was refused for good now leads to the system settings.

### Gauges
- The old textual / visual mode switch became **Show readings as gauges** in Settings. Anyone who used visual mode keeps it.
- Dials on the Measure cards and on the Device temperatures, RAM and storage, sized for wide cards and landscape.

### Tools
- **Compass** with a rotating dial, accuracy, field strength and true north (only if location was already allowed). It replaces the calibration helper, and shows the figure-eight instructions only when the sensor needs them.
- **Inclinometer**: angle of each edge and slope in percent.
- **Ruler** on screen, with calibration against a real ruler.
- **Light meter**: lux, EV100, minimum and maximum.
- **Sound spectrum**: strongest tone and level, up to 5.5 kHz.
- The screen stays on while a tool is open.

### Sound level
- Calibrate the estimate against a meter you trust (up to ±30 dB); the card shows the correction.

### Record
- Its own screen.
- Choose which sensors, one of three speeds, and a length: until stopped, 1, 5, 10, 30 or 60 minutes.
- Optionally start writing only when the phone moves.
- Add markers while recording.
- A list of saved recordings: open, rename (never overwrites another file), share, delete.
- A viewer with time axis, markers, minimum / maximum / average / RMS, magnitude, frequency spectrum, and a comparison of two recordings. Very long recordings are thinned for display, keeping the peaks.
- GPS recordings: distance, north / east offset, altitude and the route seen from above.
- Files are now named `Senstrument_Rec_…csv`.

### Device check
- Seven new tests, 18 in all: **earpiece, left and right speakers, cameras** (through your camera app, no camera permission), **charging, GPS, NFC, fingerprint or face**.
- Three tracks: **quick, full, used phone**.
- A score, a history of past runs and what changed since the previous one.
- Reports as a **picture, PDF or text**.
- The used-phone check adds specs, battery, storage speed and a benchmark to one report.
- Starting a run asks before clearing earlier results; a stopped run is kept in history.
- The full-screen color test can be operated with a screen reader.

### Monitor
- **Battery lab**: power graph, charge moved since the screen opened, average drain and time estimate, time to a chosen level while charging, and a notification when that level is reached (also with the app closed).
- Battery history grew from 24 hours to **7 days**.
- **Stress test**: all cores for 5 minutes, showing how much speed the phone keeps. Stops at 45 °C battery or 95 °C CPU.
- Battery lab and stress test keep running through screen rotation.

### Device
- **All device details** on one screen, ready to share: sensors, cameras, display modes, codecs and DRM.
- Benchmark: storage write speed, a note about heat and load, and ratings shown in the current language.

### Widgets
- **Battery** widget (level and temperature).
- **Sensor** widget for any sensor you choose; tap to read it again.
- Previews and descriptions in the widget picker.

### Support
- If the app crashed, About offers to share the report. It is stored only on your phone.
- "by Solvaris" link in About (not in the Google Play build).

## 🐞 Fixed (problems that 1.3.2 had)

### Recording
- Crash when the recording file couldn't be opened.
- Gaps while the screen was off.
- Stopping from the notification didn't offer to share the file.
- GPS coordinates lost up to a couple of metres of precision.

### Readings
- Battery current shown 1000 times too high on phones that report microamps.
- "0 charge cycles" on phones that don't know the number.
- GPS speed dropping to "--" between fixes.
- "This session" step count adding up across launches.
- Thermal cards that said N/A forever for zones the phone doesn't have.
- Better detection of temperature zones, and separate warm / hot limits for chips.
- Refresh rates listed once each.
- Compass and altitude values: whole metres, no "-0".
- One dash "—" for a missing value everywhere, including the CPU widget.

### Alerts
- Light, pressure, humidity and ambient temperature alerts never fired in the background (Android doesn't allow it). They are now checked while the app is open, and say so.
- A thermal alert repeating after Android restarted the app.

### Device check and benchmark
- A full check couldn't be stopped, and rotating the screen reset a test.
- The benchmark measured wrongly and rated almost every phone at the top. It was rebuilt, warmed up and calibrated; its history starts over.

### Interface
- Precise location permission on Android 12 and newer.
- Old colors left on screen after the system switched to dark mode.
- Numbers, units and signs in the wrong order in Hebrew and Arabic.
- The website button and the feedback button. Feedback now opens GitHub Issues.

## 🔒 Permissions and privacy
- New: **NFC** (the NFC test) and **wake lock** (recording with the screen off). Neither gives access to personal data or the network.
- Android backup now holds only your settings: recordings, exports and reports are never included.
- The privacy policy moved to https://senstrument.pages.dev/privacy and was updated.

## 🌐 Web dashboard
- New name, icons and colors.
- Expanded cards keep ten minutes of history and show lowest, average and highest.
- **Share Text Report** of every current reading.
- Microphone and location can be switched off again, and retried after a refusal.
- Fixed: negative numbers in CSV, trip distance, step detection, compass heading (also when rotated) and needle spinning the long way, speed test errors and double start, broken shared links, cancelling a share downloading anyway, "0 min" on a full battery, focus handling, high-contrast system setting, permission text that mentioned only iOS.
- Less work: sensor cards repaint ten times a second and hidden graphs aren't drawn.

## 🏠 Website
- New landing page address https://senstrument.pages.dev in 11 languages, with screenshots, a sitemap and a "not found" page.

## 🛠️ Under the hood
- One shared data path for all sensor readings.
- Emulator tests that open every screen in CI, many new unit tests, a new lint baseline.
- The Google Play build has its own application id, `com.sensolab.phonelab`; the APK here keeps `com.sensolab.devicemonitor`.
