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

With Java 17 and Docker running, use `./lint-api` to lint
`openapi/api_order_v5.yaml` and `./mvnw test` to run the contract suite.
The test starts Spring Boot on an available port and publishes the Specmatic
Inventory SOAP mock on port 8095. No external Inventory service is needed.
Reports are written to `build/reports/specmatic/`.

GitHub Actions and GitLab CI upload the reports even when a check fails. Lint
findings are advisory. Contract test failures fail the build.

The full suite exceeds the 200-test trial allowance. Set
`SPECMATIC_LICENSE_CONTENT` as a GitHub Actions repository secret and a masked
GitLab CI/CD variable for the corresponding pipelines. The contract check
fails in CI without an Enterprise license. Locally, Specmatic can also read a
license mounted from `~/.specmatic`.

The GitLab build uses Docker-in-Docker and requires a runner with privileged
containers enabled and `/certs/client` shared with the Docker service for TLS.
