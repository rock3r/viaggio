#!/bin/bash
# This smoke test uses a disposable, loopback-only service and the installed debug test APK.
set -euo pipefail
device=${ANDROID_SERIAL:?Choose an emulator serial}
[[ $device == emulator-* ]] || exit 2
export VIAGGIO_KEY=$(openssl rand -hex 16)
node service/api.mjs &
server=$!
trap 'kill "$server" 2>/dev/null || true' EXIT
sleep 1
kill -0 "$server"
adb -s "$device" reverse --no-rebind tcp:8714 tcp:8714
trap 'adb -s "$device" reverse --remove tcp:8714; kill "$server" 2>/dev/null || true' EXIT
printf '%s\n' '{"jsonrpc":"2.0","id":0,"method":"initialize","params":{"protocolVersion":"2025-06-18","capabilities":{},"clientInfo":{"name":"smoke","version":"1"}}}' '{"jsonrpc":"2.0","method":"notifications/initialized"}' '{"jsonrpc":"2.0","id":1,"method":"tools/call","params":{"name":"get_flight","arguments":{}}}' | node service/mcp.mjs | grep 'NH 208'
result=$(adb -s "$device" shell am instrument -w -e pairingKey "$VIAGGIO_KEY" dev.viaggio.test/androidx.test.runner.AndroidJUnitRunner)
echo "$result"
grep -q 'OK (' <<<"$result"
curl -fsS -H "Authorization: Bearer $VIAGGIO_KEY" http://127.0.0.1:8714/v1/trip | grep -q 'Kamakura'
echo "Received the Android booking via REST."
