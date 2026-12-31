# Runs as root: sends all of this computer's traffic through the phone's proxy.
#   sh -c "<this file>" netshare <tunnel program> <phone address> <port>
# Stays up until a line (or the end) arrives on standard input, so a closed or crashed app
# disconnects by itself. The routes and DNS settings disappear with the tunnel device.
set -u
bin=$1 host=$2 port=$3
dev=netshare0
tmp=$(mktemp -d) || exit 1
pid= mounted=

cleanup() {
    [ -n "$mounted" ] && umount "$mounted"
    [ -n "$pid" ] && kill "$pid" 2>/dev/null && wait "$pid"
    rm -rf "$tmp"
}
trap cleanup EXIT
trap 'exit 0' INT TERM HUP

fail() { echo "error: $*"; exit 1; }

route=$(ip -4 route get "$host" 2>/dev/null) || fail "cannot reach $host"
case $route in *" via "*) fail "the phone at $host is not on this network" ;; esac
ip link show "$dev" >/dev/null 2>&1 && fail "already connected"

cat > "$tmp/tunnel.yml" <<CONFIG
tunnel:
  name: $dev
  mtu: 8500
  ipv4: 198.18.0.1
  ipv6: 'fc00::1'
socks5:
  address: $host
  port: $port
  udp: 'udp'
CONFIG
"$bin" "$tmp/tunnel.yml" </dev/null >"$tmp/log" 2>&1 &
pid=$!

tries=0
until ip -4 addr show dev "$dev" 2>/dev/null | grep -q 198.18.0.1; do
    kill -0 "$pid" 2>/dev/null && [ $tries -lt 50 ] || fail "the tunnel did not start: $(tail -n 2 "$tmp/log")"
    tries=$((tries + 1))
    sleep 0.1
done
ip link set "$dev" up

# Two halves of the internet are more specific than "default", which stays untouched.
ip route add 0.0.0.0/1 dev "$dev" && ip route add 128.0.0.0/1 dev "$dev" || fail "cannot add routes (is a VPN on?)"
# The phone's proxy is IPv4 only, so IPv6 must not slip past it.
ip -6 route add ::/1 dev "$dev" 2>/dev/null
ip -6 route add 8000::/1 dev "$dev" 2>/dev/null

# Names are looked up through the tunnel, not by a server on the local network.
printf 'nameserver 1.1.1.1\nnameserver 8.8.8.8\n' > "$tmp/resolv.conf"
chmod 644 "$tmp/resolv.conf"
if systemctl is-active --quiet systemd-resolved 2>/dev/null; then
    resolvectl dns "$dev" 1.1.1.1 8.8.8.8 && resolvectl domain "$dev" '~.' || fail "cannot set DNS"
else
    target=$(readlink -f /etc/resolv.conf)
    mount --bind "$tmp/resolv.conf" "$target" || fail "cannot set DNS"
    mounted=$target
fi

echo ready
read -r _ || true
