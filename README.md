# Trackify

Android 8+ offline activity journal for Rawalpindi, Islamabad, Taxila, Wah and Wah Cantt. [Download the test APK](https://github.com/muhammadali2good-hash/trackify/raw/refs/heads/main/Trackify.apk) and compare its SHA-256 with [SHA256SUMS](SHA256SUMS). This APK uses a local debug certificate. The signing key stays outside version control. A different certificate cannot update an installed copy in place. Uninstalling clears local records.

## Using the app

- Open **Explore** to centre the map or search up to 60 matching OSM labels. Drag to pan, pinch or double tap to zoom. The target button returns to the selected day’s last recorded fix.
- Tap a point to name a pin or **Set start**. Tap another point and choose **Route here • Walking preview** or **Measure road distance**. Without a manual start the app asks before using the displayed day’s last saved fix and shows its timestamp. The purple line is a network estimate. Green shows the recorded trail.
- Tap **Steps** in the route banner to review section headings, section lengths and distance from the start. Tap a row to centre the map there. **Recenter** fits the preview. **Edit** lets you swap endpoints, change either point or switch modes. For a new start tap the desired location and pick **Set start**. For a new destination choose a point and mode. **Clear** removes the preview.
- Large gaps above 100 m and long detours are highlighted. A gap is the straight-line separation between the selected point and the mapped route. It says nothing about access. Distances exclude these gaps. If no route is available, tap **Options** to inspect the selected points or change destination.
- **Start tracking** opens a consent prompt. Precise location, GPS and visible notifications are required. Motion access is optional. Choose **Stop tracking** or **Stop** in the notification to end the session. Recording only starts on request and does not automatically restart after process death or reboot.
- **Insights** lists daily distances, steps and fix counts. Choose a day to view its trail. Choose today to return. **My pins** supports viewing, routing and deletion.

### Limits and privacy

The app has no internet permission or analytics. It stores unencrypted SQLite records inside Android app-private storage with Android backup disabled. Clear app storage to erase all history. GPS requests use a 10-second minimum interval. Hardware availability, permission changes and power management affect delivery. Fixes older than 15 seconds or with accuracy worse than 50 m are skipped. Distance excludes links across dates, sessions, gaps above 45 seconds or jumps above 80 m/s. GPS drift can still add distance. Local calendar days apply. Steps are deltas of the phone's cumulative step counter during recording, starting at its first event. Delayed events are assigned to their receipt day.

**Walking preview** follows a subset of OSM roads and paths and honors explicit pedestrian direction and access tags. It omits motorways, trunk roads without explicit pedestrian permission, many barriers and conditional restrictions. A missing connection stays missing. **Measure road distance** retains the older undirected road network for comparison, including some roads unsuitable for walking. It ignores direction and barriers. Neither mode gives turn-by-turn instructions or certifies legal or safe access. Local conditions, crossings, turn restrictions and unmapped gates can invalidate estimates.

Both modes project selections onto nearby segments up to 500 m away. Purple shows only the network distance between projected points. Check the two displayed offsets before relying on a result. The app can select a slightly farther segment if a nearby alternative avoids a detour. See [routing limitations and benchmarks](TESTS.md) and [OpenStreetMap contributors, ODbL 1.0](MAP.md).

## Build and test

Use JDK 17, Android SDK platform 35 and build-tools 35.0.0. Set ANDROID_HOME to an absolute SDK path. The map is bundled. The build makes a local debug key in out/ on first use.

    ./build.sh
    tests/check.sh

See [map refresh instructions](MAP.md) and [test report](TESTS.md). The optional Installed APK checks workflow runs on a disposable Android emulator. Never run its synthetic input script on a personal device.
