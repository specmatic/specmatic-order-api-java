# Specmatic onboarding notes

Start with an existing Kotlin Spring Boot app and a local OpenAPI contract. Get a lint baseline, run a focused contract test and open its coverage report, then mock the downstream service and run the full suite.

## Level 1 · Lenient OpenAPI linting

Run on 2026-12-11 on the `onboarding/no-specmatic` branch.

1. In the Specmatic Enterprise plugin, call the `lint_openapi_spec` MCP tool. Set `specPath` to the absolute path of [openapi/api_order_v5.yaml](openapi/api_order_v5.yaml) and set `ruleset` to `lenient`. No app startup or Specmatic configuration is required for this step.
2. Save the tool's structured SARIF response as [reports/openapi-lenient.sarif](reports/openapi-lenient.sarif).

The tool completed and returned **213 findings** across 29 rules, including **24 errors** and **189 warnings**. The most frequent error rules were `schema-definition-camel-case` (12) and `security-defined` (5). The most frequent warning rules were `header-required-for-content-type-response` (36) and `rate-limit-headers` (36).

### Lint report formats

- **Enterprise plugin:** The installed `lint_openapi_spec` MCP tool returns SARIF 2.1.0 only. It has no output format option.
- **Enterprise CLI:** The existing `lint` command generates SARIF and a native HTML report. The workshop run above used the plugin.
- codex was able to visualise the sarif output upon prompting but it wasn't the best viz.



## Level 2 · Contract test coverage

Verified on the same branch with Enterprise v1.31.1 and Core v2.58.1.

1. Use the plugin's `get_runtime_info` and `check_license` tools to confirm the runtime and an active license.
2. Call `generate_config` with the absolute repo-root path to `specmatic.yaml`, `expectedConfigIdentity: null` for a new file, and `systemUnderTest` set to `specificationPath: openapi/api_order_v5.yaml` and `baseUrl: http://127.0.0.1:8090`. The generated config enables HTML and CTRF reports.
3. For this sample, call `add_security_scheme_to_config` with the generated config path and identity, `serviceName: systemUnderTest`, `specificationIdOrPath: openapi/api_order_v5.yaml`, `schemeName: ApiKeyAuth`, and `type: apiKey`. The sample config uses `ORDER_API_TEST_KEY` with the application's built-in local demo fallback. The tool validated the update.
4. Build with `mvn -B -ntp clean verify`. Start the app with `java -jar target/order-api-1.0-SNAPSHOT.jar --server.address=127.0.0.1` and check `http://127.0.0.1:8090/actuator/health` for `UP`.
5. Call `run_contract_test` with the absolute `configPath` and the filter `METHOD='GET' && PATH='/orders' && STATUS='200'`. This order read works with the sample's local data and requires no Inventory mock. The filter is specific to this sample. For a dependency-free app, omit it for the full contract run.
6. Open the `reports[].htmlPath` returned by the tool. The plugin writes the HTML report and CTRF data under a fresh `.specmatic-mcp/<run-id>/` directory.

**Result:** One test executed and passed. The report marks `GET /orders → 200` covered. It shows other contract scenarios as outside the filter, so this result measures only the selected response. The run log also warned about unpaired examples elsewhere in the spec.

**Rerun after clearing `reports/`:** One test passed. The plugin produced an [HTML coverage report](.specmatic-mcp/181fdfab-9b6d-4fa3-bc94-b35025fe0e0e/test/html/index.html), [CTRF JSON](.specmatic-mcp/181fdfab-9b6d-4fa3-bc94-b35025fe0e0e/test/ctrf/ctrf-report.json), and [run log](.specmatic-mcp/181fdfab-9b6d-4fa3-bc94-b35025fe0e0e/mcp-tool.log). The `reports/` directory stayed empty.

## Level 3 · Mock Inventory and run the full suite

