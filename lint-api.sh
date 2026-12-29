#!/usr/bin/env bash
set -euo pipefail
jar="${SPECMATIC_JAR:-$HOME/.specmatic/specmatic-enterprise.jar}"
cd -- "$(dirname -- "${BASH_SOURCE[0]}")"
exec java -jar "$jar" lint openapi/api_order_v5.yaml --config specmatic-linter.yaml
