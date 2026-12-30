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

### Lint and contract tests

These use [Specmatic](https://docs.specmatic.io) and need JDK 17 and Docker:

```shell
./scripts/lint-api.sh       # Lints openapi/api_order_v5.yaml
./scripts/contract-tests.sh # Tests the running application against openapi/api_order_v5.yaml
```

The contract tests start the application in Docker Compose with test data, and mock the Inventory service from its WSDL. Nothing else needs to be running. Reports are written to `build/reports/specmatic`. The configuration is in `specmatic.yaml`, and the examples are in `src/test/resources/specmatic`.

CI runs both commands. Lint violations don't fail the build, but contract test failures do.

#### Specmatic license

The full suite exceeds the trial license's limit of 200, so `specmatic.yaml` caps the request combinations and leaves out successful `GET /products` requests. To run the full suite, [get a license](https://docs.specmatic.io/enterprise_onboarding/license_key#user-licenses), save it in `~/.specmatic`, and add its content to CI as `SPECMATIC_LICENSE_CONTENT`: a repository secret on GitHub, or a masked CI/CD variable on GitLab. Then remove `maxTestRequestCombinations` and `filter` from `specmatic.yaml`.
