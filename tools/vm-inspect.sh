#!/bin/bash
set -eu
vm=local/vm
mkdir -p "$vm"
work=$(mktemp -d "$vm/run.XXXXXX")
trap 'rm -rf "$work"' EXIT
seed=$work/seed
mkdir "$seed"
case ${1:-firmware} in
  firmware)
    cp -c local/firmware/XuanPad-X3-V1.158.paket "$seed/input.zip"
    cp tools/inspect_x3.py "$seed/"
    ;;
  apks)
    source_dir=local/apks/APKs-1797771039141
    zip -0 -q -j "$seed/export.zip" "$source_dir"/*.apk "$source_dir/SHA256SUMS"
    cp tools/inspect_apks.py "$seed/"
    ;;
  *) exit 2 ;;
esac
printf 'version: 2\nethernets: {}\n' > "$seed/network-config"
cp tools/inspect_x3.py "$seed/"
printf 'instance-id: x3-offline\nlocal-hostname: x3\n' > "$seed/meta-data"
cat > "$seed/user-data" <<'GUEST'
#!/bin/sh
systemctl mask --runtime --now serial-getty@ttyAMA0.service
exec >/dev/console 2>&1
set -eu
trap 'echo X3-END; poweroff' EXIT
shutdown -P +5
echo X3-BEGIN
lsblk -o NAME,RO,SIZE
ls /sys/class/net
test "$(ls /sys/class/net)" = lo
test "$(cat /sys/block/vdb/ro)" = 1
mount -o ro,nodev,nosuid,noexec /dev/vdb /mnt
cd /mnt
if test -f inspect_apks.py; then
    runuser -u nobody -- timeout 180 python3 -I -u inspect_apks.py
else
    runuser -u nobody -- timeout 180 python3 -I -u inspect_x3.py input.zip
fi
echo X3-PASS
GUEST
hdiutil makehybrid -iso -joliet -default-volume-name cidata -o "$work/input.iso" "$seed"
export TMPDIR="$PWD/$work"
nice -n 10 qemu-system-aarch64 -machine virt,accel=hvf -cpu host -smp 1 -m 2048 \
  -bios "$(brew --prefix qemu)/share/qemu/edk2-aarch64-code.fd" \
  -nodefaults -display none -serial stdio -monitor none -nic none -no-reboot \
  -drive "if=virtio,file=$vm/debian.qcow2,format=qcow2,snapshot=on" \
  -drive "if=virtio,file=$work/input.iso,format=raw,readonly=on" > "$work/serial.log"
sed -n '/^X3-BEGIN/,/^X3-END/p' "$work/serial.log" | LC_ALL=C tr -cd '\012\040-\176'
grep -q '^X3-PASS' "$work/serial.log"
