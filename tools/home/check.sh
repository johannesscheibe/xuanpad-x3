#!/bin/bash
set -euo pipefail

root="$(cd "$(dirname "$0")/../.." && pwd)"
tools="${ANDROID_BUILD_TOOLS:-$root/local/toolchain/android-14}"
apk="$root/build/home/X3-Home.apk"
manifest=$("$tools/aapt" dump xmltree "$apk" AndroidManifest.xml)
components=$(awk '$1 == "E:" && $2 ~ /^(activity|activity-alias|receiver|service|provider|uses-permission.*)$/ {print $2}' <<< "$manifest")
if [[ "$components" != activity ]]; then
  echo "Expected a single activity with no permissions or background components." >&2
  exit 1
fi
categories=$(awk -F'"' '/android:name.*="android.intent.category\./ {print $2}' <<< "$manifest" | LC_ALL=C sort)
if [[ "$categories" != $'android.intent.category.LAUNCHER\nandroid.intent.category.LEANBACK_LAUNCHER' ]]; then
  echo "Unexpected launcher categories." >&2
  exit 1
fi
badging=$("$tools/aapt" dump badging "$apk")
for entry in launchable-activity leanback-launchable-activity; do
  grep -F "$entry: name='de.lokal.x3home.HomeActivity'" <<< "$badging" | grep "^$entry:"
done
