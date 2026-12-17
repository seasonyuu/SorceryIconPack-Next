#!/usr/bin/env bash
# Use a disposable emulator. The serial must be supplied explicitly.
set -euo pipefail
[[ ${1:-} == emulator-* ]] || { echo 'Pass an emulator serial'; exit 1; }
device() { adb -s "$1" "${@:2}"; }
serial=$1
sdk=${ANDROID_HOME:?Set ANDROID_HOME}
bt=$sdk/build-tools/35.0.0
jar=$sdk/platforms/android-35/android.jar
dir=$(mktemp -d)
trap 'rm -rf "$dir"' EXIT
javac --release 8 -cp "$jar" -d "$dir" tools/probe/Probe.java
"$bt/d8" --lib "$jar" --min-api 21 --output "$dir" "$dir/local/sorc/probe/Probe.class"
"$bt/aapt2" link -I "$jar" --manifest tools/probe/AndroidManifest.xml -o "$dir/probe.apk"
(cd "$dir" && zip -q probe.apk classes.dex)
key="$HOME/.android/debug.keystore"
if [[ ! -f "$key" ]]; then
    key="$dir/probe.p12"
    keytool -genkeypair -keystore "$key" -storepass android -keypass android -keyalg RSA -alias probe -dname "CN=Test" -validity 2
fi
"$bt/apksigner" sign --ks "$key" --ks-pass pass:android "$dir/probe.apk"
device "$serial" install -r "$dir/probe.apk"
run=$(date +%s)-$$
device "$serial" shell am start -S -W -n local.sorc.probe/.Probe --es run "$run"
# Open All before locating the known test icon, regardless of the current release.
tap_label() {
    local tap x y
    for _ in {1..5}; do
        device "$serial" shell uiautomator dump /data/local/tmp/next-picker.xml >/dev/null || continue
        tap=$(device "$serial" exec-out cat /data/local/tmp/next-picker.xml | python3 -c '
import re,sys,xml.etree.ElementTree as et
for node in et.fromstring(sys.stdin.read()).iter("node"):
    if node.get("content-desc") in sys.argv[1:] and node.get("clickable") == "true":
        x,y,r,b = map(int,re.findall(r"\d+",node.get("bounds")))
        print((x+r)//2,(y+b)//2)
        break' "$@")
        [[ -n "$tap" ]] && break
    done
    [[ -n "${tap:-}" ]]
    read -r x y <<< "$tap"
    device "$serial" shell input tap "$x" "$y"
}
tap_label All 全部
tap_label A10086
sleep 1
device "$serial" logcat -d -s SorceryProbe:I | tail -1 | grep -F "$run PASS android.resource://io.github.seasonyuu.sorceryiconpack/"
