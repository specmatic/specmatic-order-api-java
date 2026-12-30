package com.store.contract

import com.store.Application
import com.store.model.DB
import com.store.model.Id
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.springframework.boot.test.context.SpringBootTest
import java.util.UUID

/** Tests the running application against openapi/api_order_v5.yaml. Specmatic mocks the Inventory service. */
@SpringBootTest(
    classes = [Application::class],
    webEnvironment = SpringBootTest.WebEnvironment.DEFINED_PORT,
    properties = ["server.port=8090", "inventory.service.url=http://localhost:8095/ws"],
)
class ContractTests {
    @Test
    fun `API conforms to its specification`() {
        DB.resetDB()
        // The 422 examples reuse these keys with a different request body.
        listOf(USED_PRODUCT_KEY, USED_ORDER_KEY).forEach { key ->
            DB.executeIdempotent(UUID.fromString(key), "hash of another request body") { Id(1) }
        }

        val exitCode = SpecmaticCli.run(
            args = listOf("run-suite", "--agent"),
            env = mapOf(
                "PROVIDER_URL" to "http://localhost:8090",
                "INVENTORY_URL" to "http://localhost:8095",
            ),
        )

        assertEquals(0, exitCode, "Specmatic contract tests failed. See build/reports/specmatic for the reports.")
    }

    private companion object {
        const val USED_PRODUCT_KEY = "11111111-1111-4111-8111-111111111111"
        const val USED_ORDER_KEY = "22222222-2222-4222-8222-222222222222"
    }
}
