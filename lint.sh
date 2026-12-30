#!/bin/sh
set -eu
cd "$(dirname "$0")"
mkdir -p build/reports/specmatic "$HOME/.specmatic"
exec docker run --rm -e SPECMATIC_LICENSE_CONTENT -v "$HOME/.specmatic:/root/.specmatic:ro" \
  -v "$PWD:/usr/src/app" -w /usr/src/app specmatic/enterprise:1.32.0 \
  lint openapi/api_order_v5.yaml --config specmatic-linter.yaml
