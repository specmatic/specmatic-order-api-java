package com.store;

import com.store.model.DB;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.annotation.DirtiesContext;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest(classes = Application.class, webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = "inventory.service.url=${INVENTORY_MOCK_URL:http://localhost:8095}/ws")
@DirtiesContext
class OrderContractTest {
    @LocalServerPort
    private int port;

    @Value("${INVENTORY_MOCK_URL:http://localhost:8095}")
    private String inventoryMockUrl;

    @Test
    void orderApiConformsToOpenApi() throws Exception {
        String defaultJar = Path.of(System.getProperty("user.home"), ".specmatic", "specmatic-enterprise.jar").toString();
        Path jar = Path.of(System.getenv().getOrDefault("SPECMATIC_JAR", defaultJar)).toAbsolutePath();
        assertTrue(Files.isRegularFile(jar), "Install Specmatic Enterprise or set SPECMATIC_JAR: " + jar);

        DB.INSTANCE.resetDB();
        DB.INSTANCE.executeIdempotent(UUID.fromString("90000000-0000-4000-8000-000000000001"),
                "previous-order-request", () -> 10);
        DB.INSTANCE.executeIdempotent(UUID.fromString("90000000-0000-4000-8000-000000000002"),
                "previous-product-request", () -> 10);
        ProcessBuilder suite = new ProcessBuilder(
                Path.of(System.getProperty("java.home"), "bin", "java").toString(),
                "-jar", jar.toString(), "run-suite", "--agent");
        suite.environment().put("PROVIDER_URL", "http://localhost:" + port);
        suite.environment().put("INVENTORY_MOCK_URL", inventoryMockUrl);

        Path log = Path.of("build", "reports", "specmatic", "contract-suite.log");
        Files.createDirectories(log.getParent());
        Process process = suite.redirectErrorStream(true).redirectOutput(log.toFile()).start();
        try {
            assertTrue(process.waitFor(12, TimeUnit.MINUTES), "Specmatic contract suite timed out");
            System.out.print(Files.readString(log));
            assertEquals(0, process.exitValue(), "See the Specmatic reports under build/reports/specmatic");
        } finally {
            if (process.isAlive()) {
                process.destroyForcibly().waitFor(10, TimeUnit.SECONDS);
            }
            DB.INSTANCE.resetDB();
        }
    }
}
