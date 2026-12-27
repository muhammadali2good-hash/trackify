# Trackify verification

### Scope

Synthetic coordinates only. The JVM checks load the real derived OpenStreetMap database. The Android test installs the signed APK, launches the exported activity and drives its visible controls on an API 33 emulator. Device data, UI screenshots and GPS fixes used in that test come from the disposable emulator.

### Reproduce

Run `tests/check.sh` with Android SDK platform 35 build tools, a JDK 17 and Python 3. The script compares the packaged database byte for byte, verifies APK SHA-256, v2/v3 signatures and alignment, inspects the launcher, backup and foreground-service settings and checks for unwanted network and background-location permissions. Then it runs the graph, GPS, steps and SQLite tests.

The synthetic graph checks count vertices and named labels within 2.5 km of five test centres. Labels include street names. For each centre the destination is 0.003 degrees northeast on both axes. Tests require a route and check its individual graph edges, plus all ordered pairs of centres. These samples do not establish complete street coverage or safe passage. Unknown locations outside the map return no route.

Time and sensor tests cover rejected inaccurate fixes, rapid repeats, day changes, gaps, impossible jumps, step baselines and a counter reset. Host SQLite tests run SQL read from the app sources and reopen the temporary database to verify daily counts, distances and named pins.

### Results for the published APK

[Regional import](https://github.com/muhammadali2good-hash/trackify/actions/runs/52074117695) and package checks passed. The downloaded GitHub APK matched the local bytes. SHA-256 is `0422ff940e2cfff38e09733e4910d08eea169db729f63d473b49e204c96a07e8`. Public source contains no signing keystore. The database has 729,956 vertices, 778,682 segments including display-only roads, and 17,544 labels. All five centre checks, ten distinct intercity pairs in both directions, GPS interval and quality tests, counter tests and host SQLite checks passed.

| Centre | Vertices within 2.5 km | Labels within 2.5 km | Test route | Grid paths | Routes over 2 km | Largest endpoint offset |
|---|---:|---:|---:|---:|---:|---:|
| Rawalpindi | 14,597 | 805 | 411 m | 25/25 | 1 | 161 m |
| Islamabad | 10,134 | 1,260 | 1,112 m | 25/25 | 2 | 247 m |
| Taxila | 9,014 | 72 | 935 m | 25/25 | 5 | 125 m |
| Wah Village | 7,481 | 39 | 604 m | 25/25 | 5 | 383 m |
| Wah Cantt | 7,104 | 76 | 1,018 m | 25/25 | 2 | 170 m |

The grid probe tries 25 starts per area at 0.006-degree spacing, each destination about 434 m northeast. All 125 produced nonzero connected paths. Fifteen exceeded 2 km, with a maximum of 6.29 km in Wah. Barriers, road topology, data gaps and endpoint selection can cause detours. No ground-truth comparison was performed. The interface shows road offsets and warns on large detours. The former Wah test at 33.810, 72.695 also improved from 35.48 km to 964 m after including eligible trunk roads.

    javac -d out/tests src/Graph.java tests/Probe.java
    java -Xmx128m -cp out/tests app.trackify.local.Probe

### Device limits

No physical device was used. Real pedometer accuracy, manufacturer-specific background restrictions, battery drain, GPS under poor reception, all-day endurance and field navigation remain unverified. No continuous service is guaranteed through a reboot, force stop, or operating-system termination.

### Installed APK result

[Android 13 emulator run 52074977295 passed](https://github.com/muhammadali2good-hash/trackify/actions/runs/52074977295). [Screenshots and test output](https://github.com/muhammadali2good-hash/trackify/tree/ee7fa2eaf186b4994107e52e21c40d9931ac1f45/evidence) are from a disposable emulator with synthetic fixes.

- Launch, consent cancellation, denied precise permission, in-app stop and notification stop passed. Three simulated GPS inputs yielded two stored fixes and 0.09 km visible after force-stop and relaunch. This confirms recording and persistence without establishing precise ten-second scheduling. The step sensor was unavailable.
- Explore, zoom button, pan, named pins, start selection and route overlays worked in each area. UI test routes were 0.41 km in Rawalpindi, 1.04 km in Islamabad, 0.34 km in Taxila, 0.30 km in Wah and 0.50 km in Wah Cantt. Pins persisted after force-stop and relaunch. These screen-selected endpoints differ from the grid checks.
- The APK has no network permission. The emulator retained its default network settings. Pinch gestures, free-text place search, pin deletion, screen-off endurance and manufacturer-specific devices were not exercised in this run.
