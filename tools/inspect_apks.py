"""Static inventory for the December X3 export. Run inside the offline guest."""
import hashlib
import re
import struct
import zipfile
from io import BytesIO


def manifest_tags(data):
    # Android ResourceTypes.h: ResStringPool_header and ResXMLTree_attrExt.
    offset = 8
    while offset < len(data):
        kind, header, size = struct.unpack_from("<HHI", data, offset)
        if not 8 <= header <= size <= len(data) - offset:
            raise ValueError("Invalid resource chunk")
        if kind == 1:
            count, _, flags, start = struct.unpack_from("<4I", data, offset + 8)
            strings = []
            for index in range(count):
                pos = offset + start + struct.unpack_from("<I", data, offset + header + index * 4)[0]
                if flags & 256:
                    pos += 2 if data[pos] & 128 else 1
                    pos += 2 if data[pos] & 128 else 1
                    strings.append(data[pos:data.index(0, pos)].decode("utf8", "replace"))
                else:
                    length = struct.unpack_from("<H", data, pos)[0]
                    pos += 2
                    if length & 32768:
                        length = ((length & 32767) << 16) | struct.unpack_from("<H", data, pos)[0]
                        pos += 2
                    strings.append(data[pos:pos + 2 * length].decode("utf-16le", "replace"))
        if kind == 0x102:
            base = offset + header
            name, first, stride, count = struct.unpack_from("<IHHH", data, base + 4)
            attrs = {}
            for i in range(count):
                key, raw, value = struct.unpack_from("<II4xI", data, base + first + i * stride + 4)
                if data[base + first + i * stride + 15] == 18:
                    attrs[strings[key]] = "true" if value else "false"
                elif raw != 0xffffffff:
                    attrs[strings[key]] = strings[raw]
                elif data[base + first + i * stride + 15] == 3:
                    attrs[strings[key]] = strings[value]
                else:
                    attrs[strings[key]] = "unresolved"
            yield strings[name], attrs
        if kind == 0x103:
            yield "/" + strings[struct.unpack_from("<I", data, offset + header + 4)[0]], {}
        offset += size


hardware = re.compile(r"keystone|autofocus|focusmotor|motorfocus|projector|hdmiin|hdmi_in|fancontrol|fanspeed|thermal|cooling|temperature|trapezoid|setfocusstep", re.I)


def entry_points(tags):
    activity = None
    fields = None
    app = next(a for t, a in tags if t == "application")
    for tag, attrs in tags:
        if tag in ("activity", "activity-alias"):
            activity = attrs
            if hardware.search(attrs["name"]):
                print(" hardware activity", attrs["name"], attrs.get("exported", "default"),
                      attrs.get("permission", app.get("permission", "-")))
        elif tag in ("uses-library", "uses-native-library"):
            print(" dependency", attrs["name"])
        elif tag in ("/activity", "/activity-alias"):
            activity = None
        elif tag == "intent-filter":
            fields = []
        elif fields is not None and tag in ("action", "category", "data"):
            fields.extend(attrs[k] for k in ("name", "mimeType", "scheme") if k in attrs)
        elif tag == "/intent-filter" and activity is not None:
            if ("android.intent.action.MAIN" in fields or "android.intent.action.VIEW" in fields
                    or any(hardware.search(f) or "SETTINGS" in f for f in fields)):
                print(" entry", activity["name"], activity.get("targetActivity", "-"),
                      app.get("enabled", "true"), activity.get("enabled", "true"),
                      activity.get("exported", "implicit"),
                      activity.get("permission", app.get("permission", "-")), *fields)
        if tag == "/intent-filter":
            fields = None


