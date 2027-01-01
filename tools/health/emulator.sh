#!/bin/bash
# emulator.sh <image> <apk> <library folder>: an Android TV emulator with the Shield's 3 GB of memory and a 1080p
# screen, the app installed and allowed what the owner allows it, and the made-up library in Movies/Supernova.
set -euo pipefail
image=$1 apk=$2 library=$3
tools=$ANDROID_HOME/cmdline-tools/latest/bin
export PATH=$ANDROID_HOME/platform-tools:$PATH
echo 'KERNEL=="kvm", GROUP="kvm", MODE="0666", OPTIONS+="static_node=kvm"' | sudo tee /etc/udev/rules.d/99-kvm.rules
sudo udevadm control --reload-rules
sudo udevadm trigger --name-match=kvm
sudo udevadm settle
sudo chmod 666 /dev/kvm
df -h "$PWD" | tail -1
yes | "$tools/sdkmanager" --licenses > /dev/null || true
"$tools/sdkmanager" emulator platform-tools "$image" > /dev/null
# Said out loud: newer tools keep it under ~/.config, and the settings below have to land in the same place
export ANDROID_AVD_HOME=$PWD/avd
mkdir -p "$ANDROID_AVD_HOME"
echo no | "$tools/avdmanager" create avd -n shield -k "$image" -d tv_1080p --force
cat >> "$ANDROID_AVD_HOME/shield.avd/config.ini" <<'INI'
hw.ramSize=3072
hw.keyboard=yes
hw.lcd.width=1920
hw.lcd.height=1080
hw.lcd.density=320
disk.dataPartition.size=8G
vm.heapSize=512
INI
# The emulator takes the key it will trust as it starts: without one there yet, it may never let adb in
mkdir -p "$HOME/.android"
[ -f "$HOME/.android/adbkey" ] || adb keygen "$HOME/.android/adbkey"
"$(dirname "$0")/start.sh"
# A new emulator can drop its line once more after it says it has started: every word to it is said up to four times
device() {
  for attempt in 1 2 3 4; do
    timeout 120 adb wait-for-device || true
    timeout 120 adb shell "$@" && return 0
    sleep 8
  done
  echo "The emulator doesn't answer: $*"
  tail -40 emulator.log
  return 1
}
device getprop ro.product.cpu.abilist
# The older images are a phone's: Google's own apps would take both processors for minutes, and no Shield has them so
if [[ $image == *google_apis* ]]; then
  for app in com.google.android.gms com.google.android.googlequicksearchbox com.google.android.apps.messaging; do
    adb shell pm disable-user --user 0 "$app" || true
  done
  # A phone explains its full screen once, in front of the first film
  device settings put secure immersive_mode_confirmations confirmed
  "$(dirname "$0")/as_tv.sh"
fi
device settings put global window_animation_scale 1
# Room for a whole run of random buttons, so an early crash is still there at the end
adb logcat -G 16M || true
for attempt in 1 2 3; do
  timeout 120 adb wait-for-device || true
  timeout 300 adb install -g "$apk" && break
  [ "$attempt" = 3 ] && { echo "The app could not be installed"; tail -40 emulator.log; exit 1; }
  sleep 15
done
device appops set app.supernova.player MANAGE_EXTERNAL_STORAGE allow
device mkdir -p /sdcard/Movies/Supernova
adb push -q "$library/." /sdcard/Movies/Supernova/ > /dev/null
# Android indexes new files in its own time; asked to now, as it would have been hours ago on a real box
adb shell content call --uri content://media --method scan_volume --arg external_primary | cut -c1-200
adb shell 'find /sdcard/Movies/Supernova -name "*.mkv" | wc -l'
