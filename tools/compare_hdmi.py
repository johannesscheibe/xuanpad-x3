"""Compare the HDMI sections of X3 Plus 0.7 USB reports in capture order."""

import argparse
from pathlib import Path


FIELDS = ("getSelectSourceId", "getBootSource", "getSignalStatus",
          "getVideoDefinition", "getSourceList", "getAvailSourceList")


def read_sources(path):
    section = path.read_text(encoding="utf-8").partition("\nHDMI und Quellen\n")[2]
    values = {}
    for line in section.splitlines():
        key, sep, value = line.partition(" · ")
        if key in FIELDS and sep:
            values[key] = value
    if not values:
        raise ValueError(f"{path.name} enthält keine HDMI-Messwerte.")
    return values


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("reports", nargs="*", type=Path,
                        help="Berichte in Messreihenfolge, sonst alle vom SANDISK")
    args = parser.parse_args()
    paths = args.reports
    if not paths:
        folder = Path("/Volumes/SANDISK/Android/data/de.lokal.plus/files")
        paths = sorted(folder.glob("X3-Diagnose-*.txt"), key=lambda p: p.stat().st_mtime_ns)
        if len({p.stat().st_mtime_ns for p in paths}) != len(paths):
            parser.error("Gleiche Zeitstempel. Dateien in Messreihenfolge angeben.")
    if len(paths) < 2:
        parser.error("Mindestens zwei Diagnoseberichte erforderlich.")
    try:
        readings = [read_sources(path) for path in paths]
    except (OSError, ValueError) as error:
        parser.error(str(error))
    for index, path in enumerate(paths, 1):
        print(f"{index}  {path.name}")
    print("Messwert\t" + "\t".join(str(i) for i in range(1, len(paths) + 1)))
    for field in FIELDS:
        row = [reading.get(field, "fehlt") for reading in readings]
        marker = " *" if len(set(row)) > 1 else ""
        print(field + marker + "\t" + "\t".join(row))
    print("* Unterschied zwischen Berichten, einschließlich fehlender Werte")


if __name__ == "__main__":
    main()
