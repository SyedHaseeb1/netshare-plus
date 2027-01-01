# Runs as root: a Wi-Fi Direct network like the Android app's, next to the computer's own Wi-Fi.
#   sh -c "<this file>" netshare <wifi card> <name> <frequency in MHz>
# The password is the first line of standard input, because command lines are logged by the system.
# Prints "ready <device>" and stays up until another line (or the end) arrives.
set -u
card=$1 name=$2 frequency=$3
read -r password || exit 1
address=192.168.49.1
unmanaged=/run/NetworkManager/conf.d/90-netshare.conf
quiet=/etc/dbus-1/system.d/netshare.conf
service=fi.w1.wpa_supplicant1
p2p=$service.Interface.P2PDevice
tmp=$(mktemp -d) || exit 1
dev= group= dhcp= parent=

fail() { echo "error: $*"; exit 1; }
call() { busctl --system call $service "$@" 2>&1; }
path_of() { out=$(call /fi/w1/wpa_supplicant1 $service GetInterface s "$1") && echo "$out" | cut -d'"' -f2; }
broadcasting() { iw dev "$dev" info 2>/dev/null | grep -q channel; }
reload_messages() {
    busctl --system call org.freedesktop.DBus /org/freedesktop/DBus org.freedesktop.DBus ReloadConfig >/dev/null 2>&1
}
# NetworkManager removes, at once, a hotspot it did not ask for. It learns of one from this
# message, so the message is held back while ours starts.
hide_start() {
    printf '<busconfig><policy context="mandatory">\n<deny send_type="signal" send_interface="%s" send_member="GroupStarted"/>\n</policy></busconfig>\n' $p2p >"$quiet" &&
        reload_messages && sleep 1
}
show_start() { [ -e "$quiet" ] && rm -f "$quiet" && reload_messages; }

cleanup() {
    show_start
    [ -n "$dhcp" ] && kill "$dhcp" 2>/dev/null
    command -v remove_portal >/dev/null && remove_portal
    if [ -n "$dev" ]; then
        own=$(path_of "$dev") && call "$own" $p2p Disconnect >/dev/null
        iw dev "$dev" del 2>/dev/null
    fi
    [ -n "$group" ] && call "$parent" $p2p RemovePersistentGroup o "$group" >/dev/null
    rm -f "$unmanaged" && nmcli general reload conf >/dev/null 2>&1
    rm -rf "$tmp"
}
trap cleanup EXIT
trap 'exit 0' INT TERM HUP

show_start # left over from a run that did not end properly
for old in /sys/class/net/p2p-"$card"-*; do
    [ -e "$old" ] && iw dev "${old##*/}" del 2>/dev/null
done

# NetworkManager must not configure the new device either.
mkdir -p "${unmanaged%/*}" &&
    printf '[keyfile]\nunmanaged-devices=interface-name:p2p-%s-*\n' "$card" >"$unmanaged" &&
    nmcli general reload conf >/dev/null 2>&1 || fail "cannot tell NetworkManager to stay away"

parent=$(path_of "$card") || fail "wpa_supplicant does not know $card"
out=$(call "$parent" $p2p AddPersistentGroup 'a{sv}' 3 ssid s "$name" psk s "$password" mode i 3) ||
    fail "cannot describe the network: $out"
group=$(echo "$out" | cut -d'"' -f2)

hide_start || fail "cannot hold back the start message"
before=" $(ls /sys/class/net | tr '\n' ' ') "
out=$(call "$parent" $p2p GroupAdd 'a{sv}' 2 persistent_group_object o "$group" frequency i "$frequency") ||
    fail "cannot start the hotspot: $out"
tries=0
until [ -n "$dev" ] && broadcasting; do
    for candidate in $(ls /sys/class/net); do
        case $before in *" $candidate "*) ;; *) case $candidate in p2p-*) dev=$candidate ;; esac ;; esac
    done
    [ $tries -lt 100 ] || fail "the hotspot never started broadcasting"
    tries=$((tries + 1))
    sleep 0.1
done
show_start

ip addr flush dev "$dev"
ip addr add $address/24 dev "$dev" && ip link set "$dev" up || fail "cannot set the hotspot's address"

# portal-begin
# Every name leads here and plain web requests go to the proxy's port, so a device that joins
# gets its system's "sign in to network" page, which the proxy answers with the setup page.
# Devices using the proxy are not affected: their names are looked up on this computer.
portal_rules() {
    command -v nft >/dev/null 2>&1 && nft -f - <<EOF
table ip netshare_portal
delete table ip netshare_portal
table ip netshare_portal {
    chain web {
        type nat hook prerouting priority dstnat;
        iifname "$dev" tcp dport 80 redirect to :8282
    }
}
EOF
}
remove_portal() { command -v nft >/dev/null 2>&1 && nft delete table ip netshare_portal 2>/dev/null; }

start_dnsmasq() {
    dnsmasq --keep-in-foreground --conf-file=/dev/null --bind-dynamic --interface="$dev" \
        --dhcp-range=192.168.49.10,192.168.49.200,1h --dhcp-option=option:router,$address \
        --dhcp-leasefile="$tmp/leases" --pid-file="$tmp/dnsmasq.pid" "$@" </dev/null >"$tmp/dhcp.log" 2>&1 &
    dhcp=$!
    sleep 2
    kill -0 "$dhcp" 2>/dev/null
}

# Without the portal (no nft, or the name port is taken) the hotspot still works as before.
serve_addresses() {
    portal=on
    if portal_rules && start_dnsmasq --port=53 --except-interface=lo --no-resolv --no-hosts \
        --address=/#/$address --dhcp-option=option:dns-server,$address; then
        return
    fi
    portal=off
    remove_portal
    start_dnsmasq --port=0 --dhcp-option=option:dns-server,1.1.1.1 ||
        fail "cannot hand out addresses: $(tail -n 1 "$tmp/dhcp.log")"
}
# portal-end
serve_addresses
broadcasting || fail "the hotspot went off after starting"

echo "ready $dev"
read -r _ || true
