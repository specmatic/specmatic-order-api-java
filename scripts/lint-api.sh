#!/bin/sh
# Lints the API specification with Specmatic, locally and in CI.
set -eu
cd "$(dirname "$0")/.."

# Otherwise Docker creates these as root on Linux
mkdir -p build/reports/specmatic "$HOME/.specmatic"

docker run --rm -e SPECMATIC_LICENSE_CONTENT -v "$HOME/.specmatic:/root/.specmatic:ro" \
  -v "$PWD:/usr/src/app" -w /usr/src/app specmatic/enterprise \
  lint openapi/api_order_v5.yaml --config specmatic-linter.yaml
