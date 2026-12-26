set -e
export DEBIAN_FRONTEND=noninteractive LC_ALL=C.UTF-8
cat > /etc/apt/sources.list <<S
deb http://archive.ubuntu.com/ubuntu noble main universe restricted multiverse
deb http://archive.ubuntu.com/ubuntu noble-updates main universe restricted multiverse
deb http://archive.ubuntu.com/ubuntu noble-security main universe restricted multiverse
S
printf '#!/bin/sh\nexit 101\n' > /usr/sbin/policy-rc.d; chmod +x /usr/sbin/policy-rc.d
apt-get update
dpkg --force-confold --configure -a
echo "Dpkg::Options {\"--force-confold\";};" > /etc/apt/apt.conf.d/99c
apt-get install -y --no-install-recommends linux-image-generic casper systemd-sysv sudo dbus-x11 \
 xserver-xorg xserver-xorg-video-all xserver-xorg-input-all lightdm lightdm-gtk-greeter \
 xfce4-session xfwm4 xfce4-panel xfdesktop4 xfce4-settings xfce4-terminal thunar xfce4-whiskermenu-plugin \
 xfce4-pulseaudio-plugin pulseaudio alsa-utils network-manager network-manager-gnome wpasupplicant wireless-regdb \
 linux-firmware python3-gi gir1.2-gtk-3.0 gir1.2-webkit2-4.1 gstreamer1.0-libav gstreamer1.0-plugins-good \
 arc-theme elementary-xfce-icon-theme fonts-dejavu fonts-noto-color-emoji mousepad ristretto galculator \
 synaptic policykit-1-gnome gnome-mines gnome-sudoku ca-certificates zram-tools
# pastreaza doar firmware util pentru PC-uri vechi
cd /usr/lib/firmware
for d in *; do case "$d" in iwlwifi-[0-9]*|rtlwifi|rtl_nic|brcm|ath9k_htc|ar*|htc_*|rt[0-9]*|radeon|nvidia|tigon|e100|bnx2|regulatory*|zd1211|carl9170*) ;; *) rm -rf "$d";; esac; done
rm -rf nvidia/[tg]* 
cd /
chmod 755 /usr/local/bin/tagi-browser
apt-get clean; rm -rf /var/lib/apt/lists/* /usr/sbin/policy-rc.d /usr/share/doc/* /tmp/*
update-initramfs -u
