package com.store;

import com.store.model.DB;
import com.store.model.Id;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@DirtiesContext
class ContractTest {
    private static final int INVENTORY_PORT = 8095;

    @LocalServerPort
    private int port;

    @DynamicPropertySource
    static void inventory(DynamicPropertyRegistry registry) {
        registry.add("inventory.service.url",
                () -> "http://" + SpecmaticDockerExecutor.MOCK_HOST + ":" + INVENTORY_PORT + "/ws");
    }

    @Test
    void orderApiConformsToOpenApi() throws Exception {
        DB.INSTANCE.resetDB();
        // Reserve keys for the conflict examples independently of scenario order.
        DB.INSTANCE.executeIdempotent(UUID.fromString("10000000-0000-4000-8000-000000000001"),
                "previous product request", () -> new Id(10));
        DB.INSTANCE.executeIdempotent(UUID.fromString("10000000-0000-4000-8000-000000000002"),
                "previous order request", () -> new Id(10));
        SpecmaticDockerExecutor suite = new SpecmaticDockerExecutor(
                List.of("run-suite", "--agent"),
                Map.of("PROVIDER_URL", "http://host.docker.internal:" + port,
                       "INVENTORY_URL", "http://0.0.0.0:" + INVENTORY_PORT),
                List.of(INVENTORY_PORT));
        try {
            suite.start();
            suite.verifySuccessfulExecutionWithNoFailures();
        } finally {
            DB.INSTANCE.resetDB();
            suite.stop();
        }
    }
}
