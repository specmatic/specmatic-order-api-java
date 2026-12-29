package com.store;

import com.store.model.DB;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@SpringBootTest(classes = Application.class, webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class ContractTestUsingDockerTest {
    private static final int INVENTORY_PORT = 8095;

    @LocalServerPort
    private int applicationPort;

    @DynamicPropertySource
    static void configureInventory(DynamicPropertyRegistry properties) {
        properties.add("inventory.service.url",
                () -> "http://" + SpecmaticDockerExecutor.MOCK_HOST + ":" + INVENTORY_PORT + "/ws");
    }

    @AfterEach
    void resetStore() {
        DB.INSTANCE.resetDB();
    }

    @BeforeEach
    void seedStore() {
        resetStore();
        for (String key : List.of("11111111-1111-4111-8111-111111111111",
                "22222222-2222-4222-8222-222222222222")) {
            DB.INSTANCE.executeIdempotent(UUID.fromString(key), "previous-request-hash", () -> "previous result");
        }
    }

    @Test
    void orderApiMatchesItsContract() throws Exception {
        SpecmaticDockerExecutor suite = new SpecmaticDockerExecutor(
                List.of("run-suite", "--agent"),
                Map.of("PROVIDER_URL", "http://host.docker.internal:" + applicationPort,
                        "INVENTORY_URL", "http://0.0.0.0:" + INVENTORY_PORT),
                List.of(INVENTORY_PORT));
        try {
            suite.start();
            suite.verifySuccessfulExecutionWithNoFailures();
        } finally {
            suite.stop();
        }
    }
}
