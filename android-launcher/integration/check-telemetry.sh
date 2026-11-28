#!/bin/sh
# Usage: sh check-telemetry.sh /path/to/patched/k5-rc8/1.5/hotspot.sh
# Exercise the real producer decision loop with test-owned USB/sysfs and mocks.
set -e
source_file=$(cd "$(dirname "$1")" && pwd)/$(basename "$1")
test_path=$PATH
work=$(mktemp -d)
trap 'rm -rf "$work"' EXIT
cd "$work"
mkdir -p usb modules network state
DL3_LIB_ONLY=1
. "$source_file"
PATH=$test_path
export PATH
USB=$work/usb
STATE=$work/state
# Extract the loop only. Redirect its two absolute existence checks into fixtures.
# Boot, hardware setup and network operation functions are never invoked by this test.
{
    echo 'fixture_loop() {'
    sed -n '/^    find_usb || :$/,/^}/p' "$source_file" |
        sed 's:/sys/module/:$work/modules/:g; s:/sys/class/net/:$work/network/:g'
} > "$work/fixture-loop"
. "$work/fixture-loop"
# Use the actual upstream health predicates. Only the process/IP observations are mocked.
sed -n '/^maintain_ap() {$/,/^}/p' "$source_file" |
    sed 's/^maintain_ap() {/upstream_maintain_ap() {/' > "$work/maintain"
. "$work/maintain"
clock=100
uptime_seconds() { SECONDS_UP=$clock; }
setprop() {
    [ "$#" = 2 ] && [ "$1" = sys.kp.dl3_ap_state ] || exit 82
    [ "$refuse" != 1 ] || return 1
    echo "$2" >> "$work/events"
}
status() { :; }
log() { :; }
sync_state() { :; }
stop_ap() { READY=0; DH=; HA=; }
prepare_driver() { return 0; }
# Existing AX removal checkpoint uses only these two BusyBox filesystem operations.
BB=fixture_busybox
fixture_busybox() {
    case "$1" in rm) shift; rm "$@";; sync) :;; *) return 1;; esac
}
owned_driver() { return 0; }
owns_port() { [ "$owns" = 1 ]; }
child_alive() {
    case "$2" in hostapd) [ "$hostapd" = 1 ];; dnsmasq) [ "$dhcp" = 1 ];; *) return 1;; esac
}
wlan_has_ip() { [ "$has_ip" = 1 ]; }
# Prevent a restart after a failed check from interacting with real network state.
get_ap_profile() { return 1; }
maintain_ap() { READY=$health_ready; upstream_maintain_ap; }
ax_check_healthy() { :; }
# Terminate the fixture subprocess at the first sleep. No real polling or DHCP.
sleep() { echo "$AP_WAIT_REINSERT" > "$work/reinsert"; exit 0; }
expect_last() { test "$(tail -1 "$work/events")" = "$1"; }
reset() {
    AP_LAST=; AP_OBSERVED=; AP_PUBLISHED_AT=0; AP_CLEANUP=0
    AX_HELD=0; AX_TRIAL=idle; AP_WAIT_REINSERT=0; AX_SEEN=0; AX_PENDING=$work/pending; previous=; attempts=0; delay=1; HA=; DH=
    owns=1; hostapd=1; dhcp=1; has_ip=1; health_ready=1; READY=0; refuse=0
}
sample() { : > "$work/events"; (fixture_loop); expect_last "$clock $1"; }
reset
sample unrecognized
mkdir "$USB/port"
echo 1234 > "$USB/port/idVendor"; echo 5678 > "$USB/port/idProduct"
sample unrecognized
echo 0bda > "$USB/port/idVendor"; echo b812 > "$USB/port/idProduct"
echo Other > "$USB/port/manufacturer"; echo Example > "$USB/port/product"
sample unrecognized
AX_HELD=1; sample replug
AX_SEEN=1; AX_ABSENT_SINCE=89; ax_absent
test "$AX_HELD:$AP_WAIT_REINSERT" = "0:1"
sample replug
AX_HELD=1
echo b831 > "$USB/port/idProduct"; sample replug
AX_HELD=0
mkdir "$work/modules/8851bu"
sample ready
test "$(cat "$work/reinsert")" = 0
health_ready=0; sample stopped
health_ready=1; hostapd=0; sample failed
hostapd=1; dhcp=0; sample failed
dhcp=1; has_ip=0; sample failed
has_ip=1; owns=0; sample stopped
find_usb
boot_id=fixture
echo 'fixture 1' > "$STATE/load-8851bu"
if load_driver; then exit 1; fi
expect_last '100 driver'
finish_service 1; expect_last '100 driver'
reset
publish_ap_state ready
finish_service 0; expect_last '100 stopped'
publish_ap_state waiting
finish_service 1; expect_last '100 failed'
: > "$work/events"
reset
publish_ap_state ready
clock=110; publish_ap_state ready
clock=160; publish_ap_state ready
clock=161; publish_ap_state replug
publish_ap_state 'arbitrary sensitive text'
clock=162; refuse=1; publish_ap_state failed
refuse=0; publish_ap_state failed
expected=$(printf '100 ready\n160 ready\n161 replug\n162 failed')
test "$(cat "$work/events")" = "$expected"
echo 'OK: producer USB, hold, AP health, lifecycle, driver, heartbeat, privacy and retry assertions'
