#!/bin/bash
set -eu
cd "$(dirname "$0")"
: "${ANDROID_JAR:?}" "${TOOLS:?}" "${KEYSTORE:?}" "${PASS:?}"
mkdir -p out/classes
"$TOOLS/aapt2" compile --dir res -o out/res.zip
"$TOOLS/aapt2" link -A assets -o out/base.apk -I "$ANDROID_JAR" --manifest AndroidManifest.xml out/res.zip
java -m jdk.compiler/com.sun.tools.javac.Main -source 8 -target 8 -classpath "$ANDROID_JAR" -d out/classes *.java
"$TOOLS/d8" --lib "$ANDROID_JAR" --min-api 26 --output out out/classes/br/com/menuxdelivery/printbeta/*.class
(cd out; zip -q base.apk classes.dex)
"$TOOLS/zipalign" -f 4 out/base.apk out/aligned.apk
"$TOOLS/apksigner" sign --ks "$KEYSTORE" --ks-pass env:PASS --out out/MENUX-Print-Android-beta.apk out/aligned.apk
"$TOOLS/apksigner" verify --verbose out/MENUX-Print-Android-beta.apk
version=$(sed -n 's/.*android:versionName="\([^"]*\)".*/\1/p' AndroidManifest.xml)
code=$(sed -n 's/.*android:versionCode="\([0-9]*\)".*/\1/p' AndroidManifest.xml)
hash=$(sha256sum out/MENUX-Print-Android-beta.apk | cut -d' ' -f1)
printf '{"version":"%s","code":%s,"sha256":"%s"}\n' "$version" "$code" "$hash" >out/menux-print-android.json
