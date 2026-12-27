# X3 support package V1.158

The package does not establish compatibility with the [observed X3](x3.md).
The header contains MTK markers. The device report identifies HiSilicon.
The markers may identify a packaging format. They do not identify the target
processor or prove that support sent the wrong file. Before using this image,
ask support to confirm the package SHA-256 for Hi3751V352F_DMO and the
installed HIT-TWJ21-V35.25.1.142 build on PCB `EMB-HI352X3-V01A-1241`
with second line `2024-08-19-E`.

## Reproduce the inspection

Place the unchanged 388,489,787-byte download at
`local/firmware/XuanPad-X3-V1.158.paket` on the other machine.
From the project root run `bash tools/vm-inspect.sh` after the VM setup below.
Inside the VM, Python reads the ZIP in memory and writes a temporary PKG
copy for Debian's `blkid`. It executes no package code. Search offsets are
zero-based. A result of
`-1` means no exact match. Text columns cover ASCII and UTF-16LE in that order.

The archive SHA-256 matches the local record in [device notes](x3.md).
All ZIP members passed CRC checks. The inner package MD5 matches the
bundled file. These checks do not authenticate the publisher.

| ZIP root entry | Bytes | ZIP date |
|---|---:|---|
| `upgrade_image_no_tvcertificate.pkg` | 388,374,032 | 2025-05-26 |
| `upgrade_image_no_tvcertificate_MD5.txt` | 69 | 2025-05-26 |
| `auto_update` | 6 | 2026-04-10 |

The dates are archive metadata. They do not date the Android build.
`auto_update` contains ASCII `123214` without a newline. Its role in
automatic startup remains untested. The name `no_tvcertificate` says
nothing conclusive about update signature checks.

Inner package hashes

- SHA-256 `eb02cfb5fb367023fe7565b80d33ea4308cdf7706c11f858e2bad522464cca08`
- MD5 `227a9e67ba90c66111769a03ee58aad1`

## Package layout

At offset `0x300`, two ASCII lines specify `REE_OFFSET_START = 0x1000`
and `REE_OFFSET_LEN = 0x17260000`. Between `MTK.....` at `0x500` and
`.....mtk` at `0x578`, four little-endian 32-bit values at `0x50c`
repeat the start and length and fit the remaining bytes exactly.

| Region | Start | Bytes |
|---|---:|---:|
| Header | `0x0` | 4,096 |
| REE | `0x1000` | 388,366,336 |
| Unknown trailing data | `0x17261000` | 3,600 |

These are container regions. No partition map was identified. Across all
5,926 consecutive 64 KiB REE blocks, byte entropy ranges from 7.99626 to
7.99793 bits per byte. Compression and encryption can both produce this
pattern. The measurement cannot distinguish them.

The full package has no Android boot image, Android sparse image, ZIP local
header, SquashFS or UBI magic tested by the script. Neither `U-Boot ` nor
`Linux version ` appears in plain ASCII. The searches also found no
`recovery`, `build.prop`, `update.zip` or `install.img`. The update paths
seen in installed apps therefore do not explain this delivery format.

## Extraction tests

Only the outer ZIP unpacked. In separate checks over standard input,
macOS `file -b -` reported `data` and `bsdtar -tf -` reported
`Unrecognized archive format` for the whole PKG, the REE region and the
trailing region. The script prints SHA-256 hashes for all three inputs.

At each of those three starts, gzip, zlib, raw DEFLATE, bzip2 and the
XZ/LZMA auto decoder rejected the input. The script limits each probe
to 64 KiB of input and output. It also checks the entire PKG for embedded
streams. All 28 gzip prefixes and 26 bzip2 prefixes failed decoding.
No XZ, 7z, RAR, Zstandard frame, LZ4 frame, ustar or new ASCII cpio
markers matched. Neither did GPT, Android OTA payload, AVB metadata
or vendor boot markers.

These tests do not identify a specific MTK format version. They leave
custom containers, other codecs and encryption unresolved. Separating
the regions by offset would yield opaque bytes without a file listing.
An exact format specification or a matching vendor unpacker would help
identify the contents. No external sources or vendor tools were used.

### Filesystem probes in Debian 13

The offline VM completed the scan with the original archive hash.
`blkid -p` returned status 2 and no output for the whole PKG, the REE
region and the trailer. No filesystem type was identified at those starts.
The guest did not mount any part of the PKG.

Across the PKG, 5,929 possible ext superblocks matched the two-byte
magic. None had both a first data block of 0 or 1 and a logarithmic
block size field from 0 through 6. For comparison, uniformly random
bytes of this length would give about 5,926 matches for any two-byte
sequence. The count alone gives no evidence of an ext partition.

