#!/usr/bin/env bash
# Self-signed certificate for https://localhost during local development only.
set -euo pipefail
mkdir -p .local
openssl req -x509 -newkey ec -pkeyopt ec_paramgen_curve:prime256v1 -nodes -days 30 \
  -subj "/CN=localhost" -keyout .local/localhost.key -out .local/localhost.crt
