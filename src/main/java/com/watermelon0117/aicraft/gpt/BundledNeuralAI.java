package com.watermelon0117.aicraft.gpt;

import net.neoforged.fml.loading.FMLPaths;

import java.io.IOException;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Starts the bundled Qwen3 GGUF model using the llama.cpp server shipped beside
 * the mod. The server binds to loopback only; no external service or API key is
 * used by the default provider.
 */
public final class BundledNeuralAI {
    public static final String MODEL_FILE_NAME = "Qwen3-4B-Q4_K_M.gguf";
    public static final String MODEL_ID = "aicraft-qwen3-4b";
    private static final String BUNDLE_DIRECTORY = "aicraft-ai";
    private static final String MODEL_DIRECTORY = "models";
    private static final String RUNTIME_DIRECTORY = "runtime";
    private static final String WINDOWS_RUNTIME = "windows-x64";
    private static final long MINIMUM_MODEL_BYTES = 1_000_000_000L;
    private static final long STARTUP_TIMEOUT_MILLIS = Duration.ofMinutes(5).toMillis();
    private static final HttpClient HEALTH_CLIENT = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(2))
            .build();
    private static final Object LOCK = new Object();
    private static final AtomicBoolean SHUTDOWN_HOOK_REGISTERED = new AtomicBoolean();
    private static final AtomicBoolean START_REQUESTED = new AtomicBoolean();

    private static volatile Process process;
    private static volatile int serverPort = -1;
    private static volatile CompletableFuture<Void> startup;

    private BundledNeuralAI() {
    }

    public static Path bundleDirectory() {
        return FMLPaths.GAMEDIR.get().resolve(BUNDLE_DIRECTORY);
    }

    public static Path modelPath() {
        return bundleDirectory().resolve(MODEL_DIRECTORY).resolve(MODEL_FILE_NAME);
    }

    public static boolean isSupportedPlatform() {
        String os = System.getProperty("os.name", "").toLowerCase(Locale.ROOT);
        String arch = System.getProperty("os.arch", "").toLowerCase(Locale.ROOT);
        return os.contains("win") && (arch.equals("amd64") || arch.equals("x86_64"));
    }

    public static boolean isPackaged() {
        if (!isSupportedPlatform()) {
            return false;
        }
        try {
            Path model = modelPath();
            return Files.isRegularFile(model) && Files.size(model) >= MINIMUM_MODEL_BYTES
                    && runtimeCandidates().stream().anyMatch(Files::isRegularFile);
        } catch (IOException | RuntimeException error) {
            return false;
        }
    }

    public static boolean isRunning() {
        Process current = process;
        return serverPort > 0 && current != null && current.isAlive()
                && startup != null && startup.isDone() && !startup.isCompletedExceptionally();
    }

    public static String status() {
        if (!isSupportedPlatform()) return "UNSUPPORTED_PLATFORM";
        if (!isPackaged()) return "MODEL_OR_RUNTIME_MISSING";
        if (isRunning()) return "READY";
        CompletableFuture<Void> current = startup;
        if (current != null && !current.isDone()) return "STARTING";
        if (current != null && current.isCompletedExceptionally()) return "START_FAILED";
        return "STOPPED";
    }

    public static long modelSizeBytes() {
        try {
            return Files.isRegularFile(modelPath()) ? Files.size(modelPath()) : 0L;
        } catch (IOException | RuntimeException error) {
            return 0L;
        }
    }

    public static URI chatEndpoint() {
        int port = serverPort;
        if (port < 1) {
            throw new IllegalStateException("The bundled neural engine has not selected a local port yet.");
        }
        return URI.create("http://127.0.0.1:" + port + "/v1/chat/completions");
    }

    public static void startOnLaunch() {
        if (!isPackaged()) {
            System.err.println("[AICraft AI] Bundled Qwen3 files are missing. Install the complete AI bundle, not only the mod JAR.");
            return;
        }
        if (!START_REQUESTED.compareAndSet(false, true)) return;
        ensureReady().exceptionally(error -> {
            System.err.println("[AICraft AI] Could not start bundled Qwen3: " + rootMessage(error));
            START_REQUESTED.set(false);
            return null;
        });
    }

    public static CompletableFuture<Void> ensureReady() {
        if (!isPackaged()) {
            return CompletableFuture.failedFuture(new IllegalStateException(
                    "The bundled Qwen3 model/runtime is missing. Install the complete AI bundle into the Minecraft instance folder."));
        }

        synchronized (LOCK) {
            if (startup != null && !startup.isDone()) return startup;
            if (startup != null && !startup.isCompletedExceptionally()
                    && process != null && process.isAlive()) return startup;
            startup = CompletableFuture.runAsync(BundledNeuralAI::launchAndWait);
            return startup;
        }
    }

    private static void launchAndWait() {
        List<Path> candidates = runtimeCandidates();
        if (candidates.isEmpty()) {
            throw new IllegalStateException("No bundled Windows x64 llama-server.exe was found.");
        }

        List<String> failures = new ArrayList<>();
        for (Path executable : candidates) {
            try {
                startCandidate(executable);
                waitUntilReady(executable);
                registerShutdownHook();
                System.out.println("[AICraft AI] Qwen3-4B is ready on http://127.0.0.1:" + serverPort + "/v1");
                return;
            } catch (RuntimeException error) {
                failures.add(executable.getParent().getFileName() + ": " + rootMessage(error));
                stopProcess();
            }
        }
        throw new IllegalStateException(
                "The bundled Qwen3 runtime could not start. Tried: " + String.join(" | ", failures)
                        + ". See logs/aicraft-neural-ai.log.");
    }

    private static void startCandidate(Path executable) {
        try {
            Path logDirectory = FMLPaths.GAMEDIR.get().resolve("logs");
            Files.createDirectories(logDirectory);
            Path logFile = logDirectory.resolve("aicraft-neural-ai.log");
            serverPort = reserveLocalPort();

            boolean cuda = executable.getParent().getFileName().toString().toLowerCase(Locale.ROOT).contains("cuda");
            List<String> command = new ArrayList<>();
            command.add(executable.toAbsolutePath().toString());
            command.add("-m");
            command.add(modelPath().toAbsolutePath().toString());
            command.add("--host");
            command.add("127.0.0.1");
            command.add("--port");
            command.add(Integer.toString(serverPort));
            command.add("--ctx-size");
            command.add("32768");
            command.add("--alias");
            command.add(MODEL_ID);
            command.add("--parallel");
            command.add("1");
            command.add("--n-gpu-layers");
            command.add(cuda ? "99" : "0");
            command.add("--jinja");
            command.add("--no-webui");

            ProcessBuilder builder = new ProcessBuilder(command)
                    .directory(executable.getParent().toFile())
                    .redirectErrorStream(true)
                    .redirectOutput(logFile.toFile());
            process = builder.start();
            System.out.println("[AICraft AI] Starting bundled Qwen3 runtime (" + (cuda ? "CUDA" : "CPU") + ").");
        } catch (IOException error) {
            throw new IllegalStateException("Could not launch " + executable.getFileName(), error);
        }
    }

    private static void waitUntilReady(Path executable) {
        long deadline = System.currentTimeMillis() + STARTUP_TIMEOUT_MILLIS;
        URI healthUri = URI.create("http://127.0.0.1:" + serverPort + "/health");
        while (System.currentTimeMillis() < deadline) {
            Process current = process;
            if (current == null || !current.isAlive()) {
                throw new IllegalStateException(executable.getParent().getFileName()
                        + " exited before the local model became ready.");
            }
            try {
                HttpRequest request = HttpRequest.newBuilder(healthUri)
                        .timeout(Duration.ofSeconds(2))
                        .GET()
                        .build();
                HttpResponse<Void> response = HEALTH_CLIENT.send(
                        request, HttpResponse.BodyHandlers.discarding());
                if (response.statusCode() >= 200 && response.statusCode() < 300) {
                    return;
                }
            } catch (IOException ignored) {
                // The server is still loading the multi-gigabyte model.
            } catch (InterruptedException interrupted) {
                Thread.currentThread().interrupt();
                throw new IllegalStateException("Interrupted while waiting for Qwen3 to load.", interrupted);
            }
            try {
                Thread.sleep(500);
            } catch (InterruptedException interrupted) {
                Thread.currentThread().interrupt();
                throw new IllegalStateException("Interrupted while waiting for Qwen3 to load.", interrupted);
            }
        }
        throw new IllegalStateException("Qwen3 did not become ready within five minutes.");
    }

    private static int reserveLocalPort() {
        try (ServerSocket socket = new ServerSocket(0, 1, InetAddress.getByName("127.0.0.1"))) {
            return socket.getLocalPort();
        } catch (IOException error) {
            throw new IllegalStateException("Could not reserve a loopback port for Qwen3.", error);
        }
    }

    private static List<Path> runtimeCandidates() {
        Path runtime = bundleDirectory().resolve(RUNTIME_DIRECTORY).resolve(WINDOWS_RUNTIME);
        List<Path> candidates = new ArrayList<>();
        // Prefer CUDA when the GPU runtime is bundled; fall back to CPU on
        // machines without a compatible NVIDIA driver/device.
        candidates.add(runtime.resolve("cuda").resolve("llama-server.exe"));
        candidates.add(runtime.resolve("cpu").resolve("llama-server.exe"));
        return candidates;
    }

    private static void registerShutdownHook() {
        if (!SHUTDOWN_HOOK_REGISTERED.compareAndSet(false, true)) {
            return;
        }
        Runtime.getRuntime().addShutdownHook(new Thread(BundledNeuralAI::stopProcess, "aicraft-ai-shutdown"));
    }

    private static void stopProcess() {
        Process current = process;
        process = null;
        if (current != null && current.isAlive()) {
            current.destroy();
            try {
                if (!current.waitFor(3, java.util.concurrent.TimeUnit.SECONDS)) {
                    current.destroyForcibly();
                }
            } catch (InterruptedException interrupted) {
                Thread.currentThread().interrupt();
                current.destroyForcibly();
            }
        }
    }

    private static String rootMessage(Throwable error) {
        Throwable current = error;
        while (current.getCause() != null) {
            current = current.getCause();
        }
        String message = current.getMessage();
        return message == null || message.isBlank() ? current.getClass().getSimpleName() : message;
    }
}
