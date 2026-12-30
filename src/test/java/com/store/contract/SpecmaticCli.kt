package com.store.contract

import java.io.File
import java.util.concurrent.TimeUnit
import kotlin.concurrent.thread

/** Runs the Specmatic Enterprise JAR from the project's root folder, which contains specmatic.yaml. */
object SpecmaticCli {
    private const val TIMEOUT_MINUTES = 10L

    private val jar = File(
        System.getenv("SPECMATIC_JAR")
            ?: "${System.getProperty("user.home")}/.specmatic/specmatic-enterprise.jar"
    )

    /** Returns the exit code, which isn't zero if the run is stopped by the timeout. */
    fun run(args: List<String>, env: Map<String, String>): Int {
        check(jar.isFile) {
            "Specmatic Enterprise JAR not found at $jar. Install it as described in README.md, or set SPECMATIC_JAR."
        }

        val java = File(System.getProperty("java.home"), "bin/java").path
        val process = ProcessBuilder(listOf(java, "-jar", jar.path) + args)
            .redirectErrorStream(true)
            .apply { environment().putAll(env) }
            .start()

        // If the tests are interrupted, Specmatic stops too.
        val stopOnExit = Thread { process.destroyForcibly() }
        Runtime.getRuntime().addShutdownHook(stopOnExit)
        val watchdog = thread(isDaemon = true) {
            if (!process.waitFor(TIMEOUT_MINUTES, TimeUnit.MINUTES)) {
                println("Specmatic was stopped after $TIMEOUT_MINUTES minutes.")
                process.destroyForcibly()
            }
        }
        try {
            // Show the output as it is produced, so a slow or stuck run is visible.
            process.inputStream.bufferedReader().forEachLine(::println)
            return process.waitFor()
        } finally {
            process.destroyForcibly()
            watchdog.join()
            Runtime.getRuntime().removeShutdownHook(stopOnExit)
        }
    }
}
