#!/bin/sh
# emulator.sh runs the example in the Android emulator that is open: the question, a push with the app open, and
# a tap with the app in the background and closed. adb gives the pushes to the receiver of Google in the app, so
# it needs no Firebase project. The image of the emulator must be "Google APIs" (not "Google Play"), for adb root.
#
#   scripts/emulator.sh
#   APP=<application id> scripts/emulator.sh     another app that is installed there already
#   FIREBASE=real scripts/emulator.sh            the app has a real project: the token must come too

set -eu

cd "$(dirname "$0")/.."

adb="${ANDROID_HOME:?set ANDROID_HOME}/platform-tools/adb"
app="${APP:-clowk.onebillion.example}"

if [ -z "${APP:-}" ]; then
  ./gradlew -q :example:installDebug
fi

./gradlew -q :example-tests:assembleDebug

"$adb" install -r -t example-tests/build/outputs/apk/debug/example-tests-debug.apk > /dev/null
"$adb" root > /dev/null
"$adb" wait-for-device

# Each run starts with nobody asked.
"$adb" shell pm clear "$app" > /dev/null

count=0

while true; do
  count=$((count + 1))

  "$adb" shell "am broadcast -a com.google.android.c2dm.intent.RECEIVE \
    -n $app/com.google.firebase.iid.FirebaseInstanceIdReceiver \
    --es google.message_id test-$$-$count --es from 123456789012 --es gcm.n.e 1 --es gcm.n.tag bill \
    --es gcm.n.title 'Conta de luz' --es gcm.n.body 'Vence amanhã' --es bill_id b_1" > /dev/null 2>&1 || true

  sleep 4
done &

pusher=$!

trap 'kill $pusher' EXIT

result="$("$adb" shell am instrument -w -e app "$app" -e firebase "${FIREBASE:-none}" \
  clowk.onebillion.example.tests/androidx.test.runner.AndroidJUnitRunner)"

echo "$result"

"$adb" logcat -d -s System.out:I | grep "SCREEN:" | tail -n 8 || true

case "$result" in
  *"OK ("*) ;;
  *) exit 1 ;;
esac