def fan_calls(data, ids):
    targets = {i for i, (_, name) in enumerate(ids) if name in ("getFanSpeed", "setFanSpeed")}
    if not targets:
        return

    def uleb():
        nonlocal pos
        value = 0
        for shift in range(0, 35, 7):
            byte = data[pos]
            pos += 1
            value |= (byte & 127) << shift
            if byte < 128:
                return value
        raise ValueError("Invalid DEX integer")

    count, offset = struct.unpack_from("<II", data, 96)
    bodies = 0
    for entry in range(offset, offset + 32 * count, 32):
        pos, = struct.unpack_from("<I", data, entry + 24)
        if not pos:
            continue
        static, instance, direct, virtual = [uleb() for _ in range(4)]
        for _ in range(2 * (static + instance)):
            uleb()
        for size in (direct, virtual):
            index = 0
            for _ in range(size):
                index += uleb()
                uleb()
                code = uleb()
                if index in targets:
                    print(" fan definition", *ids[index])
                if code:
                    bodies += 1
                    for target in invokes(data, code):
                        if target in targets:
                            print(" fan call", *ids[index], "->", *ids[target])
    print(" scanned method bodies", bodies)


def invokes(data, code):
    # Instruction widths and payload layouts from https://source.android.com/docs/core/runtime/dalvik-bytecode
    size, = struct.unpack_from("<I", data, code + 12)
    start = code + 16
    words = struct.unpack_from(f"<{size}H", data, start)
    i = 0
    while i < size:
        word = words[i]
        op = word & 255
        if word == 0x100:
            i += 4 + 2 * words[i + 1]
        elif word == 0x200:
            i += 2 + 4 * words[i + 1]
        elif word == 0x300:
            length = words[i + 2] | words[i + 3] << 16
            i += 4 + (words[i + 1] * length + 1) // 2
        elif 0x6e <= op <= 0x72 or 0x74 <= op <= 0x78:
            yield words[i + 1]
            i += 3
        elif op == 0x18:
            i += 5
        elif op in (0xfa, 0xfb):
            i += 4
        elif op in (3, 6, 9, 0x14, 0x17, 0x1b, 0x24, 0x25, 0x26, 0x2a, 0x2b, 0x2c, 0xfc, 0xfd):
            i += 3
        elif (op in (2, 5, 8, 0x13, 0x15, 0x16, 0x19, 0x1a, 0x1c, 0x1f, 0x20, 0x22, 0x23, 0x29, 0xfe, 0xff)
              or 0x2d <= op <= 0x3d or 0x44 <= op <= 0x6d or 0x90 <= op <= 0xaf or 0xd0 <= op <= 0xe2):
            i += 2
        elif op <= 0x28 or 0x7b <= op <= 0x8f or 0xb0 <= op <= 0xcf:
            i += 1
        else:
            raise ValueError("Unexpected DEX opcode")
    if i != size:
        raise ValueError("Invalid instruction boundary")


def hardware_methods(data):
    count, offset = struct.unpack_from("<II", data, 56)
    strings = []
    for pos, in struct.iter_unpack("<I", data[offset:offset + 4 * count]):
        while data[pos] & 128:
            pos += 1
        strings.append(data[pos + 1:data.index(0, pos + 1)].decode("utf8", "replace"))
    for value in strings:
        if re.fullmatch(r"lib[\w.-]+\.so", value):
            print(" library string", value)
    count, offset = struct.unpack_from("<II", data, 64)
    types = [strings[i] for i, in struct.iter_unpack("<I", data[offset:offset + 4 * count])]
    count, offset = struct.unpack_from("<II", data, 88)
    methods = {}
    ids = []
    for owner, _, name in struct.iter_unpack("<HHI", data[offset:offset + 8 * count]):
        cls, method = types[owner], strings[name]
        ids.append((cls, method))
        if method == "loadLibrary" or hardware.search(method) or (hardware.search(cls) and re.match("get|set|start|stop|native|adjust|init", method)):
            methods.setdefault(cls, set()).add(method)
    fan_calls(data, ids)
    for cls, names in methods.items():
        print(" method", cls, *sorted(names))


