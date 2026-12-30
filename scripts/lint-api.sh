#!/usr/bin/env bash
# Lints the OpenAPI specification with Specmatic. Exits with a nonzero status if there are errors.
set -euo pipefail
cd "$(dirname "$0")/.."

SPECMATIC_JAR="${SPECMATIC_JAR:-$HOME/.specmatic/specmatic-enterprise.jar}"
java -jar "$SPECMATIC_JAR" lint openapi/api_order_v5.yaml --config specmatic-linter.yaml