1. Restore the three Inventory SOAP fixtures in [wsdls/inventory_examples](wsdls/inventory_examples) from the upstream sample. In [specmatic.yaml](specmatic.yaml), add [inventory.wsdl](wsdls/inventory.wsdl) as a dependency with `wsdl.type: mock` on port 9000. The plugin's `validate_config` tool accepted the config.
2. Start a fresh app instance with `--environment=test` to seed the in-memory products and orders required by the examples.

   ```sh
   INVENTORY_API_URL=http://127.0.0.1:9000/ws java -jar target/order-api-1.0-SNAPSHOT.jar --server.address=127.0.0.1 --environment=test
   ```

3. Call `run_test_suite` with the absolute `configPath` and omit the filter. In Enterprise v1.31.1, MCP stopped before executing tests because its configured-example validator does not support WSDL. See the [MCP preflight log](.specmatic-mcp/680511c1-df67-49ea-9222-9d47899e4356/mcp-tool.log).
4. From the repo root, run the same config through the Enterprise CLI. Use the Java home and JAR registered with the plugin.

   ```sh
   "$(cat ~/.specmatic/java-home)/bin/java" -jar ~/.specmatic/specmatic-enterprise.jar run-suite --agent
   ```

The CLI loaded all three SOAP fixtures, started the mock, and ran the unfiltered suite. **293 tests ran, 273 passed, and 20 failed. Reported API coverage was 50% across 36 eligible operation/response combinations.** Product and order creation scenarios passed with Inventory mocked. All 20 failures were item routes that expected HTTP 200 and received 404. The report captures this baseline for investigating those scenarios.

- [HTML coverage report](build/reports/specmatic/test/html/index.html)
- [CTRF JSON](build/reports/specmatic/test/ctrf/ctrf-report.json)

### Comparison with main

Ran main at `39a2f2e` using its existing `ContractTestUsingCLITest` harness and the same Enterprise v1.31.1 runtime. In the temporary checkout, the test launcher pointed to the installed Enterprise JAR. Main passed all 293 tests and covered 25 of 36 eligible operation/response combinations (69%).

The earlier onboarding run started without `--environment=test`. Its 20 failures were HTTP 404s on seven item-route combinations that expected HTTP 200. With the test seed enabled, the onboarding rerun passed all 293 tests and matched main's coverage status, attempts, and matches for all 36 eligible combinations. The onboarding report also lists `GET /internal/metrics` as missing from the spec. Main filters that endpoint out, and it is outside the coverage denominator.

## Level 4 · Increase coverage with generated negative examples

1. Use the plugin's `generate_openapi_examples` with the absolute path to the OpenAPI file. Generate the missing-resource cases with `STATUS='404'` and the product image case with `METHOD='PUT' && PATH='/products/{id}/image' && STATUS='415'`. Specmatic discovers the generated [external examples](openapi/api_order_v5_examples) beside the contract.
2. Review the generated values. Use a deliberately absent ID, meaningful error fields, and the existing JPEG for the multipart 404 test. Let the test configuration supply authentication. Keep the OpenAPI contract unchanged.
3. For the focused run, use a temporary copy of `specmatic.yaml` at the repo root with the SOAP dependency and its component entries removed. These requests finish without reaching Inventory. Call `validate_all_examples`, then call `run_contract_test` with `STATUS='404' || (METHOD='PUT' && STATUS='415')`. The plugin accepted all eight external examples, and all eight contract tests passed.
4. Run the full suite with the original config and seeded app as in Level 3. The Enterprise CLI ran **301 tests with zero failures**. API coverage increased from **69% (25/36)** to **89% (32/36)**. The seven 404 examples added seven covered operation/response combinations.

The image-upload 415 test passed. The coverage report lists its concrete path as missing in the spec and leaves the templated 415 row uncovered, so the test did not increase the coverage percentage. An exploratory GET /orders 400 example validated but returned 200 during testing and was removed.

- [Focused plugin report](.specmatic-mcp/b5724a30-f878-4886-a5da-dd1669a954dc/test/html/index.html)
- [Full coverage report](build/reports/specmatic/test/html/index.html)
