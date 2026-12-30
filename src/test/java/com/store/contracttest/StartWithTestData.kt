package com.store.contracttest

import com.store.model.DB

/** Loads the same data as the integration tests, then starts the application. */
fun main(args: Array<String>) {
    DB.resetDB()
    com.store.main(args)
}
