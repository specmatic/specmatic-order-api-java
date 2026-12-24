package com.store.services

import com.store.Application
import org.junit.jupiter.api.AfterAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.test.context.DynamicPropertyRegistry
import org.springframework.test.context.DynamicPropertySource
import org.testcontainers.containers.GenericContainer
import org.testcontainers.utility.DockerImageName
import org.testcontainers.utility.MountableFile

@SpringBootTest(classes = [Application::class])
class InventoryServiceClientTest {
    companion object {
        private val inventoryService = GenericContainer(DockerImageName.parse("nginx:1.29-alpine"))
            .withCopyFileToContainer(
                MountableFile.forClasspathResource("inventory-service.conf"),
                "/etc/nginx/conf.d/default.conf"
            )
            .withExposedPorts(80)

        @JvmStatic
        @DynamicPropertySource
        fun inventoryProperties(registry: DynamicPropertyRegistry) {
            inventoryService.start()
            registry.add("inventory.service.url") {
                "http://${inventoryService.host}:${inventoryService.getMappedPort(80)}/ws"
            }
        }

        @JvmStatic
        @AfterAll
        fun stopInventoryService() {
            inventoryService.stop()
        }
    }

    @Test
    fun `reads the inventory of a product`(@Autowired client: InventoryServiceClient) {
        assertEquals(42, client.getInventory(10))
    }
}
