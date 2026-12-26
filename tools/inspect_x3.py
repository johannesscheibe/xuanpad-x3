"""Read the X3 support ZIP in memory inside the offline VM."""

import bz2
import hashlib
import lzma
import math
import re
import struct
import subprocess
import sys
import tempfile
import zipfile
import zlib
from collections import Counter
from pathlib import Path

archive = Path(sys.argv[1])
digest = hashlib.sha256(archive.read_bytes()).hexdigest()
print(archive.stat().st_size, digest)
if digest != "a7d28fef5292e14b8415bb78c7a6a21f0ecc6e7a38276eb4bee9b1116f3e5013":
    raise SystemExit("Unexpected archive SHA-256")

with zipfile.ZipFile(archive) as source:
    for member in source.infolist():
        print(member.filename, member.file_size, member.date_time)
    name = "upgrade_image_no_tvcertificate.pkg"
    package = source.read(name)
    print("auto_update", source.read("auto_update"))
    expected, filename = source.read("upgrade_image_no_tvcertificate_MD5.txt").decode().split()
    if filename != name or hashlib.md5(package).hexdigest() != expected:
        raise SystemExit("MD5 file mismatch")
    print(expected, hashlib.sha256(package).hexdigest())

print(package[0x300:0x33d], package[0x500:0x508], package[0x578:0x580])
start, size, tail, length = struct.unpack_from("<4I", package, 0x50c)
print(hex(start), hex(size), hex(tail), hex(length))
if start + size != tail or tail + length != len(package):
    raise SystemExit("Inconsistent offsets")

for label, offset, end in (("PKG", 0, len(package)), ("REE", start, tail),
                           ("trailer", tail, len(package))):
    sample = package[offset:min(offset + 65536, end)]
    print(label, end - offset, hashlib.sha256(memoryview(package)[offset:end]).hexdigest())
    for codec, decoder in (
        ("gzip", zlib.decompressobj(31)),
        ("zlib", zlib.decompressobj()),
        ("raw DEFLATE", zlib.decompressobj(-15)),
        ("bzip2", bz2.BZ2Decompressor()),
        ("XZ/LZMA", lzma.LZMADecompressor(memlimit=64 << 20)),
    ):
        try:
            output = decoder.decompress(sample, 65536)
        except (zlib.error, OSError, lzma.LZMAError) as error:
            print(codec, "rejected", error)
        else:
            print(codec, "output bytes", len(output), "end of stream", decoder.eof)

for marker in (b"\xfd7zXZ\x00", b"7z\xbc\xaf\x27\x1c", b"Rar!\x1a\x07",
               b"\x28\xb5\x2f\xfd", b"\x04\x22\x4d\x18", b"BZh",
               b"\x1f\x8b\x08", b"ustar", b"070701", b"070702", b"AVB0",
               b"EFI PART", b"CrAU", b"VNDRBOOT"):
    print(marker, "occurrences", package.count(marker))
    if marker in (b"BZh", b"\x1f\x8b\x08"):
        for match in re.finditer(re.escape(marker), package):
            decoder = bz2.BZ2Decompressor() if marker == b"BZh" else zlib.decompressobj(31)
            try:
                output = decoder.decompress(package[match.start():match.start() + 65536], 65536)
            except (OSError, zlib.error):
                continue
            print("candidate", match.start(), len(output), "end of stream", decoder.eof)

# https://github.com/openlgtv/epk2extract/blob/master/include/mediatek_pkg.h
for label, offset in (("PKG", 0), ("REE", start), ("trailer", tail)):
    header = package[offset:offset + 12]
    print(label, "vendor prefix", header.startswith((b"hise", b"Shar", b"TPV", b"PHIL", b"Phil")),
          "MTK firmware marker", header[4:12] == b"#DH@FiRm")
print("MTK firmware marker anywhere", package.find(b"#DH@FiRm"))
print("HiSilicon LOADT first offset", package.find(b"LOADT"))

# https://github.com/dipcore/mstar-bin-tool/blob/master/unpack.py
script, delimiter, _ = package[:16384].partition(b"\xff")
try:
    script.decode("utf-8")
except UnicodeDecodeError:
    print("MStar header UTF-8 invalid")
else:
    print("MStar header UTF-8 valid, delimiter present", bool(delimiter))

entropy = []
for offset in range(start, tail, 65536):
    counts = Counter(package[offset:offset + 65536])
    probabilities = (count / 65536 for count in counts.values())
    entropy.append(-sum(p * math.log2(p) for p in probabilities))
print("64 KiB blocks, min/max bits per byte", len(entropy), min(entropy), max(entropy))

terms = """
Hi3751 bigfish TWJ21 oneday V1.158 com.smart.adevice com.smart.remote.control
com.smart.mware com.define.shellservice com.google.android.core.services
yunyiyun.com recovery update.zip install.img bootloader system.img build.prop
""".split()
for term in terms:
    print(term, *(package.find(term.encode(enc)) for enc in ("ascii", "utf-16le")))
for magic in (b"ANDROID!", b"Linux version ", b"U-Boot ", b"PK\x03\x04",
              bytes.fromhex("3aff26ed"), b"hsqs", b"UBI#"):
    print(magic, package.find(magic))

for label, marker in {
    "EROFS": "e2e1f5e0", "F2FS": "1020f5f2", "UBIFS": "31181006",
    "cramfs": "453dcd28", "ELF": "7f454c46", "uImage": "27051956",
    "FDT/FIT": "d00dfeed", "LZ4 legacy": "02214c18", "LZO": "894c5a4f000d0a1a0a",
    "ZIP end": "504b0506", "ZIP directory": "504b0102", "CAB": "4d534346",
    "Android super geometry": "67446c61", "Android super metadata": "30504c41",
}.items():
    print(label, "first offset", package.find(bytes.fromhex(marker)))

ext_hits = 0
for match in re.finditer(b"\x53\xef", package):
    sb = match.start() - 56
    if sb < 1024:
        continue
    ext_hits += 1
    first, log_size = struct.unpack_from("<II", package, sb + 20)
    if log_size <= 6 and first in (0, 1):
        print("possible ext filesystem", sb - 1024)
print("ext magic count", ext_hits)

with tempfile.NamedTemporaryFile() as image:
    image.write(package)
    image.flush()
    for label, offset, length in (("PKG", 0, len(package)), ("REE", start, size),
                                  ("trailer", tail, len(package) - tail)):
        probe = subprocess.run(
            ["/usr/sbin/blkid", "-p", "-o", "value", "-s", "TYPE", "-O", str(offset),
             "-S", str(length), image.name], capture_output=True, check=False)
        print("blkid", label, probe.returncode, probe.stdout[:64], probe.stderr[:128])
