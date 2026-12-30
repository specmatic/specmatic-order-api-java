package com.store.contract

import com.store.Application
import com.store.model.DB
import com.store.model.Id
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.test.context.DynamicPropertyRegistry
import org.springframework.test.context.DynamicPropertySource
import java.util.UUID

@SpringBootTest(classes = [Application::class], webEnvironment = SpringBootTest.WebEnvironment.DEFINED_PORT)
class ContractTest {
    @BeforeEach
    fun seedData() {
        DB.resetDB()
        // The 422 examples reuse this key with a different request body.
        DB.executeIdempotent(USED_IDEMPOTENCY_KEY, "hash-of-another-request") { Id(1) }
    }

    @Test
    fun `application matches its API specification`() {
        val exitCode = SpecmaticDockerExecutor.run(
            args = listOf("run-suite", "--agent"),
            env = mapOf(
                "PROVIDER_URL" to "http://host.docker.internal:$APPLICATION_PORT",
                // The mock must listen on all interfaces to be reachable through the published port.
                "INVENTORY_URL" to "http://0.0.0.0:$INVENTORY_PORT",
            ),
            mockPorts = listOf(INVENTORY_PORT),
        )
        assertEquals(0, exitCode, "Specmatic contract tests failed. See build/reports/specmatic.")
    }

    companion object {
        private const val APPLICATION_PORT = 8090
        private const val INVENTORY_PORT = 8095
        private val USED_IDEMPOTENCY_KEY = UUID.fromString("5f0c2f4e-3a51-4c59-9a55-0d5d7a1f0422")

        @JvmStatic
        @DynamicPropertySource
        fun inventoryMock(registry: DynamicPropertyRegistry) {
            registry.add("inventory.service.url") { "http://${SpecmaticDockerExecutor.mockHost}:$INVENTORY_PORT/ws" }
        }
    }
}
