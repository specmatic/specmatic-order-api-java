#!/bin/sh
# Lints the OpenAPI specification with Specmatic. Requires Docker.
set -eu
cd "$(dirname "$0")/.."

# Create these first, otherwise Docker creates them as root on Linux.
mkdir -p build/reports/specmatic "$HOME/.specmatic"

exec docker run --rm \
  -e SPECMATIC_LICENSE_CONTENT \
  -v "$HOME/.specmatic:/root/.specmatic:ro" \
  -v "$PWD:/usr/src/app" -w /usr/src/app \
  specmatic/enterprise \
  lint openapi/api_order_v5.yaml --config specmatic-linter.yaml
