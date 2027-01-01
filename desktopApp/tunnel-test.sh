#!/bin/sh
# End to end test of the Linux tunnel, without admin rights and without touching this
# computer's network: a "computer" and a "phone" in two private network namespaces.
#   ./gradlew :desktopApp:tunnelTest
if [ "${1-}" != inside ]; then exec unshare --user --map-root-user --net --mount sh "$0" inside "$@"; fi
shift
script=$1 bin=$2 classpath=$3 java=$4
work=$(mktemp -d)
phone= web= tunnel= portal=
trap 'exec 3>&-; kill $portal $tunnel $web $phone 2>/dev/null; rm -rf "$work"' EXIT
failed() { echo "FAILED: $*"; cat "$work"/*.log 2>/dev/null; exit 1; }
wait_for() { n=0; until grep -q "$1" "$2" 2>/dev/null; do n=$((n + 1)); [ $n -lt 100 ] || failed "no '$1' in time"; sleep 0.1; done; }

unshare --net sleep 120 & phone=$!
sleep 0.3
ip link set lo up
ip link add pc type veth peer name ph && ip link set ph netns $phone || failed "cannot build the network"
ip addr add 192.168.49.2/24 dev pc && ip link set pc up && ip route add default via 192.168.49.1
nsenter -t $phone -n sh -c 'ip link set lo up; ip addr add 192.168.49.1/24 dev ph; ip addr add 203.0.113.1/32 dev lo; ip link set ph up'
nsenter -t $phone -n "$java" -cp "$classpath" app.netshareplus.desktop.PhoneSimulatorKt >"$work/phone.log" 2>&1 & web=$!
wait_for "phone ready" "$work/phone.log"

ask() { curl -s -m 10 http://203.0.113.1/; }
before=$(ask); [ "$before" = 192.168.49.2 ] || failed "no direct path to start with: '$before'"
resolv_before=$(cat /etc/resolv.conf)

mkfifo "$work/in"
sh -c "$(cat "$script")" netshare "$bin" 192.168.49.1 8282 <"$work/in" >"$work/tunnel.log" 2>&1 & tunnel=$!
exec 3>"$work/in"
wait_for '^ready$' "$work/tunnel.log"
during=$(ask); [ -n "$during" ] && [ "$during" != 192.168.49.2 ] || failed "not through the proxy: '$during'"
grep -q 'nameserver 1.1.1.1' /etc/resolv.conf || failed "DNS not set"
echo "connected: the web server saw $during"

exec 3>&-   # what happens when the app closes or crashes
wait $tunnel; tunnel=
ip link show netshare0 >/dev/null 2>&1 && failed "tunnel device left behind"
[ "$(ask)" = 192.168.49.2 ] || failed "direct path not restored"
[ "$(cat /etc/resolv.conf)" = "$resolv_before" ] || failed "DNS not restored"
echo "disconnected: routes and DNS restored"

# A phone that is not on this network must be refused without changing anything.
out=$(sh -c "$(cat "$script")" netshare "$bin" 8.8.8.8 8282 </dev/null 2>&1) && failed "accepted a far address"
case $out in *"not on this network"*) ;; *) failed "wrong message: $out" ;; esac
# The same again through the app's client code. Its counters need this network's /sys.
mount -t sysfs sysfs /sys || failed "cannot mount /sys"
timeout 90 "$java" -Duser.home="$work" -cp "$classpath" app.netshareplus.desktop.ClientCheckKt >"$work/client.log" 2>&1 || failed "app client"
grep '^app ' "$work/client.log"
# The hotspot's captive portal, on the "phone" side standing in for the hotspot: any name must
# lead to it, and a device's plain web check must get the setup page.
hotspot=$(dirname "$script")/hotspot.sh
{
    echo 'dev=ph address=192.168.49.1 dhcp= tmp=$1'
    echo 'fail() { echo "error: $*"; exit 1; }'
    # Only root exists in this test's user namespace, so dnsmasq must not try to switch user or group.
    echo 'dnsmasq() { exec "$(command -v dnsmasq)" --user= --group= "$@"; }'
    sed -n '/^# portal-begin/,/^# portal-end/p' "$hotspot"
    echo 'serve_addresses; echo "portal $portal"; sleep 60'
} >"$work/portal.sh"
nsenter -t $phone -n sh "$work/portal.sh" "$work" >"$work/portal.log" 2>&1 & portal=$!
wait_for '^portal on' "$work/portal.log"
[ "$(dig +short +time=3 @192.168.49.1 connectivitycheck.gstatic.com)" = 192.168.49.1 ] || failed "a name does not lead to the portal"
curl -s -m 10 http://192.168.49.1/generate_204 | grep -q '<h1>NetShare+</h1>' || failed "the web check did not get the page"
echo "PASSED"
