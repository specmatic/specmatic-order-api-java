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
