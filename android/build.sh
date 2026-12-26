#!/bin/bash
# Baut die APK. Benoetigt: aapt apksigner zipalign dalvik-exchange libandroid-23-java, JDK
set -e; cd "$(dirname "$0")"; J=/usr/lib/android-sdk/platforms/android-23/android.jar
mkdir -p assets; cp ../app/index.html assets/; python3 -c "import json;print(json.load(open(\"../app/version.json\"))[\"version\"])" > assets/version.txt
rm -rf out; mkdir -p out/c
javac -nowarn -source 8 -target 8 -bootclasspath $J -d out/c $(find src -name '*.java') 2>&1 | grep -E 'error' && exit 1 || true
dalvik-exchange --dex --min-sdk-version=24 --output=out/classes.dex out/c
aapt package -f -M AndroidManifest.xml -S res -A assets -I $J -F out/u.apk
(cd out && aapt add u.apk classes.dex >/dev/null)
zipalign -f 4 out/u.apk out/a.apk
[ -f key.jks ] || { echo "key.jks fehlt: aus Stadt-Projekt.zip nach android/ legen"; exit 1; }
apksigner sign --ks key.jks --ks-pass pass:zeitalter --min-sdk-version 24 --out ../Stadt-der-Zeitalter.apk out/a.apk
