#!/bin/bash
# Run only on a disposable phone emulator. The app and its test APK must be installed.
set -euo pipefail
device=${ANDROID_SERIAL:?Choose a disposable emulator}
[[ $device == emulator-* ]] || exit 2
out=${1:-.scratch/frames}
bridge() { adb -s "$device" "$@"; }
for layout in ${LAYOUTS:-portrait landscape foldable tablet}; do
  case "$layout" in
    portrait) size=720x1616; density=280 ;;
    landscape) size=1616x720; density=280 ;;
    foldable) size=1260x1052; density=240 ;;
    tablet) size=1680x1120; density=224 ;;
    *) exit 2 ;;
  esac
  mkdir -p "$out/$layout"
  bridge shell "wm size $size; wm density $density; settings put global animator_duration_scale 1; settings put global window_animation_scale 0; settings put global transition_animation_scale 0"
  sleep 2
  testclass=MotionCapture
  if [[ ${SCENE:-tour} == encore ]]; then testclass=EncoreCapture; fi
  for id in ${DESIGNS:-9 1 6 3 2 7 4 10 8}; do
    spec=${SCENE:-tour}-$id
    folder="$out/$layout/$spec"
    if [[ -e "$folder/done" ]]; then continue; fi
    echo "$(date +%H:%M:%S)  $layout  $spec"
    mkdir -p "$folder"
    bridge shell am instrument -w -e class "dev.viaggio.$testclass" -e film "$spec" dev.viaggio.test/androidx.test.runner.AndroidJUnitRunner > "$folder/log"
    if ! grep -q 'OK (1 test)' "$folder/log"; then
      head -10 "$folder/log"
      continue
    fi
    bridge exec-out run-as dev.viaggio tar -cf - -C "files/motion/$spec" . | tar -xf - -C "$folder"
    [[ -e "$folder/0000.png" ]] || exit 3
    touch "$folder/done"
  done
done
