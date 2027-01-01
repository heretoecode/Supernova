#!/bin/bash
# as_tv.sh: an emulator with a phone's Android says from now on that it is a television (Google has no other rooted or
# older picture), so the app asks it nothing that it only asks of phones. What the machine can do stands in files that
# Android reads as it starts: one of them is laid over with itself and two lines more, and Android starts again.
set -euo pipefail
adb root > /dev/null
adb wait-for-device
sleep 3
if [ "$(adb shell id -u | tr -d '\r')" != 0 ]; then
  echo "This Android lets nobody be root, and stays a phone"
  exit 0
fi
files=$(adb shell 'ls /vendor/etc/permissions/*.xml /system/etc/permissions/*.xml 2> /dev/null' | tr -d '\r')
file=$(grep -m1 -E 'hardware|software' <<< "$files")
adb shell cat "$file" > permissions.xml
tv='<feature name="android.software.leanback"/><feature name="android.hardware.type.television"/>'
python3 - "$tv" <<'PY'
import pathlib
import sys
file = pathlib.Path("permissions.xml")
text = file.read_text()
assert text.count("</permissions>") == 1, text[:400]
file.write_text(text.replace("</permissions>", sys.argv[1] + "</permissions>"))
PY
adb push permissions.xml /data/local/tmp/permissions.xml > /dev/null
adb shell "chmod 644 /data/local/tmp/permissions.xml
  chcon \$(ls -Z $file | cut -d' ' -f1) /data/local/tmp/permissions.xml
  mount -o bind /data/local/tmp/permissions.xml $file
  setprop sys.boot_completed 0
  stop
  start"
for _ in $(seq 120); do
  sleep 2
  [ "$(adb shell getprop sys.boot_completed 2> /dev/null | tr -d '\r')" = 1 ] && break
done
sleep 10
echo "A television now: $(adb shell pm has-feature android.software.leanback | tr -d '\r')"
