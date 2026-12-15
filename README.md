# Spring Boot Order API

This Kotlin service exposes an Order API described by [its OpenAPI contract](openapi/api_order_v5.yaml).

Start the service with Java 17 and the Maven wrapper.

```sh
./mvnw spring-boot:run
```

On Windows, use `mvnw.cmd spring-boot:run`. The service listens on port 8090 and exposes its health endpoint at `/actuator/health`.

Operations that look up or update inventory call the SOAP Inventory service. Set `INVENTORY_API_URL` to its endpoint. The default is `http://localhost:8095/ws`.

To load sample products and orders at startup, run the app with `environment=test`.

```sh
./mvnw spring-boot:run -Dspring-boot.run.arguments=--environment=test
```

The test resources already set this property for Spring Boot tests. The sample records live in memory. Product reads that look up stock still require the SOAP Inventory service.

## Contract tests

Run `./mvnw test` with Java 17, Docker, a Specmatic Enterprise license in
`~/.specmatic`, and local port 9000 available.

[ContractTest](src/test/java/com/store/ContractTest.kt) starts Spring Boot on a random
port, uses the test database seed, and reserves two idempotency keys for conflict tests.
Testcontainers runs `specmatic/enterprise-snapshots:1.31.1 run-suite --agent` with
[specmatic.yaml](specmatic.yaml). The test supplies `PROVIDER_URL` and `INVENTORY_URL`
and routes SOAP calls to the [Inventory WSDL](wsdls/inventory.wsdl) mock on
`localhost:9000/ws`. The stock example returns 50 to stay within the Order API limits.

Open [the coverage report](build/reports/specmatic/test/html/index.html) after the run.
The [CTRF results](build/reports/specmatic/test/ctrf/ctrf-report.json) contain the
individual requests and responses.

The default test copies a [test-only overlay](src/test/resources/openapi/api_order_v5_overlay.yaml)
and three search examples into the container. The overlay describes the existing
`status` and `productid` filters on `GET /orders` so Specmatic can exercise the
documented 400 response. It leaves the source contract and response list unchanged.

Run `./mvnw test -DincludeOrderFilters=false` to test the original specification
without the overlay and its search examples. This writes a [separate report](build/reports/specmatic-original/test/html/index.html).
The independent JUnit check for invalid order status runs in both modes.

## GitHub Actions

Set the repository or organization Actions secret `SPECMATIC_LICENSE_KEY` to the
Specmatic Enterprise license content. Set the Actions variable
`SPECMATIC_DOCKER_HUB_USERNAME` and secret `SPECMATIC_DOCKER_HUB_TOKEN` to
Docker Hub credentials with pull access to `specmatic/enterprise-snapshots`.
Pushes and same-repository pull requests run
the contract suite through Maven and lint the Order OpenAPI document in a separate
job. Fork and Dependabot pull requests run Maven with the licensed suite skipped.

Open the workflow run summary for the CTRF test results and the repository's code
scanning alerts for SARIF findings. Download `specmatic-contract-reports` or
`specmatic-lint-reports` from the workflow run and open the HTML index inside.
The workflow publishes available reports even when a check fails. Existing lint
violations are advisory, while linter setup errors and contract test failures fail CI.

The [request examples](openapi/api_order_v5_examples) include updates to seeded product
30 with inventory values 0, 1, 50, 101 and 102. These cases check request validation.
They do not verify stock persistence because the Inventory mock returns a fixed count.
