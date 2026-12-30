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

This includes the [Specmatic](https://specmatic.io) contract tests, so Docker must be running and ports 8090 and 8095 must be free.

## Contract tests and linting

`ContractTest` starts the application, then runs Specmatic in Docker to check it against [openapi/api_order_v5.yaml](openapi/api_order_v5.yaml). Specmatic also mocks the Inventory service from its WSDL. The suite is configured in [specmatic.yaml](specmatic.yaml), with examples in `src/test/resources/specmatic`.

To lint the specification:

```shell
./scripts/lint-api.sh
```

Both write HTML reports to `build/reports/specmatic`. In CI, contract test failures fail the build and lint violations don't.

### Specmatic license

The full suite exceeds the trial license's limit of 200 invocations, so `specmatic.yaml` sets `maxTestRequestCombinations: 10` and a `filter` that leaves out the `200` tests for `GET /products`. With a [license](https://docs.specmatic.io/enterprise_onboarding/license_key#user-licenses), remove both settings. Put the license file in `~/.specmatic`, and add its content to CI as `SPECMATIC_LICENSE_CONTENT` (a GitHub repository secret, or a masked GitLab CI/CD variable).
