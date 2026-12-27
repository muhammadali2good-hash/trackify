#!/bin/bash
set -eu
B=${B:-$ANDROID_HOME/build-tools/35.0.0}
A=${A:-$ANDROID_HOME/platforms/android-35/android.jar}
mkdir -p out/classes out/assets
cp assets/region.gz out/assets/region.bin
if [ -n "${ECJ:-}" ]; then compiler=(java -jar "$ECJ" -8 -proc:none); else compiler=(javac -source 8 -target 8); fi
"${compiler[@]}" -bootclasspath "$A:$B/core-lambda-stubs.jar" -d out/classes src/*.java
"$B/d8" --min-api 26 --lib "$A" --output out out/classes/app/trackify/local/*.class
"$B/aapt" package -f -M AndroidManifest.xml -I "$A" -S res -A out/assets -F out/base.apk
(cd out; "$B/aapt" add base.apk classes.dex)
"$B/zipalign" -f 4 out/base.apk out/aligned.apk
if [ ! -f out/debug.jks ]; then
keytool -genkeypair -keystore out/debug.jks -storepass android -keypass android -alias androiddebugkey -keyalg RSA -validity 3650 -dname CN=AndroidDebug
fi
"$B/apksigner" sign --ks out/debug.jks --ks-pass pass:android --out Trackify.apk out/aligned.apk
"$B/apksigner" verify --verbose Trackify.apk
sha256sum Trackify.apk > SHA256SUMS
