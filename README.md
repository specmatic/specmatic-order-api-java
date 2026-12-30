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

This includes the contract tests, so install Specmatic first (see below).

## API linting and contract tests

[Specmatic](https://docs.specmatic.io) lints the API specification and checks that the service follows it. Install it once, with Java 17 or later:

```shell
curl -fsSL https://docs.specmatic.io/install-specmatic-enterprise.sh | bash
```

To use a JAR in another location, set `SPECMATIC_JAR` to its path.

| Check | Command | Report |
|---|---|---|
| Lint | `./scripts/lint-api.sh` | `build/reports/specmatic/lint/openapi/html/index.html` |
| Contract tests | `./mvnw verify` | `build/reports/specmatic/test/html/index.html` |

The contract tests start the service on port 8090 and a mock of the Inventory service on port 8095, so both ports must be free. They use the settings in [specmatic.yaml](specmatic.yaml) and the examples in [src/test/resources/specmatic](src/test/resources/specmatic).

In CI, contract test failures fail the build. Lint violations are only reported.

### Trial license

The full suite exceeds the limit of Specmatic's trial license, so `specmatic.yaml` caps the request combinations (`maxTestRequestCombinations`) and leaves out the invalid-input tests of four operations (`filter`). With a [license](https://docs.specmatic.io/enterprise_onboarding/license_key#user-licenses), you can remove both settings. CI then needs the license as a secret (GitHub) or masked variable (GitLab) named `SPECMATIC_LICENSE_CONTENT`.
