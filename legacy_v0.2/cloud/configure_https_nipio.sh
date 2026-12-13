#!/usr/bin/env bash
# Configure Caddy HTTPS using a free nip.io hostname derived from the VM public IPv4.
set -euo pipefail
if [[ $# -ne 1 ]]; then echo "Usage: sudo bash configure_https_nipio.sh PUBLIC_IPV4" >&2; exit 2; fi
IP="$1"
if ! python3 - "$IP" <<'PYIP'
import ipaddress,sys
ipaddress.IPv4Address(sys.argv[1])
PYIP
then echo "Invalid IPv4 address" >&2; exit 2; fi
DOMAIN="${IP}.nip.io"
sudo install -d -m 0755 /etc/caddy
sudo tee /etc/caddy/Caddyfile >/dev/null <<EOF
${DOMAIN} {
    encode zstd gzip
    reverse_proxy 127.0.0.1:3000
    header {
        -Server
        X-Content-Type-Options nosniff
        Referrer-Policy no-referrer
    }
}
EOF
sudo systemctl enable --now caddy
sudo systemctl reload caddy
printf '
Configured host: https://%s
' "$DOMAIN"
printf 'Ensure OCI and Ubuntu firewalls allow TCP 80 and 443, and gateway/model ports 3000/8081 remain closed publicly.
'
