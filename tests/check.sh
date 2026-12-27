#!/bin/bash
set -euo pipefail
mkdir -p out
B=${B:-$ANDROID_HOME/build-tools/35.0.0}
sha256sum -c SHA256SUMS
unzip -p Trackify.apk assets/region.bin | cmp - assets/region.gz
"$B/apksigner" verify --verbose Trackify.apk
"$B/zipalign" -c 4 Trackify.apk
"$B/aapt" dump badging Trackify.apk > out/manifest.txt
grep "launchable-activity: name='app.trackify.local.Main'" out/manifest.txt
if grep -Eq 'INTERNET|ACCESS_BACKGROUND_LOCATION' out/manifest.txt; then exit 1; fi
"$B/aapt" dump xmltree Trackify.apk AndroidManifest.xml > out/tree.txt
grep 'allowBackup.*0x0$' out/tree.txt
grep 'foregroundServiceType.*0x8$' out/tree.txt
mkdir -p out/tests
if [ -n "${ECJ:-}" ]; then compiler=(java -jar "$ECJ" -17 -proc:none); else compiler=(javac); fi
"${compiler[@]}" -d out/tests src/Graph.java src/Preview.java src/Stats.java tests/Verify.java tests/Walking.java tests/Probe.java tests/Diagnosis.java
java -Xmx128m -cp out/tests app.trackify.local.Verify
python3 tests/storage.py
PYTHONPATH=. python3 tests/permissions.py
java -cp out/tests app.trackify.local.Walking
java -Xmx128m -cp out/tests app.trackify.local.Probe
java -Xmx128m -cp out/tests app.trackify.local.Diagnosis > out/diagnosis.csv
cmp tests/diagnosis.csv out/diagnosis.csv
