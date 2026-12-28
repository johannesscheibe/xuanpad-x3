# XuanPad X3

Independent project for diagnostics, offline operation, and firmware documentation for the XuanPad X3 projector.

The repository is for original tools and reviewed findings. Keep firmware downloads, vendor APKs, support emails, packet captures, and raw diagnostics in a separate local archive. Record artifact provenance and checksums in the documentation once reviewed.

## Project tools

- `tools/diagnostics` reports Android setup status, visible packages, and permissions.
- `tools/apk-export` copies readable system APKs and records SHA-256 checksums.
- `tools/hardware` reports hardware identifiers exposed to Android apps.
- `tools/home` opens the installed USB browser and projector settings.
  See the [X3 Home test guide](docs/home.md).

Build on macOS with JDK 17, Android API 28, Android Build Tools 34 and `zip`.
Run `bash tools/build.sh` with `diagnostics`, `apk-export`, `hardware` or
`home` as its argument. The output is under `build/`.

The script uses the SDK and JDK under `local/toolchain/` by default. You can
override these paths with `JAVA_HOME`, `ANDROID_PLATFORM_JAR`, and
`ANDROID_BUILD_TOOLS`. Each build generates a temporary signing key in
memory. Android requires uninstalling an earlier build before installing a
new build signed with a different key.

See [device notes](docs/x3.md) for the observed configuration, network findings,
and firmware information.
See the [offline target and research plan](docs/plan.md) for priorities,
test criteria and ownership of parallel work.
