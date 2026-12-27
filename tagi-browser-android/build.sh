#!/bin/sh
# Ubuntu: apt-get install aapt apksigner zipalign dalvik-exchange android-sdk-platform-23 default-jdk
# Cheia de semnare nu sta in repo: KEYSTORE=cale KEYPASS=parola ./build.sh
set -e
cd "$(dirname "$0")"
: "${KEYSTORE:?Seteaza KEYSTORE (calea catre cheie)}" "${KEYPASS:?Seteaza KEYPASS (parola cheii)}"
J=/usr/lib/android-sdk/platforms/android-23/android.jar
rm -rf out; mkdir -p out/obj out/gen
aapt package -f -m -M AndroidManifest.xml -S res -I $J -J out/gen
javac --release 8 -encoding utf-8 -cp $J -d out/obj src/com/tagi/browser/*.java out/gen/com/tagi/browser/R.java
dalvik-exchange --dex --output=out/classes.dex out/obj
aapt package -f -M AndroidManifest.xml -S res -A assets -I $J -F out/u.apk
(cd out && aapt add u.apk classes.dex >/dev/null && zipalign -f -p 4 u.apk a.apk)
apksigner sign --ks "$KEYSTORE" --ks-pass "pass:$KEYPASS" --out out/TagiBrowser.apk out/a.apk
apksigner verify out/TagiBrowser.apk
