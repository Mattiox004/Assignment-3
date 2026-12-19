#!/usr/bin/env bash
# Installs the app on the running emulator, runs the tests and collects the screenshots.
set -euo pipefail
APP=org.secuso.privacyfriendlyfoodtracker
mkdir -p risultati
adb install -r "$(find app/build/outputs/apk/debug -name '*.apk' | head -1)"
adb install -r "$(find app/build/outputs/apk/androidTest -name '*.apk' | head -1)"
adb shell am instrument -w "$APP.test/androidx.test.runner.AndroidJUnitRunner" | tee risultati/test.txt
adb pull "/sdcard/Android/data/$APP/files/." risultati/ || true
adb logcat -d > risultati/logcat.txt
# "am instrument" exits with 0 even when tests fail
grep -q '^OK (' risultati/test.txt
