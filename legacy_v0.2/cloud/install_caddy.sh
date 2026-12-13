#!/usr/bin/env bash
# Installs Caddy from its official Debian/Ubuntu package repository.
set -euo pipefail
sudo apt-get update
sudo apt-get install -y debian-keyring debian-archive-keyring apt-transport-https curl gnupg
sudo install -d -m 0755 /etc/apt/keyrings
curl -1sLf 'https://dl.cloudsmith.io/public/caddy/stable/gpg.key' | sudo gpg --dearmor -o /etc/apt/keyrings/caddy-stable.gpg
sudo chmod 0644 /etc/apt/keyrings/caddy-stable.gpg
curl -1sLf 'https://dl.cloudsmith.io/public/caddy/stable/debian.deb.txt' | sudo tee /etc/apt/sources.list.d/caddy-stable.list
sudo apt-get update
sudo apt-get install -y caddy
echo 'Caddy installed. Configure /etc/caddy/Caddyfile with your real domain, then: sudo systemctl reload caddy'
