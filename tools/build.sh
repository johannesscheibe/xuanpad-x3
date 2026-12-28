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
  hardware) name=BeamerCheck-Hardware; min_sdk=28 ;;
  home) name=X3-Home; min_sdk=28 ;;
  bootmenu) name=X3-Startmenue; min_sdk=28 ;;
  homecheck) name=X3-Homecheck; min_sdk=28 ;;
  plus) name=X3-Plus; min_sdk=28 ;;
  timing) name=X3-Startzeit; min_sdk=28 ;;
  launcher) name=X3-Launcher; min_sdk=28 ;;
  *) echo "Usage: bash tools/build.sh {diagnostics|apk-export|hardware|home|launcher|homecheck|bootmenu|timing|plus}" >&2; exit 2 ;;
esac

src="$root/tools/$1"
manifest="$src/AndroidManifest.xml"
res="$src/res"
sources=()
if [[ "$1" == timing ]]; then sources+=("$src/TimingActivity.java"); fi
if [[ "$1" == plus ]]; then sources+=("$src/PlusActivity.java"); fi
if [[ "$1" == launcher || "$1" == timing || "$1" == plus ]]; then src="$root/tools/home"; fi
out="$root/build/$1"
mkdir -p "$out/classes"
for file in "$src"/*.java; do
  [[ "$file" == *Test.java ]] || sources+=("$file")
done

"$JAVA_HOME/bin/javac" --release 8 -cp "$platform" -d "$out/classes" "${sources[@]}"
link_args=(-I "$platform" --manifest "$manifest" -o "$out/unsigned.apk")
if [[ -d "$res" ]]; then
  "$build_tools/aapt2" compile --dir "$res" -o "$out/resources.zip"
  link_args+=("$out/resources.zip")
fi
"$build_tools/aapt2" link "${link_args[@]}"
"$build_tools/d8" --min-api "$min_sdk" --lib "$platform" --output "$out" "$out/classes"/de/lokal/*/*.class
zip -jq "$out/unsigned.apk" "$out/classes.dex"
"$JAVA_HOME/bin/java" \
  --add-exports java.base/sun.security.tools.keytool=ALL-UNNAMED \
  --add-exports java.base/sun.security.x509=ALL-UNNAMED \
  -cp "$build_tools/lib/apksigner.jar" "$root/tools/Sign.java" "$out/unsigned.apk" "$out/$name.apk"
"$build_tools/apksigner" verify "$out/$name.apk"
printf '%s\n' "$out/$name.apk"
