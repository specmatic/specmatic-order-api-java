package com.store;

import com.store.model.DB;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIf;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.List;
import java.util.Map;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.DEFINED_PORT)
@EnabledIf(value = "isNonCIOrLinux", disabledReason = "Run only on Linux in CI; all platforms allowed locally")
public class ContractTestUsingDockerTest {
    private static final int INVENTORY_PORT = 9000;

    public static boolean isNonCIOrLinux() {
        return !"true".equals(System.getenv("CI")) || System.getProperty("os.name").toLowerCase().contains("linux");
    }

    private static final SpecmaticDockerExecutor suite = createSuite();

    @BeforeAll
    public static void setup() {
        System.out.println("Running contract tests using docker run and the config from specmatic.yaml");
        DB.INSTANCE.resetDB();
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
                "APPLICATION_HOST", "host.docker.internal",
                // The mock must listen on all interfaces to be reachable through the published port.
                "INVENTORY_HOST", "0.0.0.0");
        return new SpecmaticDockerExecutor(args, env, List.of(INVENTORY_PORT));
    }
}