No tested EROFS, F2FS, UBIFS, cramfs, ELF, uImage, FDT/FIT, Android
super partition, legacy LZ4, lzop, CAB or ZIP directory/end signature
matched anywhere. These checks cover directly visible structures only.
They provide no usable start offset for extracting a filesystem.

## Public format references

A [Hisense VIDAA analysis](https://github.com/ipanalytics/Hisense-Vidaa-Reverse-Engineering/blob/main/docs/01-firmware-container.md)
reports the same REE field names and payload start at `0x1000`. It places
the text at `0x302` versus `0x300` here. Its 9,856-byte trailer includes
readable model and build identifiers. The X3 trailer is 3,600 bytes.
The shared layout suggests a related packaging format. The comparison
does not identify the X3 chip, encryption scheme or a compatible unpacker.

An [Arçelik USB update guide](https://download.arcelik.com.tr/tvsoftwares/GY_Nasil_Guncellenir.pdf)
shows the same PKG filename for a TV. The filename alone cannot identify
the target device.

For further parsing and extraction, use a disposable offline VM with a
read-only input image, no shared folders, clipboard or USB passthrough,
and bounded guest storage. Keep firmware executables inert.

### Public unpacker checks

The offline VM tested the following input requirements against the PKG.
No third-party unpacker ran. These results concern the published parsers
and the bytes as supplied.

- [OpenLGTV header](https://github.com/openlgtv/epk2extract/blob/master/include/mediatek_pkg.h)
  and [PKG recognition](https://github.com/openlgtv/epk2extract/blob/master/src/mediatek_pkg.c).
  None of the PKG, REE or trailer starts has a recognized vendor prefix.
  The alternative marker `#DH@FiRm` expected at byte 4 is absent throughout.
  The X3 marker at 0x500 serves no role in this header test.
- [MStar script parser](https://github.com/dipcore/mstar-bin-tool/blob/master/unpack.py).
  The parser looks for a script terminated by 0xff within the first
  16 KiB. The X3 bytes before that delimiter fail UTF-8 decoding.
- [HiSilicon parser](https://github.com/shrinathpol/mstar-bin-tool/blob/master/unpack_hisi.py).
  This Hi3751V350 example requires `LOADT` at byte zero. The sequence
  is absent throughout the PKG. Its hard-coded list of 19 partitions
  gives no evidence about the X3 layout.

## Comparison limits

No readable `Hi3751`, `bigfish`, `TWJ21`, `oneday` or `V1.158` matched.
V1.158 is a support label. Its relation to the menu version and Android
build `40.05.1.91` remains unknown. There is no basis to claim an upgrade
from Android 9, a newer security patch, or a change to the kernel,
bootloader, recovery or any specific partition.

The following names all returned no match. Each service could still be
present inside an encoded image.

- `com.smart.adevice`
- `com.smart.remote.control`
- `com.smart.mware`
- `com.define.shellservice`
- `com.google.android.core.services`

The same applies to `yunyiyun.com`. The earlier DNS observations cannot
establish which app sent the queries or how this package behaves.
The synced `local/apks/` contains four diagnostic APKs. The 97 exported
APKs and their individual checksums were unavailable there for comparison.

Support describes USB installation. The installed menu also offers OTA.
The reviewed files document no supported way to remove services, enable
administrative access, unlock the bootloader or install a custom image.
They give no assurance about autofocus, keystone, cooling or HDMI after
an update. A vendor build manifest, partition list and release notes for
this exact package would allow a more specific comparison.

## Offline VM on Apple silicon

Run `bash tools/vm-inspect.sh` from the project root on APFS. The script
uses Homebrew QEMU with Apple's Hypervisor framework, one CPU and 2 GiB
of RAM. It has no graphical desktop, network adapter, host directory
shares, clipboard or USB passthrough. The guest sees a read-only ISO
containing cloud-init instructions, the analysis script and a copy of
the original ZIP. The guest checks the network interfaces and read-only
flag before running Python as nobody with a 180-second analysis timeout.
The timeout excludes boot and shutdown. QEMU discards guest writes on exit.
The launcher removes the temporary ISO and console log.

For a new Mac install QEMU with `brew install qemu`. Save the
[Debian 13 generic ARM64 image](https://cloud.debian.org/images/cloud/trixie/latest/debian-13-generic-arm64.qcow2)
as `local/vm/debian.qcow2`. Check the image against Debian's
[SHA-512 list](https://cloud.debian.org/images/cloud/trixie/latest/SHA512SUMS).
The latest image changes over time. The tested image had SHA-512
`659b0c994ed75fc74aeeb1b199b25c584caac2128726546343165e9b5bf5598f838cd6ed72c0a8114498722b796bb5cb3b39fce2a7c435f7f431b3ba03b10a9d`.