terms = """yunyiyun.com ottclub.com analyourtraffic.top weatherokye.com hit-twj21
keystone autofocus motorfocus electricfocus fancontrol hdmiin hdmi_in
update.zip install.img upgrade_image_no_tvcertificate device_provisioned
adservice bootad splashad""".split()
permissions = set("""INTERNET INSTALL_PACKAGES DELETE_PACKAGES WRITE_SECURE_SETTINGS
READ_LOGS SYSTEM_ALERT_WINDOW CAPTURE_VIDEO_OUTPUT RECORD_AUDIO REBOOT
PACKAGE_USAGE_STATS CHANGE_WIFI_STATE RECEIVE_BOOT_COMPLETED""".split())
export = zipfile.ZipFile("export.zip")
rows = export.read("SHA256SUMS").decode().splitlines()
packages = set()
targets = ("com.smart.adevice", "com.smart.remote.control", "com.smart.mware",
           "com.define.shellservice", "com.google.android.core.services",
           "com.smart.ai.graphics", "com.smart.setting", "com.smart.dmg")
for row in rows:
    digest, filename = row.split("  ")
    content = export.read(filename)
    if not re.fullmatch(r"[\w.-]+\.apk", filename) or hashlib.sha256(content).hexdigest() != digest:
        raise ValueError("Invalid inventory")
    with zipfile.ZipFile(BytesIO(content)) as apk:
        tags = list(manifest_tags(apk.read("AndroidManifest.xml")))
        package = tags[0][1]["package"]
        if filename.split("-split-")[0].removesuffix(".apk") != package:
            raise ValueError("Manifest mismatch")
        packages.add(package)
        inspect = package.startswith(("com.smart.", "com.hisilicon.", "com.launcher", "com.android.tv.settings"))
        if inspect:
            print("package", package)
            entry_points(tags)
            print(" libraries", *sorted({n.split("/")[-1] for n in apk.namelist()
                                         if n.startswith("lib/") and n.endswith(".so")}))
        hits = set()
        classes = set()
        references = set()
        for item in apk.infolist():
            if not re.fullmatch(r"classes\d*\.dex|lib/[^/]+/[^/]+\.so|resources\.arsc", item.filename):
                continue
            data = apk.read(item)
            if inspect and item.filename.endswith(".dex"):
                hardware_methods(data)
            data = data.lower()
            if item.filename.endswith(".dex"):
                references.update(name for name in targets if name != package and name.encode() in data)
            if item.filename.endswith(".dex") and package.startswith(("com.smart.", "com.launcher", "com.hisilicon.", "com.define.", "com.google.android.core.")):
                classes.update(m.decode() for m in re.findall(
                    rb"/([a-z0-9_]*(?:keystone|autofocus|fancontrol|bootad|splashad|hdmiin|projector|focusmotor)[a-z0-9_]*);", data))
            for word in terms:
                if word.encode() in data or (item.filename == "resources.arsc" and word.encode("utf-16le") in data):
                    hits.add(word)
        vendor = package.startswith(("com.smart.", "com.hisilicon.", "com.define.", "com.launcher", "com.google.android.core.", "com.mitv."))
        if references:
            print("refs", filename, *sorted(references))
        if hits or vendor:
            print(filename, *sorted(hits))
        if vendor:
            if classes:
                print(" classes", *sorted(classes)[:18])
            names = {a.get("name", "").split(".")[-1] for t, a in tags if t.startswith("uses-permission")}
            print(" ", tags[0][1].get("sharedUserId", "-"), *sorted(names & permissions))
            receiver = None
            for t, a in tags:
                if t in ("activity", "activity-alias", "service", "provider"):
                    receiver = None
                if t == "receiver":
                    receiver = a.get("name")
                if receiver and t == "action" and a.get("name", "").endswith(".BOOT_COMPLETED"):
                    print(" boot", receiver)
                if t == "service" and package in targets:
                    print(" service", a.get("name"))
print("verified", len(rows), len(packages))
