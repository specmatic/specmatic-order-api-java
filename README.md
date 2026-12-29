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

## Specmatic checks

Run `./lint-api` to lint the Order API OpenAPI specification. Run `./mvnw test`
to start the Spring Boot application with seeded in-memory data and check it
against the same specification. The contract test uses Docker to run Specmatic
and mock the inventory SOAP service. Use JDK 17 and a running Docker daemon,
with local port 8095 available for the inventory mock.

Both checks use `specmatic/enterprise:latest`. They can use a local license
from `~/.specmatic` or the optional `SPECMATIC_LICENSE_CONTENT` environment
variable. Configure that variable as a CI secret if you use a licensed run.

Reports are written under `build/reports/specmatic/`. Both CI pipelines retain
reports on failure. Lint violations are advisory and contract failures fail the
pipeline. GitLab's Specmatic jobs require a runner with privileged
Docker-in-Docker support.
GitHub Actions also summarizes the CTRF report in the job summary. Set the
repository variable `SPECMATIC_UPLOAD_SARIF` to `true` if GitHub code scanning is
enabled and you want lint results published there.
