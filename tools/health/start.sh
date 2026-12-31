#!/bin/bash
# start.sh: starts the emulator that emulator.sh made and waits until Android is up; also after its plug was pulled.
# EMULATOR_FLAGS adds to its flags (another name server, or a record of what goes over the network).
set -euo pipefail
export PATH=$ANDROID_HOME/platform-tools:$PATH
export ANDROID_AVD_HOME=$PWD/avd
adb start-server
nohup "$ANDROID_HOME/emulator/emulator" -avd shield -no-window -no-audio -no-boot-anim -no-snapshot \
  -gpu "${GPU:-swangle_indirect}" -accel on -verbose ${EMULATOR_FLAGS:-} >> emulator.log 2>&1 < /dev/null &
emulator=$!
seen=no
for _ in $(seq 100); do
  adb devices | grep -q "emulator-.*device" && { seen=yes; break; }
  kill -0 "$emulator" 2> /dev/null || break
  sleep 3
done
if [ "$seen" = no ]; then
  echo "The emulator did not come up:"
  tail -80 emulator.log
  ldd "$ANDROID_HOME/emulator/qemu/linux-x86_64/qemu-system-x86_64-headless" | grep "not found" || true
  exit 1
fi
for _ in $(seq 120); do
  [ "$(adb shell getprop sys.boot_completed | tr -d '\r')" = 1 ] && break
  sleep 3
done
