#!/bin/bash
# heaps.sh <folder>: searches each heap the walk saved for pages kept after they closed (LeakCanary's own finder).
set -euo pipefail
out=$1
curl -sfL -o shark.zip https://github.com/square/leakcanary/releases/download/v2.14/shark-cli-2.14.zip
echo "4a1022a4610fd6a4a1306b264f95985c4210e169e2bd4b0ad19bbdcc16d6beef  shark.zip" | sha256sum -c
unzip -q shark.zip
mkdir -p "$out/heaps"
python3 -c "import json;[print(d['file'],d['after'].replace(' ','-')) for d in json.load(open('$out/walk.json'))['dumps']]" |
while read -r file page; do
  name=$(basename "$file" .hprof)-$page
  adb pull -q "$file" heap.hprof < /dev/null > /dev/null || continue
  timeout 300 shark-cli-2.14/bin/shark-cli --hprof heap.hprof analyze > "$out/heaps/$name.txt" 2>&1 < /dev/null || true
  adb shell rm "$file" < /dev/null
  grep -m2 -A1 'APPLICATION LEAKS' "$out/heaps/$name.txt" || echo "$name: see its file"
done
