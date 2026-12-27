# Trackify

Android 8+ offline activity journal for Rawalpindi, Islamabad, Taxila, Wah and Wah Cantt. [Download the test APK](https://github.com/muhammadali2good-hash/trackify/raw/refs/heads/main/Trackify.apk) and compare its SHA-256 with [SHA256SUMS](SHA256SUMS). This APK uses a local debug certificate. The signing key stays outside version control. A different certificate cannot update an installed copy in place. Uninstalling clears local records.

## Using the app

- Open **Explore** to centre the map or search up to 60 matching OSM labels. Drag to pan, pinch or double tap to zoom. The target button returns to the selected day’s last recorded fix.
- Tap a point to name a pin or **Set start**. Tap another point and choose **Route here**. With no manual start the app uses the last fix for the displayed day. Tap the route banner to clear. The purple line is a network estimate. Green shows the recorded trail.
- **Start tracking** opens a consent prompt. Precise location, GPS and visible notifications are required. Motion access is optional. Choose **Stop tracking** or **Stop** in the notification to end the session. Recording only starts on request and does not automatically restart after process death or reboot.
- **Insights** lists daily distances, steps and fix counts. Choose a day to view its trail. Choose today to return. **My pins** supports viewing, routing and deletion.

### Limits and privacy

The app has no internet permission or analytics. It stores unencrypted SQLite records inside Android app-private storage with Android backup disabled. Clear app storage to erase all history. GPS requests use a 10-second minimum interval. Hardware availability, permission changes and power management affect delivery. Fixes older than 15 seconds or with accuracy worse than 50 m are skipped. Distance excludes links across dates, sessions, gaps above 45 seconds or jumps above 80 m/s. GPS drift can still add distance. Local calendar days apply. Steps are deltas of the phone's cumulative step counter during recording, starting at its first event. Delayed events are assigned to their receipt day.

Routing uses shortest undirected distance along a subset of mapped roads and paths. Endpoints snap to vertices of the largest connected network within 500 m. Unmapped gaps to those vertices are excluded from totals. The estimate mixes road types and ignores one-way rules, barriers, turn restrictions, traffic, crossing safety and some access rules. It is unsuitable for driving or pedestrian navigation. Check local access, especially near restricted areas. Coverage depends on [OpenStreetMap contributors, ODbL 1.0](MAP.md).

## Build and test

Use JDK 17, Android SDK platform 35 and build-tools 35.0.0. Set ANDROID_HOME to an absolute SDK path. The map is bundled. The build makes a local debug key in out/ on first use.

    ./build.sh
    sha256sum -c SHA256SUMS
    unzip -p Trackify.apk assets/region.bin | cmp - assets/region.gz
    mkdir -p out/tests
    javac -d out/tests src/Graph.java src/Stats.java tests/Verify.java
    java -Xmx128m -cp out/tests app.trackify.local.Verify
    python3 tests/storage.py

See [map refresh instructions](MAP.md) and [test report](TESTS.md). The optional Installed APK checks workflow runs on a disposable Android emulator. Never run its synthetic input script on a personal device.
