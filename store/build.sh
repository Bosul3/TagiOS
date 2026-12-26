#!/bin/bash
# Construieste Tagi Store cu uneltele din Android SDK
set -euo pipefail
cd "$(dirname "$0")"
BT=$(ls -d "$ANDROID_HOME"/build-tools/* | sort -V | tail -1)
JAR=$(ls "$ANDROID_HOME"/platforms/android-*/android.jar | sort -V | tail -1)
rm -rf out && mkdir -p out/classes out/dex
"$BT/aapt2" compile --dir res -o out/res.zip
"$BT/aapt2" link -o out/base.apk -I "$JAR" --manifest AndroidManifest.xml -A assets out/res.zip
javac -source 8 -target 8 -classpath "$JAR" -d out/classes src/com/tagi/store/*.java
"$BT/d8" --release --min-api 24 --lib "$JAR" --output out/dex $(find out/classes -name '*.class')
(cd out/dex && zip -q ../base.apk classes.dex)
"$BT/zipalign" -f 4 out/base.apk out/aligned.apk
keytool -genkeypair -keystore out/key.jks -storepass tagios123 -keypass tagios123 -alias tagi -keyalg RSA -keysize 2048 -validity 10000 -dname CN=TagiOS
"$BT/apksigner" sign --ks out/key.jks --ks-pass pass:tagios123 --out TagiStore.apk out/aligned.apk
"$BT/apksigner" verify TagiStore.apk
