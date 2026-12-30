package com.store

import com.store.config.TestSecurityConfig
import com.store.model.DB
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.test.web.server.LocalServerPort
import org.springframework.context.annotation.Import
import org.springframework.test.context.DynamicPropertyRegistry
import org.springframework.test.context.DynamicPropertySource

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Import(TestSecurityConfig::class)
class ContractTest {
    companion object {
        @JvmStatic
        @DynamicPropertySource
        fun mocks(registry: DynamicPropertyRegistry) {
            registry.add("inventory.service.url") { "http://${SpecmaticDockerExecutor.MOCK_HOST}:8095/ws" }
        }
    }

    @Test
    fun verifyContract(@LocalServerPort port: Int) {
        DB.resetDB()
        val exitCode = SpecmaticDockerExecutor.run(
            listOf("run-suite", "--agent"),
            mapOf("PROVIDER_URL" to "http://host.docker.internal:$port", "INVENTORY_URL" to "http://0.0.0.0:8095"),
            listOf(8095)
        )
        assertEquals(0, exitCode, "Specmatic contract tests failed")
    }
}
