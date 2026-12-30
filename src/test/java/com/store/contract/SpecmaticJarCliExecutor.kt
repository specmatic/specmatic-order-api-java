package com.store.contract

import java.util.concurrent.CompletableFuture
import java.util.concurrent.TimeUnit

/** Runs the Specmatic Enterprise JAR from the project's root folder. */
object SpecmaticJarCliExecutor {
    private const val TIMEOUT_MINUTES = 10L

    private val jar: String = System.getenv("SPECMATIC_JAR")
        ?: "${System.getProperty("user.home")}/.specmatic/specmatic-enterprise.jar"

    /** Returns the exit code, which isn't zero if the run is stopped after 10 minutes. */
    fun run(args: List<String>, env: Map<String, String>): Int {
        val builder = ProcessBuilder(listOf("java", "-jar", jar) + args).redirectErrorStream(true)
        builder.environment().putAll(env)

        val specmatic = builder.start()
        // If the tests are stopped, Specmatic stops too.
        Runtime.getRuntime().addShutdownHook(Thread { specmatic.destroy() })
        CompletableFuture.delayedExecutor(TIMEOUT_MINUTES, TimeUnit.MINUTES).execute { specmatic.destroy() }
        specmatic.inputStream.transferTo(System.out)
        return specmatic.waitFor()
    }
}
