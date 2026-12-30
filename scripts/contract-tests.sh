#!/bin/sh
set -eu
cd "$(dirname "$0")/.."

compose="docker compose -f compose.contract-test.yml"
trap '$compose down --volumes --remove-orphans' EXIT
trap 'exit 130' INT TERM

./mvnw --batch-mode package dependency:copy-dependencies -DincludeScope=runtime -DskipTests
$compose up --build --exit-code-from suite suite || { $compose logs app; exit 1; }
