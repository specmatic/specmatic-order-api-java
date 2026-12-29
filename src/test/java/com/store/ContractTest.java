package com.store;

import com.store.model.DB;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;

import java.nio.file.Path;
import java.nio.file.Files;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = "inventory.service.url=http://localhost:8095/ws")
class ContractTest {
    @LocalServerPort
    private int port;

    @Test
    void orderApiMatchesItsContract() throws Exception {
        DB.INSTANCE.resetDB();
        DB.INSTANCE.executeIdempotent(UUID.fromString("00000000-0000-4000-8000-000000000422"),
                "fixture-hash", () -> new com.store.model.Id(10));
        Path logs = Path.of("build", "reports", "specmatic", "suite.log");
        Files.createDirectories(logs.getParent());
        String jar = System.getenv().getOrDefault("SPECMATIC_JAR",
                Path.of(System.getProperty("user.home"), ".specmatic", "specmatic-enterprise.jar").toString());
        var suite = new ProcessBuilder("java", "-jar", jar, "run-suite", "--agent").redirectErrorStream(true)
                .redirectOutput(logs.toFile());
        suite.environment().put("ORDER_API_URL", "http://localhost:" + port);

        Process process = suite.start();
        try {
            assertTrue(process.waitFor(5, TimeUnit.MINUTES), "Specmatic contract suite timed out");
            try (var lines = Files.lines(logs)) {
                lines.forEach(System.out::println);
            }
            assertEquals(0, process.exitValue(), "See the Specmatic output and build/reports/specmatic");
        } finally {
            if (process.isAlive()) {
                process.destroy();
                if (!process.waitFor(5, TimeUnit.SECONDS)) {
                    process.destroyForcibly();
                }
            }
            DB.INSTANCE.resetDB();
        }
    }
}
