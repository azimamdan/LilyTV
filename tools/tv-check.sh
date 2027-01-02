#!/usr/bin/env bash
# Installs LilyTV Test on a TV and measures it with the method of docs/spec.md, section 10.
# The output has no device data, so it can go in a ticket.
#
#   tools/tv-check.sh install     sign build/outputs, install the APK with its .dm, show the compile state
#   tools/tv-check.sh start       median of 10 starts from fully stopped
#   tools/tv-check.sh memory      median of 5 readings, LilyTV Test and Projectivy
#   tools/tv-check.sh frames      late frames during focus movement
#
# ANDROID_SERIAL selects the TV. Give the permission for "Continue watching" in Android settings first, or with
# "adb shell pm grant io.github.azimamdan.lilytv.test android.permission.READ_TV_LISTINGS".
# LILYTV_TEST_KEY is a keystore outside the repository, LILYTV_TEST_KEY_PASSWORD_FILE is its password.
set -euo pipefail

app=io.github.azimamdan.lilytv.test
activity=$app/io.github.azimamdan.lilytv.HomeActivity
projectivy=com.spocky.projengmenu
sdk=${ANDROID_HOME:-$HOME/Android/Sdk}
tv() { "$sdk/platform-tools/adb" shell "$@"; }
median() { sort -n | awk '{ v[NR] = $1 } END { print (NR % 2) ? v[(NR + 1) / 2] : (v[NR / 2] + v[NR / 2 + 1]) / 2 }'; }
# Home first: a start that ends after a few seconds counts as failed, and three of them open the safe screen.
stop_app() { tv "input keyevent HOME; sleep 1; am force-stop $app"; }
open_app() { tv am start -W -n $activity; }

install() {
    local out work signer
    out=$(dirname "$0")/../app/build/outputs/apk/release
    work=$(mktemp -d)
    trap "rm -rf '$work'" EXIT
    signer=$(ls -d "$sdk"/build-tools/*/apksigner | sort -V | tail -1)
    "$signer" sign --ks "$LILYTV_TEST_KEY" --ks-pass "file:$LILYTV_TEST_KEY_PASSWORD_FILE" \
        --out "$work/app.apk" "$out/app-release-unsigned.apk"
    # Android 12 and later use folder 0, Android 10 and 11 use folder 1.
    cp "$out/baselineProfiles/0/app-release-unsigned.dm" "$work/app.dm"
    echo "APK: $(stat -c %s "$work/app.apk") bytes"
    "$sdk/platform-tools/adb" install-multiple --no-incremental -r "$work/app.apk" "$work/app.dm"
    compile_state
}

compile_state() {
    tv dumpsys package dexopt | grep -A4 "\[$app\]" | grep -oE '\[?(status|reason)=[^] ]+' || echo "no compile state"
}

# A start without the report "Fully drawn" is a fault: the rows did not come.
start() {
    local first=() ready=() missing=0 since time line i
    for i in $(seq 10); do
        stop_app
        sleep 2
        since=$(tv date +%s.000)
        time=$(open_app | awk '/TotalTime/ { print $2 }')
        sleep 1
        line=$(tv logcat -d -b main -T "$since" -s ActivityTaskManager | grep "Fully drawn $app" | tail -1 || true)
        first+=("$time")
        [[ $line ]] || { echo "Start $i: the rows did not come" >&2; missing=$((missing + 1)); continue; }
        ready+=("$(sed -E 's/.*\+(([0-9]+)s)?([0-9]+)ms.*/\2 \3/' <<< "$line" |
            awk '{ print NF == 2 ? $1 * 1000 + $2 : $1 }')")
    done
    echo "Start, first frame: ${first[*]} ms, median $(printf '%s\n' "${first[@]}" | median)"
    echo "Start, item in focus: ${ready[*]} ms, median $(printf '%s\n' "${ready[@]}" | median)"
    echo "Starts without rows: $missing"
}

# All processes of one app, in MB.
pss() {
    tv dumpsys meminfo "$1" | awk '/TOTAL PSS:/ { sum += $3 } END { printf "%.1f\n", sum / 1024 }'
}

# One movement through both rows loads all pictures and the drawing buffers.
memory() {
    local readings
    stop_app
    open_app > /dev/null
    sleep 5
    move 1
    sleep 5
    readings=$(for _ in 1 2 3 4 5; do pss $app; sleep 2; done)
    echo "Memory LilyTV Test:" $readings "MB, median $(median <<< "$readings")"
    tv input keyevent HOME
    sleep 10
    readings=$(for _ in 1 2 3 4 5; do pss $projectivy; sleep 2; done)
    echo "Memory Projectivy:" $readings "MB, median $(median <<< "$readings")"
}

# Right and left through the titles, down, right and left through the apps, up. $1 is the number of rounds.
move() {
    tv "press() { n=\$2; while [ \$n -gt 0 ]; do cmd input keyevent \$1; sleep 0.15; n=\$((n - 1)); done; }
        for i in \$(seq $1); do press 22 9; press 21 9; press 20 1; press 22 11; press 21 11; press 19 1; done"
}

frames() {
    stop_app
    open_app > /dev/null
    sleep 5
    tv dumpsys gfxinfo $app reset > /dev/null
    move 3
    echo "Frames:"
    tv dumpsys gfxinfo $app | grep -E 'Total frames|Janky frames|percentile|Number ' | grep -v gpu
}

case ${1:-} in
    install | start | memory | frames) "$1" ;;
    *) sed -n '2,14p' "$0"; exit 2 ;;
esac
