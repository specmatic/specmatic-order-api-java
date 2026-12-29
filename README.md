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

Install the Specmatic Enterprise JAR with JDK 17 and Bash.

```bash
set -o pipefail
curl -fsSL https://docs.specmatic.io/install-specmatic-enterprise.sh | bash
./lint-api.sh
./mvnw test
```

Both commands use `~/.specmatic/specmatic-enterprise.jar` by default.
Set `SPECMATIC_JAR` to an absolute path to use a different installation.

Maven starts the API on a random local port, seeds its in-memory data, and
runs Specmatic against the checked-in OpenAPI contract. Specmatic starts the
Inventory SOAP mock on port 8095. Keep that port free when running the tests.

GitHub Actions and GitLab CI run lint as an advisory check and fail the build
on contract test failures. The jobs retain reports under
`build/reports/specmatic/` even when a check fails. Add
`SPECMATIC_LICENSE_CONTENT` as a GitHub Actions repository secret or masked
GitLab CI/CD variable. The full suite exceeds the 200 invocations available
under the trial license, so CI needs an Enterprise license to run it.
