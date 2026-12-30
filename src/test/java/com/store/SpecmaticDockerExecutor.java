package com.store;

import java.net.InetAddress;
import java.net.URI;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Runs Specmatic in Docker against an application on this machine, which it reaches at host.docker.internal. */
class SpecmaticDockerExecutor {
    private static final String IMAGE = "specmatic/enterprise:1.32.1";
    // In GitLab CI, Docker usually runs on another host, named in DOCKER_HOST. Everywhere else, it's on this machine.
    private static final URI DOCKER = URI.create(System.getenv().getOrDefault("DOCKER_HOST", ""));
    private static final boolean REMOTE = "tcp".equals(DOCKER.getScheme()) && !"localhost".equals(DOCKER.getHost());
    /** Where the application reaches the mocks. */
    static final String MOCK_HOST = REMOTE ? DOCKER.getHost() : "localhost";

    /** Returns the exit code. */
    static int run(List<String> args, Map<String, String> env, List<Integer> mockPorts) throws Exception {
        String application = REMOTE ? InetAddress.getLocalHost().getHostAddress() : "host-gateway";
        List<String> command = new ArrayList<>(List.of("docker", "run", "--rm",
                "--add-host", "host.docker.internal:" + application,
                "--volume", System.getProperty("user.dir") + ":/usr/src/app",
                "--volume", System.getProperty("user.home") + "/.specmatic:/root/.specmatic:ro",
                "--env", "SPECMATIC_LICENSE_CONTENT"));
        env.forEach((name, value) -> command.addAll(List.of("--env", name + "=" + value)));
        mockPorts.forEach(port -> command.addAll(List.of("--publish", port + ":" + port)));
        command.add(IMAGE);
        command.addAll(args);

        Process docker = new ProcessBuilder(command).redirectErrorStream(true).start();
        // If the tests are stopped, `docker run` passes this on and the container stops too.
        Runtime.getRuntime().addShutdownHook(new Thread(docker::destroy));
        docker.getInputStream().transferTo(System.out);
        return docker.waitFor();
    }
}
