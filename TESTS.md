# Trackify verification

### Scope

Synthetic coordinates only. The JVM checks load the real derived OpenStreetMap database. The Android test installs the signed APK, launches the exported activity and drives its visible controls on an API 33 emulator. Device data, UI screenshots and GPS fixes used in that test come from the disposable emulator.

### Reproduce

Run `tests/check.sh` with Android SDK platform 35 build tools, a JDK 17 and Python 3. The script compares the packaged database byte for byte, verifies APK SHA-256, v2/v3 signatures and alignment, inspects the launcher, backup and foreground-service settings and checks for unwanted network and background-location permissions. Then it runs the graph, GPS, steps and SQLite tests.

The synthetic graph checks count vertices and named labels within 2.5 km of five test centres. Labels include street names. For each centre the destination is 0.003 degrees northeast on both axes. Tests require a route and check its individual graph edges, plus all ordered pairs of centres. These samples do not establish complete street coverage or safe passage. Unknown locations outside the map return no route.

Time and sensor tests cover rejected inaccurate fixes, rapid repeats, day changes, gaps, impossible jumps, step baselines and a counter reset. Host SQLite tests run SQL read from the app sources and reopen the temporary database to verify daily counts, distances and named pins.
