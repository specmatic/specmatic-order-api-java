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

Start Docker and use JDK 17. Run `./lint-contracts` to lint the Order API
OpenAPI file with Specmatic's starter rules. Run `./mvnw test` to start
Spring Boot on port 8090 and run the Specmatic contract suite with a SOAP
inventory mock on port 8095. Keep both ports available.

GitHub Actions and GitLab CI run lint as an advisory check and fail the build
when the contract tests fail. Both upload `build/reports/specmatic/` even
on failure. Find the local HTML reports in `lint/openapi/html/index.html`
and `test/html/index.html` under that directory.

The full suite exceeds the 200-invocation trial limit. Set
`SPECMATIC_LICENSE_CONTENT` in your environment or install a local license
in `~/.specmatic`. Add the same variable as a GitHub Actions repository secret
and a GitLab CI/CD variable. CI contract tests fail without it. The GitLab
build also requires a privileged Docker-in-Docker runner with
`/certs/client` shared between the job and Docker service.

The OpenAPI contract documents a `400` for `GET /orders` but omits its
`status` and `productid` query parameters. Specmatic omits undocumented
parameters when constructing the request, so this response needs the
parameter definitions before it can be exercised by the contract suite.
