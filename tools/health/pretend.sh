#!/bin/bash
# pretend.sh <folder> pretend|capture: what has to stand before the emulator starts. "pretend" makes the pretend
# services' certificates, starts them (pretend.py) and prints the emulator's flag for their name server; "capture"
# prints the flag for a record of everything that goes over its network. What it prints goes into $GITHUB_ENV.
set -euo pipefail
folder=$1 what=$2
here=$(cd "$(dirname "$0")" && pwd)
if [ "$what" = capture ]; then
  echo "EMULATOR_FLAGS=-tcpdump $folder/network.pcap"
  echo "SUPERNOVA_CAPTURE=$folder/network.pcap"
  exit 0
fi
made=$folder/pretend
mkdir -p "$made"
names=$(python3 -c "import sys; sys.path.insert(0, '$here'); import pretend
print(','.join('DNS:' + name for name in pretend.SERVICES))")
# An authority of its own for these tests, which only the emulator and only the debug app are told to trust
openssl req -x509 -newkey rsa:2048 -nodes -days 30 -subj "/CN=Supernova pretend services" \
  -addext basicConstraints=critical,CA:TRUE -keyout "$made/authority.key" -out "$made/authority.pem" 2> /dev/null
openssl req -newkey rsa:2048 -nodes -subj "/CN=pretend.example" -keyout "$made/server.key" \
  -out "$made/server.csr" 2> /dev/null
printf 'subjectAltName=%s\nextendedKeyUsage=serverAuth\n' "$names" > "$made/server.ext"
openssl x509 -req -in "$made/server.csr" -CA "$made/authority.pem" -CAkey "$made/authority.key" -CAcreateserial \
  -days 29 -extfile "$made/server.ext" -out "$made/server.pem" 2> /dev/null
# The pictures are drawn with Pillow, which the system's own Python has on GitHub's machines
python=$(command -v python3)
"$python" -c "import PIL" 2> /dev/null || python=/usr/bin/python3
sudo -b "$python" "$here/pretend.py" --certificate "$made/server.pem" --key "$made/server.key" \
  > "$made/said.txt" 2>&1 < /dev/null
for _ in $(seq 40); do
  grep -q ready "$made/said.txt" && break
  sleep 0.5
done
grep -q ready "$made/said.txt" || { cat "$made/said.txt" >&2; exit 1; }
echo "EMULATOR_FLAGS=-dns-server 127.0.0.77"
echo "SUPERNOVA_AUTHORITY=$made/authority.pem"
