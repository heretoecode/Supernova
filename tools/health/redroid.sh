#!/bin/bash
# redroid.sh <apk> <library folder>: Android on an ARM machine (check 62), with the Shield's screen and Android 11.
# Google has no emulator for ARM Linux and GitHub's ARM machines can't run one inside another, so Android runs beside the
# machine's own system instead, in a container: the same processor family as the Shield's, at full speed.
set -euo pipefail
apk=$1 library=$2
image=${IMAGE_ARM:-redroid/redroid:11.0.0-latest@sha256:60b0810684be4578733a847be3314c50b70f73bc92405b5a627ebe9b633ebb5e}
sudo apt-get update -q
sudo apt-get install -y -q adb > /dev/null
# Newer machines have binder already; older ones keep it in a package of its own
if ! find "/lib/modules/$(uname -r)" -name "binder_linux*" | grep -q .; then
  sudo apt-get install -y -q "linux-modules-extra-$(uname -r)" > /dev/null || true
fi
binder() { sudo modprobe binder_linux devices=binder,hwbinder,vndbinder; }
if ! binder; then
  echo "NOT POSSIBLE: this machine's kernel ($(uname -r)) has no binder, which Android can't run without"
  exit 78
fi
launch() {
  sudo docker rm -f shield > /dev/null 2>&1 || true
  sudo rm -rf "$PWD/android-data"
  sudo docker run -d --name shield --privileged --memory 3g -v "$PWD/android-data:/data" -p 6555:5555 "$image" \
    androidboot.redroid_width=1920 androidboot.redroid_height=1080 androidboot.redroid_dpi=320 \
    androidboot.redroid_fps=60 androidboot.redroid_gpu_mode=guest androidboot.use_memfd=true
}
launch
launches=1
# The pretend servers stand where the emulator has them: this machine is 10.0.2.2
sudo ip address add 10.0.2.2/32 dev docker0
# Not at 5555 outside: adb would find it there by itself as well, and have two of it
adb start-server
for _ in $(seq 160); do
  # On some machines Android gives up in its first seconds and leaves; the next start usually holds
  if [ "$(sudo docker inspect -f '{{.State.Running}}' shield)" != true ] && [ "$launches" -lt 6 ]; then
    echo "Android left again at start $launches:"
    sudo dmesg | grep -E "init: .*(critical|reboot|Reboot|failed|fatal|signal)|binder" | tail -12 | cut -c1-220 || true
    # One machine in a few leaves in the same way every time, its services waiting for one another: a clean binder
    sudo docker rm -f shield > /dev/null 2>&1 || true
    sudo rmmod binder_linux 2>&1 | head -2 || true
    sleep 2
    binder || true
    # Docker refuses to be started more than a few times in a short while, unless the count is wiped
    sudo systemctl reset-failed docker docker.socket || true
    sudo systemctl restart docker || { sleep 15; sudo systemctl reset-failed docker || true; sudo systemctl start docker; }
    sudo ip address add 10.0.2.2/32 dev docker0 2> /dev/null || true
    echo "$(uname -r), binder: $(ls /dev/binderfs /dev/*binder 2> /dev/null | tr '\n' ' ')"
    adb disconnect localhost:6555 > /dev/null 2>&1 || true
    launch
    launches=$((launches + 1))
  fi
  adb connect localhost:6555 > /dev/null 2>&1 || true
  [ "$(adb shell getprop sys.boot_completed 2> /dev/null | tr -d '\r')" = 1 ] && break
  sleep 3
done
if [ "$(adb shell getprop sys.boot_completed | tr -d '\r')" != 1 ]; then
  echo "Android did not come up on the ARM machine:"
  sudo docker logs shield 2>&1 | tail -40
  sudo dmesg | tail -40 | cut -c1-200
  exit 1
fi
adb root > /dev/null || true
for _ in $(seq 60); do
  sleep 2
  # Its line drops as it becomes root, and one that is "offline" stays so until it is let go
  [ "$(adb get-state 2> /dev/null)" = device ] || adb disconnect localhost:6555 > /dev/null 2>&1 || true
  adb connect localhost:6555 > /dev/null 2>&1 || true
  [ "$(timeout 20 adb shell id -u 2> /dev/null | tr -d '\r')" = 0 ] && break
done
adb shell getprop ro.product.cpu.abilist
# It stays a phone: told it is a television, its system bar crashes without end. remote.like_a_tv() sees to the rest
adb shell settings put secure immersive_mode_confirmations confirmed
adb logcat -G 16M
[ "$apk" = none ] || adb install -g "$apk"
adb shell appops set app.supernova.player MANAGE_EXTERNAL_STORAGE allow || true
adb shell mkdir -p /sdcard/Movies/Supernova
adb push "$library/." /sdcard/Movies/Supernova/ > /dev/null
adb shell content call --uri content://media --method scan_volume --arg external_primary | cut -c1-200
