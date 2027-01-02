#!/bin/bash
set -euo pipefail

root="$(cd "$(dirname "$0")/.." && pwd)"
toolchain="$root/local/toolchain"
export JAVA_HOME="${JAVA_HOME:-$toolchain/amazon-corretto-17.jdk/Contents/Home}"
platform="${ANDROID_PLATFORM_JAR:-$toolchain/android-9/android.jar}"
build_tools="${ANDROID_BUILD_TOOLS:-$toolchain/android-14}"

case "${1:-}" in
  diagnostics) name=BeamerCheck-USB; min_sdk=23 ;;
  apk-export) name=BeamerCheck-Backup; min_sdk=23 ;;
  hdmi) name=X3-HDMI; min_sdk=28 ;;
  hardware) name=BeamerCheck-Hardware; min_sdk=28 ;;
  home) name=X3-Home; min_sdk=28 ;;
  bootmenu) name=X3-Startmenue; min_sdk=28 ;;
  homecheck) name=X3-Homecheck; min_sdk=28 ;;
  plus) name=X3-Plus; min_sdk=28 ;;
  preview) name=X3-Vorschau; min_sdk=28 ;;
  studio) name=X3-Studio; min_sdk=28 ;;
  timing) name=X3-Startzeit; min_sdk=28 ;;
  launcher) name=X3-Launcher; min_sdk=28 ;;
  *) echo "Usage: bash tools/build.sh {diagnostics|apk-export|hardware|hdmi|home|launcher|homecheck|bootmenu|timing|plus|preview|studio}" >&2; exit 2 ;;
esac

src="$root/tools/$1"
if [[ "$1" == plus || "$1" == preview ]]; then src="$root/x3"; fi
manifest="$src/AndroidManifest.xml"
res="$src/res"
sources=()
case "$1" in
  hdmi) sources+=("$root/x3/"{SourceStatus,HdmiInput,HdmiScreen,HdmiControls,StudioControls,StudioDevice,StudioSettings}.java) ;;
  studio) sources+=("$root/x3/"{StudioActivity,StudioControls,StudioDevice,StudioSettings,StudioView,UsbActivity,UsbFiles,UsbPlayer,UsbUpdate}.java) ;;
  launcher|timing) sources+=("$root/tools/home/HomeActivity.java") ;;
esac
out="$root/build/$1"
if [[ "$1" == plus ]]; then
  name=X3-Plus-dev
  if [[ "${2:-}" == --unsigned ]]; then
    out="${3:?output directory required}"
  fi
fi
mkdir -p "$out"
if [[ "$1" == preview ]]; then
  sed -e 's/package="de.lokal.plus"/package="de.lokal.x3preview"/' \
      -e 's/android:name="\./android:name="de.lokal.plus./g' \
      -e 's/android:label="X3 Plus"/android:label="X3 Vorschau"/' \
      -e 's|@drawable/icon|@drawable/preview_icon|' \
      -e 's|@drawable/banner|@drawable/preview_banner|' \
      -e '/REQUEST_INSTALL_PACKAGES/d' -e '/<provider /,/\/>/d' \
      "$manifest" > "$out/AndroidManifest.xml"
  manifest="$out/AndroidManifest.xml"
fi
classes=$(mktemp -d "$out/classes.XXXXXX")
trap 'rm -rf "$classes"' EXIT
shopt -s nullglob
for file in "$src"/*.java; do
  [[ "$file" == *Test.java ]] || sources+=("$file")
done

"$JAVA_HOME/bin/javac" --release 8 -cp "$platform" -d "$classes" "${sources[@]}"
link_args=(-I "$platform" --manifest "$manifest" -o "$out/unsigned.apk")
if [[ "$1" == plus && "${2:-}" == --unsigned ]]; then
  link_args+=(--replace-version --version-code "$4" --version-name "${5:?version name required}")
fi
if [[ -d "$res" ]]; then
  "$build_tools/aapt2" compile --dir "$res" -o "$out/resources.zip"
  link_args+=("$out/resources.zip")
fi
"$build_tools/aapt2" link "${link_args[@]}"
"$build_tools/d8" --min-api "$min_sdk" --lib "$platform" --output "$out" "$classes"/de/lokal/*/*.class
zip -jq "$out/unsigned.apk" "$out/classes.dex"
if [[ "$1" == plus && "${2:-}" == --unsigned ]]; then
  "$build_tools/zipalign" -f 4 "$out/unsigned.apk" "$out/aligned.apk"
  exit 0
fi
"$JAVA_HOME/bin/java" \
  --add-exports java.base/sun.security.tools.keytool=ALL-UNNAMED \
  --add-exports java.base/sun.security.x509=ALL-UNNAMED \
  -cp "$build_tools/lib/apksigner.jar" "$root/tools/Sign.java" "$out/unsigned.apk" "$out/$name.apk"
"$build_tools/apksigner" verify "$out/$name.apk"
printf '%s\n' "$out/$name.apk"
