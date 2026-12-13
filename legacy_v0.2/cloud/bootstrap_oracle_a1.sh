#!/usr/bin/env bash
# First boot for Oracle Cloud Always Free Ubuntu 24.04 ARM64 (A1).
# Run as ubuntu: sudo bash bootstrap_oracle_a1.sh
set -euo pipefail
APP_USER="${SUDO_USER:-$USER}"
APP_DIR="/opt/katia"
MODEL_DIR="$APP_DIR/models"
LLAMA_DIR="$APP_DIR/llama.cpp"

if [[ "$(uname -m)" != "aarch64" ]]; then
  echo "ERROR: This script expects ARM64/aarch64. Current architecture: $(uname -m)" >&2
  exit 1
fi

sudo apt-get update
sudo DEBIAN_FRONTEND=noninteractive apt-get install -y --no-install-recommends \
  build-essential cmake git curl ca-certificates python3 openssl unzip
sudo install -d -o "$APP_USER" -g "$APP_USER" "$APP_DIR" "$MODEL_DIR"

if [[ ! -d "$LLAMA_DIR/.git" ]]; then
  git clone --depth 1 https://github.com/ggml-org/llama.cpp.git "$LLAMA_DIR"
fi
cmake -S "$LLAMA_DIR" -B "$LLAMA_DIR/build" \
  -DCMAKE_BUILD_TYPE=Release -DGGML_NATIVE=OFF -DGGML_OPENMP=ON
cmake --build "$LLAMA_DIR/build" --config Release -j2 --target llama-server

MODEL="$MODEL_DIR/Qwen3-1.7B-Q4_K_M.gguf"
if [[ ! -s "$MODEL" ]]; then
  curl -fL --retry 5 --retry-delay 3 \
    "https://huggingface.co/ggml-org/Qwen3-1.7B-GGUF/resolve/daeb8e2d528a760970442092f6bf1e55c3b659eb/Qwen3-1.7B-Q4_K_M.gguf" \
    -o "$MODEL"
fi

sudo install -d -m 700 /etc/katia
if [[ ! -s /etc/katia/katia.env ]]; then
  TOKEN="$(openssl rand -hex 32)"
  printf 'KATIA_ACCESS_TOKEN=%s\n' "$TOKEN" | sudo tee /etc/katia/katia.env >/dev/null
  sudo chmod 600 /etc/katia/katia.env
fi

sudo tee /etc/systemd/system/katia-llama.service >/dev/null <<EOF
[Unit]
Description=Katia local language model (llama.cpp)
After=network-online.target
Wants=network-online.target
[Service]
Type=simple
User=$APP_USER
WorkingDirectory=$APP_DIR
ExecStart=$LLAMA_DIR/build/bin/llama-server --model $MODEL --host 127.0.0.1 --port 8081 --ctx-size 4096 --threads 2 --batch-size 256 --ubatch-size 128
Restart=on-failure
RestartSec=5
NoNewPrivileges=true
PrivateTmp=true
ProtectSystem=full
ProtectHome=true
ReadWritePaths=$APP_DIR
[Install]
WantedBy=multi-user.target
EOF

sudo tee /etc/systemd/system/katia-gateway.service >/dev/null <<EOF
[Unit]
Description=Katia authenticated API gateway
After=network-online.target katia-llama.service
Wants=network-online.target
[Service]
Type=simple
User=$APP_USER
WorkingDirectory=$APP_DIR/backend
EnvironmentFile=/etc/katia/katia.env
Environment=KATIA_BIND=127.0.0.1
Environment=KATIA_PORT=3000
Environment=KATIA_LLAMA_URL=http://127.0.0.1:8081/v1/chat/completions
Environment=KATIA_MODEL_NAME=Qwen3-1.7B-Q4_K_M
ExecStart=/usr/bin/python3 $APP_DIR/backend/server.py
Restart=on-failure
RestartSec=5
NoNewPrivileges=true
PrivateTmp=true
ProtectSystem=full
ProtectHome=true
ReadOnlyPaths=$APP_DIR
[Install]
WantedBy=multi-user.target
EOF

sudo systemctl daemon-reload
sudo systemctl enable --now katia-llama.service
# Gateway starts only after the source bundle is copied to /opt/katia/backend.
if [[ -f "$APP_DIR/backend/server.py" ]]; then
  sudo systemctl enable --now katia-gateway.service
else
  echo "Copy the Katia project backend to $APP_DIR/backend, then run: sudo systemctl enable --now katia-gateway"
fi

echo
echo "Bootstrap complete. Model: $MODEL"
echo "Local llama endpoint: http://127.0.0.1:8081"
echo "Local gateway endpoint: http://127.0.0.1:3000 (loopback only)"
echo "Access token is stored in /etc/katia/katia.env (root-readable only)."
echo "Do NOT expose port 3000 or 8081 directly to the public Internet. Add HTTPS reverse proxy + domain before phone access."
