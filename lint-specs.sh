#!/usr/bin/env bash
set -eu
jar="${SPECMATIC_JAR:-$HOME/.specmatic/specmatic-enterprise.jar}"
[[ "$jar" = /* ]] || jar="$PWD/$jar"
cd "$(dirname "$0")"
exec java -jar "$jar" lint openapi/api_order_v5.yaml --config specmatic-linter.yaml
