#!/bin/bash
# Works with an already installed debug build. Takes no action on a physical device.
set -euo pipefail
device=${ANDROID_SERIAL:?Choose an emulator serial}
[[ $device == emulator-* ]] || exit 2
out=${1:-.scratch/screens}
mkdir -p "$out"
for page in ${PAGES:-Today Plan Flight}; do
  for i in ${DESIGNS:-0 1 2 3 4 5 6 7 8 9 10 11}; do
    dest=$out/$i-$page
    scene=$page
    change=false
    sample=true
    if [[ $page == Manual ]]; then scene=Add; sample=false; fi
    if [[ $page == Changed ]]; then scene=Flight; change=true; fi
    adb -s "$device" shell am start -W -n dev.viaggio/.MainActivity --ei design "$i" --es page "$scene" --ez sample "$sample" --ez changed "$change" -f 0x10008000 >/dev/null
    sleep "${SETTLE:-1.3}"
    adb -s "$device" exec-out screencap -p >"$dest.png"
    magick "$dest.png" -resize "${WIDTH:-460}x" -quality 94 "$dest.webp"
    echo "Captured $dest"
  done
done
