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

`verify` includes the [Specmatic](https://specmatic.io) contract tests, which run the application against its specification and mock the Inventory service. They need ports 8090 and 8095 to be free, and the Specmatic Enterprise JAR, which you install once:

```shell
curl -fsSL https://docs.specmatic.io/install-specmatic-enterprise.sh | bash
```

The JAR is installed to `~/.specmatic/specmatic-enterprise.jar`. Set `SPECMATIC_JAR` to use one from another location.

To lint the specification with the rules in [specmatic-linter.yaml](specmatic-linter.yaml):

```shell
./scripts/lint-api.sh
```

Reports are written to `build/reports/specmatic`: `test/html/index.html` for the contract tests and `lint/openapi/html/index.html` for lint. CI runs both checks and uploads the reports. Lint violations don't fail the CI build, but contract test failures do.

### Specmatic license

The contract tests run on Specmatic's built-in trial license, which allows 200 invocations per run. Calls to the mocked Inventory service count too. To stay under the limit, [specmatic.yaml](specmatic.yaml) has two reductions:

- `filter` leaves out successful `GET /products` requests.
- `maxTestRequestCombinations` limits the combinations generated for each operation.

With a [license](https://docs.specmatic.io/enterprise_onboarding/license_key#user-licenses), save it under `~/.specmatic`, or set `SPECMATIC_LICENSE_CONTENT` to its content. Then remove both settings. The larger suite also needs the license in CI, so first add it there as `SPECMATIC_LICENSE_CONTENT`: a repository secret on GitHub, or a masked CI/CD variable on GitLab.
