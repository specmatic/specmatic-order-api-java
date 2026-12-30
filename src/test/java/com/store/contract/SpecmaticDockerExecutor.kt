package com.store.contract

import java.net.InetAddress
import java.net.URI
import java.nio.file.Files
import java.nio.file.Path
import java.util.concurrent.CompletableFuture
import java.util.concurrent.TimeUnit

/** Runs Specmatic in Docker against an application on this machine, which it reaches at host.docker.internal. */
object SpecmaticDockerExecutor {
    private const val IMAGE = "specmatic/enterprise"
    private const val TIMEOUT_MINUTES = 10L

    // In GitLab CI, Docker usually runs on another host, named in DOCKER_HOST. Everywhere else, it's on this machine.
    private val docker = URI.create(System.getenv("DOCKER_HOST") ?: "")
    private val remote = docker.scheme == "tcp" && docker.host != "localhost"

    /** Where the application reaches the mocks. */
    val mockHost: String = if (remote) docker.host else "localhost"

    /** Returns the exit code, which isn't zero if the run is stopped by the timeout. */
    fun run(args: List<String>, env: Map<String, String>, mockPorts: List<Int>): Int {
        val projectDir = System.getProperty("user.dir")
        val licenseDir = Path.of(System.getProperty("user.home"), ".specmatic")

        // Otherwise Docker creates these as root on Linux
        Files.createDirectories(Path.of("build/reports/specmatic"))
        Files.createDirectories(licenseDir)

        val applicationHost = if (remote) InetAddress.getLocalHost().hostAddress else "host-gateway"
        val command = buildList {
            addAll(listOf("docker", "run", "--rm"))
            addAll(listOf("--add-host", "host.docker.internal:$applicationHost"))
            addAll(listOf("--volume", "$projectDir:/usr/src/app"))
            addAll(listOf("--volume", "$licenseDir:/root/.specmatic:ro"))
            addAll(listOf("--env", "SPECMATIC_LICENSE_CONTENT"))
            env.forEach { (name, value) -> addAll(listOf("--env", "$name=$value")) }
            mockPorts.forEach { addAll(listOf("--publish", "$it:$it")) }
            add(IMAGE)
            addAll(args)
        }

        val process = ProcessBuilder(command).redirectErrorStream(true).start()
        val handle = process.toHandle()
        // SIGTERM is passed on to the container by `docker run`, so the container stops too.
        Runtime.getRuntime().addShutdownHook(Thread { handle.destroy() })
        CompletableFuture.delayedExecutor(TIMEOUT_MINUTES, TimeUnit.MINUTES).execute { handle.destroy() }
        process.inputStream.transferTo(System.out)
        return process.waitFor()
    }
}
