# Spring Boot Order API

A Spring Boot service written in Kotlin that manages products and orders. Its API is described by [openapi/api_order_v5.yaml](openapi/api_order_v5.yaml).

The service calls a SOAP Inventory service, described by [wsdls/inventory.wsdl](wsdls/inventory.wsdl). Set `INVENTORY_API_URL` to its endpoint. The default is `http://localhost:8095/ws`.

## Run

Requires JDK 17.

```shell
./mvnw spring-boot:run
```

On Windows, use `mvnw.cmd`. The service listens on port 8090 and exposes its health endpoint at `/actuator/health`.

## Build and test

```shell
./mvnw verify
```

## API lint and contract tests

Install the Specmatic Enterprise CLI with Java 17 or later:

```bash
set -o pipefail
curl -fsSL https://docs.specmatic.io/install-specmatic-enterprise.sh | bash
```

Run `./lint-specs.sh` to lint `openapi/api_order_v5.yaml` with the starter
rules. Run `./mvnw test` to start the Spring application on an ephemeral port,
seed its in-memory store, and test it against the same OpenAPI contract.
Specmatic starts the SOAP inventory mock from `wsdls/inventory.wsdl`.
The mock defaults to port 8095. Set `INVENTORY_MOCK_URL` to a different
loopback origin if that port is occupied.

Set `SPECMATIC_JAR` to override the default CLI location at
`~/.specmatic/specmatic-enterprise.jar`. GitHub Actions and GitLab CI install
the CLI, run advisory linting and blocking contract tests, and publish
`build/reports/specmatic/` even when a check fails.

The full contract suite exceeds the trial invocation limit. Set
`SPECMATIC_LICENSE_CONTENT` as a GitHub Actions repository secret and a masked
GitLab CI/CD variable containing the Enterprise license. The contract check
fails in CI until a license is available to it.
