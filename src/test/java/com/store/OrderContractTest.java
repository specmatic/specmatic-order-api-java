package com.store;

import com.store.model.DB;
import com.store.model.Id;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.DEFINED_PORT)
public class OrderContractTest {
    private static final int APPLICATION_PORT = 8090;
    private static final int INVENTORY_PORT = 8095;

    private static final SpecmaticDockerExecutor suite = createSuite();

    @DynamicPropertySource
    static void mocks(DynamicPropertyRegistry registry) {
        registry.add("inventory.service.url", () -> "http://" + SpecmaticDockerExecutor.MOCK_HOST + ":" + INVENTORY_PORT + "/ws");
    }

    @BeforeAll
    public static void setup() {
        DB.INSTANCE.resetDB();
        // Reserve a key used by the 422 examples for a request with a different body.
        DB.INSTANCE.executeIdempotent(UUID.fromString("a4de5ada-0709-4a15-ace2-e0f00700f950"),
                "previous-request", () -> new Id(10));
    }

    @Test
    void specmaticContractTest() throws Exception {
        suite.start();
        suite.verifySuccessfulExecutionWithNoFailures();
    }

    @AfterAll
    public static void teardown() throws Exception {
        suite.stop();
    }

    /** Starts the Inventory mock, then tests the application. */
    private static SpecmaticDockerExecutor createSuite() {
        List<String> args = List.of("run-suite", "--agent");
        Map<String, String> env = Map.of(
                "PROVIDER_URL", "http://host.docker.internal:" + APPLICATION_PORT,
                // The mock must listen on all interfaces to be reachable through the published port.
                "INVENTORY_URL", "http://0.0.0.0:" + INVENTORY_PORT);
        return new SpecmaticDockerExecutor(args, env, List.of(INVENTORY_PORT));
    }
}
