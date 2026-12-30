#!/usr/bin/env bash
# Lints the OpenAPI specification. Exits nonzero when there are error-level violations.
set -euo pipefail

cd "$(dirname "${BASH_SOURCE[0]}")/.."

SPECMATIC_JAR="${SPECMATIC_JAR:-$HOME/.specmatic/specmatic-enterprise.jar}"
java -jar "$SPECMATIC_JAR" lint openapi/api_order_v5.yaml --config specmatic-linter.yaml
