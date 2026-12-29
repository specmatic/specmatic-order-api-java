package com.store;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.DatagramSocket;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Runs Specmatic with `docker run`. It needs only the `docker` command, not Java, a Specmatic JAR or Testcontainers.
 * The container reaches the application at host.docker.internal, and the application reaches mocks on MOCK_HOST through
 * the published ports.
 */
class SpecmaticDockerExecutor {
    // Replace with the image that get_runtime_info returns, unless the repository pins another one.
    private static final String IMAGE = "specmatic/enterprise:latest";
    private static final String WORKDIR = "/usr/src/app";
    private static final int TIMEOUT_MINUTES = 10;

    // In GitLab's Docker-in-Docker, containers usually run on another host, which DOCKER_HOST names. On Kubernetes runners,
    // it names localhost, because the job and Docker share a network.
    private static final URI DOCKER = URI.create(Objects.requireNonNullElse(System.getenv("DOCKER_HOST"), ""));
    private static final boolean REMOTE_DOCKER = "tcp".equals(DOCKER.getScheme()) && !isThisMachine(DOCKER.getHost());
    /** Where the application reaches the mocks. */
    static final String MOCK_HOST = REMOTE_DOCKER ? DOCKER.getHost() : "localhost";
    /** Where the container reaches the application. Linux needs host-gateway, and Docker Desktop accepts it. */
    private static final String APPLICATION_ADDRESS = REMOTE_DOCKER ? addressSeenFrom(DOCKER) : "host-gateway";

    private final String command;
    private final String container = "specmatic-" + UUID.randomUUID();
    private final List<String> dockerRun;
    // Stops the container when the test run is interrupted, for example with Ctrl+C.
    private final Thread removeOnExit = new Thread(this::removeContainer);

    private Process process;
    private Thread output;

    SpecmaticDockerExecutor(List<String> args, Map<String, String> env, List<Integer> mockPorts) {
        if (args.isEmpty())
            throw new IllegalArgumentException("At least one argument is required to execute Specmatic");
        this.command = "Specmatic " + args.get(0);
        this.dockerRun = dockerRun(args, env, mockPorts);
    }

    public void start() throws Exception {
        System.out.println("Starting " + command + " in container " + container);
        Runtime.getRuntime().addShutdownHook(removeOnExit);
        process = new ProcessBuilder(dockerRun).redirectErrorStream(true).start();
        output = new Thread(this::printOutput);
        output.setDaemon(true);
        output.start();
    }

    public void stop() throws Exception {
        System.out.println("Stopping " + command);
        if (process == null) return;

        // Killing the `docker run` process would leave the container running.
        removeContainer();
        process.waitFor(10, TimeUnit.SECONDS);
        output.join(1000);
        Runtime.getRuntime().removeShutdownHook(removeOnExit);
    }

    public void verifySuccessfulExecutionWithNoFailures() throws Exception {
        System.out.println("Verifying " + command + " completed without failures");
        if (process == null) throw new IllegalStateException(command + " has not been started");
        assertThat(process.waitFor(TIMEOUT_MINUTES, TimeUnit.MINUTES))
                .withFailMessage("Expected %s to finish within %d minutes", command, TIMEOUT_MINUTES)
                .isTrue();
        output.join();
        assertThat(process.exitValue())
                .withFailMessage("Expected %s to exit without any failures, but it exited with code %d", command, process.exitValue())
                .isZero();
    }

    private List<String> dockerRun(List<String> args, Map<String, String> env, List<Integer> mockPorts) {
        Path project = Path.of("").toAbsolutePath();
        createDirectories(project.resolve(".specmatic"));
        List<String> run = new ArrayList<>(List.of("docker", "run", "--rm", "--name", container,
                "--add-host", "host.docker.internal:" + APPLICATION_ADDRESS,
                "--workdir", WORKDIR,
                "--volume", project + ":" + WORKDIR + ":ro",
                "--volume", createDirectories(project.resolve("build/reports/specmatic")) + ":" + WORKDIR + "/build/reports/specmatic",
                // Specmatic checks out contracts from Git here. Keep them in the container, so Linux doesn't get files owned by root.
                "--tmpfs", WORKDIR + "/.specmatic",
                "--volume", createDirectories(Path.of(System.getProperty("user.home"), ".specmatic")) + ":/root/.specmatic:ro",
                // Passed on only if it's set, such as from a CI secret.
                "--env", "SPECMATIC_LICENSE_CONTENT"));
        env.forEach((name, value) -> run.addAll(List.of("--env", name + "=" + value)));
        mockPorts.forEach(port -> run.addAll(List.of("--publish", (REMOTE_DOCKER ? "" : "127.0.0.1:") + port + ":" + port)));
        run.add(IMAGE);
        run.addAll(args);
        return run;
    }

    private static boolean isThisMachine(String host) {
        try {
            return InetAddress.getByName(host).isLoopbackAddress();
        } catch (IOException e) {
            throw new RuntimeException("Could not find the Docker host " + host, e);
        }
    }

    /** This machine's address on the network it shares with the Docker host. Nothing is sent. */
    private static String addressSeenFrom(URI docker) {
        try (DatagramSocket socket = new DatagramSocket()) {
            socket.connect(new InetSocketAddress(docker.getHost(), docker.getPort()));
            return socket.getLocalAddress().getHostAddress();
        } catch (IOException e) {
            throw new RuntimeException("Could not find this machine's address", e);
        }
    }

    /** Docker can't create folders inside the read-only project, and on Linux it would create others as root. */
    private static Path createDirectories(Path path) {
        try {
            return Files.createDirectories(path);
        } catch (IOException e) {
            throw new RuntimeException("Could not create " + path, e);
        }
    }

    private void removeContainer() {
        try {
            new ProcessBuilder("docker", "rm", "--force", container)
                    .redirectErrorStream(true)
                    .redirectOutput(ProcessBuilder.Redirect.DISCARD)
                    .start()
                    .waitFor(10, TimeUnit.SECONDS);
        } catch (IOException e) {
            System.err.println("Could not remove container " + container + ": " + e.getMessage());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private void printOutput() {
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream(), StandardCharsets.UTF_8))) {
            reader.lines().forEach(System.out::println);
        } catch (Exception ignored) {
            // The container was removed.
        }
    }
}
