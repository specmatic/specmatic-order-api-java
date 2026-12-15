package com.store

import com.github.dockerjava.api.command.WaitContainerResultCallback
import com.store.model.DB
import com.store.model.Id
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.condition.DisabledIfSystemProperty
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.test.web.client.TestRestTemplate
import org.springframework.boot.test.web.server.LocalServerPort
import org.springframework.http.HttpStatus
import org.testcontainers.containers.BindMode
import org.testcontainers.containers.GenericContainer
import org.testcontainers.utility.MountableFile
import java.nio.file.Files
import java.nio.file.Path
import java.util.UUID
import java.util.concurrent.TimeUnit

@SpringBootTest(
    webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
    properties = ["inventory.service.url=http://localhost:9000/ws"]
)
class ContractTest {
    @LocalServerPort
    private var applicationPort = 0

    // The controller accepts status, but the OpenAPI operation declares no query parameters.
    @Test
    fun rejectsInvalidOrderStatus() {
        val response = TestRestTemplate().getForEntity(
            "http://localhost:$applicationPort/orders?status=invalid", String::class.java
        )
        assertEquals(HttpStatus.BAD_REQUEST, response.statusCode)
    }

    @Test
    @DisabledIfSystemProperty(named = "skipSpecmaticContractTest", matches = "true")
    fun conformsToContract() {
        // Reserve keys for the product and order conflict examples with different prior payloads.
        for (key in listOf("11111111-1111-4111-8111-111111111111", "11111111-1111-4111-8111-111111111112")) {
            DB.executeIdempotent(UUID.fromString(key), "previous-body-hash") { Id(10) }
        }

        val project = Path.of("").toAbsolutePath()
        val includeOrderFilters = System.getProperty("includeOrderFilters", "true").toBoolean()
        val output = if (includeOrderFilters) "specmatic" else "specmatic-original"
        val reports = Files.createDirectories(project.resolve("build/reports/$output"))
        val workDir = "/usr/src/app"

        GenericContainer("specmatic/enterprise-snapshots:1.31.1").use { suite ->
            suite.withCommand("run-suite", "--agent")
                .withWorkingDirectory(workDir)
                .withCopyFileToContainer(MountableFile.forHostPath(project.resolve("specmatic.yaml")), "$workDir/specmatic.yaml")
                .withCopyFileToContainer(MountableFile.forHostPath(project.resolve("openapi")), "$workDir/openapi")
                .withCopyFileToContainer(MountableFile.forHostPath(project.resolve("wsdls")), "$workDir/wsdls")
                .withFileSystemBind(reports.toString(), "$workDir/build/reports/specmatic", BindMode.READ_WRITE)
                .withExtraHost("host.docker.internal", "host-gateway")
                .withEnv("PROVIDER_URL", "http://host.docker.internal:$applicationPort")
                .withEnv("INVENTORY_URL", "http://0.0.0.0:9000")
                .withLogConsumer { print(it.utf8String) }
            val license = System.getenv("SPECMATIC_LICENSE_CONTENT")
            if (license.isNullOrBlank()) {
                suite.withFileSystemBind(System.getProperty("user.home") + "/.specmatic", "/root/.specmatic", BindMode.READ_ONLY)
            } else {
                suite.withEnv("SPECMATIC_LICENSE_CONTENT", license)
            }
            if (includeOrderFilters) {
                val filters = project.resolve("src/test/resources/openapi")
                suite.withCopyFileToContainer(MountableFile.forHostPath(filters), "$workDir/openapi/")
            }
            suite.portBindings = listOf("127.0.0.1:9000:9000")
            suite.start()
            val exitCode = suite.dockerClient.waitContainerCmd(suite.containerId)
                .exec(WaitContainerResultCallback())
                .awaitStatusCode(10, TimeUnit.MINUTES)
            assertEquals(0, exitCode, "Specmatic suite failed. See $reports")
        }
    }
}
