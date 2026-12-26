#!/bin/bash
# Construieste TagiOS.iso (ruleaza ca root pe Ubuntu 24.04)
set -euo pipefail
cd "$(dirname "$0")"
MIRROR=http://archive.ubuntu.com/ubuntu

debootstrap --variant=minbase noble root $MIRROR
python3 setup.py

for m in proc sys dev dev/pts; do mount --bind /$m root/$m; done
trap 'for m in dev/pts dev sys proc; do umount -l root/$m || true; done' EXIT
cp /etc/resolv.conf root/etc/resolv.conf
cp chroot.sh root/root/chroot.sh
chroot root bash /root/chroot.sh </dev/null
for m in dev/pts dev sys proc; do umount -l root/$m; done
trap - EXIT

# fundal, retea, ora
for f in root/usr/share/backgrounds/xfce/*; do cp root/usr/share/backgrounds/tagios/wall.png "$f"; done
mkdir -p root/etc/NetworkManager/conf.d root/etc/netplan
: > root/etc/NetworkManager/conf.d/10-globally-managed-devices.conf
printf 'network:\n  version: 2\n  renderer: NetworkManager\n' > root/etc/netplan/01-nm.yaml
chmod 600 root/etc/netplan/01-nm.yaml
ln -sf /usr/share/zoneinfo/Europe/Bucharest root/etc/localtime
echo Europe/Bucharest > root/etc/timezone
printf '0.0 0 0.0\n0\nLOCAL\n' > root/etc/adjtime

# curatenie
: > root/etc/resolv.conf
: > root/etc/machine-id
rm -rf root/root/chroot.sh root/var/cache/apt/*.bin root/usr/share/{man,locale,help,info}/*

mkdir -p iso/casper iso/boot/grub
cp root/boot/vmlinuz-* iso/casper/vmlinuz
cp root/boot/initrd.img-* iso/casper/initrd
chmod 644 iso/casper/*
cat > iso/boot/grub/grub.cfg <<'G'
set timeout=3
set default=0
menuentry "TagiOS" {
 linux /casper/vmlinuz boot=casper quiet ---
 initrd /casper/initrd
}
menuentry "TagiOS (placa video veche / ecran negru)" {
 linux /casper/vmlinuz boot=casper nomodeset ---
 initrd /casper/initrd
}
G
mksquashfs root iso/casper/filesystem.squashfs -comp xz -b 1M -Xbcj x86 -noappend -quiet -e boot
grub-mkrescue -o TagiOS.iso iso -- -volid TAGIOS
sha256sum TagiOS.iso > TagiOS.iso.sha256
