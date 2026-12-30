package com.store.contract

import com.store.Application
import com.store.model.DB
import com.store.model.Id
import jakarta.servlet.Filter
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.test.context.TestConfiguration
import org.springframework.context.annotation.Bean
import java.util.UUID

/**
 * Checks the running service against openapi/api_order_v5.yaml. Specmatic reads specmatic.yaml, sends the requests, and
 * mocks the SOAP Inventory service from wsdls/inventory.wsdl.
 */
@SpringBootTest(
    classes = [Application::class, ContractTest.SeedDataConfig::class],
    webEnvironment = SpringBootTest.WebEnvironment.DEFINED_PORT,
    properties = ["server.port=8090", "inventory.service.url=http://localhost:8095/ws"],
)
open class ContractTest {
    @Test
    fun `service follows its API specification`() {
        val exitCode = SpecmaticJarCliExecutor.run(
            args = listOf("run-suite", "--agent"),
            env = mapOf(
                "PROVIDER_URL" to "http://localhost:8090",
                "INVENTORY_URL" to "http://localhost:8095",
            ),
        )
        assertEquals(0, exitCode, "Specmatic contract tests failed. See build/reports/specmatic.")
    }

    /**
     * Restores the seed data before each request. Every contract test is a single request, so none depends on what an
     * earlier one created, changed or deleted.
     */
    @TestConfiguration
    open class SeedDataConfig {
        @Bean
        open fun seedDataFilter() = Filter { request, response, chain ->
            DB.resetDB()
            // Keys already used with another request body. The *_idempotency_conflict examples expect a 422 for them.
            DB.executeIdempotent(UUID.fromString("22222222-2222-4222-8222-222222222222"), "another-body") { Id(10) }
            DB.executeIdempotent(UUID.fromString("33333333-3333-4333-8333-333333333333"), "another-body") { Id(10) }
            chain.doFilter(request, response)
        }
    }
}
