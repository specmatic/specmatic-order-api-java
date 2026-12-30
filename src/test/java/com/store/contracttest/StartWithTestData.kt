package com.store.contracttest

import com.store.model.DB
import com.store.model.Id
import java.util.UUID

// Already used with another request body, so that the *_422.json examples get a conflict
private val usedIdempotencyKeys = listOf(
    "6f1c2f0e-3a55-4b0e-9a37-0c6f5d1a2b01", // create_product_422.json
    "6f1c2f0e-3a55-4b0e-9a37-0c6f5d1a2b02", // create_order_422.json
)

// Starts the real application with the records that the contract test examples use.
// The data lives in the application's memory, so it has to be loaded in the same process.
fun main(args: Array<String>) {
    DB.resetDB()
    usedIdempotencyKeys.forEach { DB.executeIdempotent(UUID.fromString(it), "another request body") { Id(1) } }
    com.store.main(args)
}
