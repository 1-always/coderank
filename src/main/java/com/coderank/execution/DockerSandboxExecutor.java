package com.coderank.execution;

import com.coderank.submission.Language;
import com.coderank.submission.SubmissionStatus;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.PosixFilePermission;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import java.util.concurrent.TimeUnit;
import org.springframework.stereotype.Component;

@Component
public class DockerSandboxExecutor implements SandboxExecutor {
    private final ExecutionProperties properties;

    public DockerSandboxExecutor(ExecutionProperties properties) {
        this.properties = properties;
    }

    @Override
    public ExecutionResult execute(Language language, String sourceCode, String stdin, int timeoutSeconds) {
        long started = System.nanoTime();
        Path workDir = null;
        try {
            workDir = createWorkDir();
            LanguageSpec spec = LanguageSpec.of(language, properties.sandbox());
            Path sourceFile = workDir.resolve(spec.fileName());
            Files.writeString(sourceFile, sourceCode, StandardCharsets.UTF_8);
            allowSandboxUserWrites(workDir, sourceFile);

            Process process = new ProcessBuilder(buildDockerCommand(spec, workDir, timeoutSeconds))
                    .redirectErrorStream(false)
                    .start();

            process.getOutputStream().write(stdin.getBytes(StandardCharsets.UTF_8));
            process.getOutputStream().close();

            ByteArrayOutputStream stdout = new ByteArrayOutputStream();
            ByteArrayOutputStream stderr = new ByteArrayOutputStream();
            Thread outThread = processStream(process.getInputStream(), stdout);
            Thread errThread = processStream(process.getErrorStream(), stderr);

            boolean finished = process.waitFor(timeoutSeconds + 2L, TimeUnit.SECONDS);
            if (!finished) {
                process.destroyForcibly();
                return result(SubmissionStatus.TIMEOUT, stdout, stderr, null, started);
            }

            outThread.join(Duration.ofSeconds(1).toMillis());
            errThread.join(Duration.ofSeconds(1).toMillis());

            int exitCode = process.exitValue();
            SubmissionStatus status = statusFor(language, exitCode, stderr.toString(StandardCharsets.UTF_8));
            return result(status, stdout, stderr, exitCode, started);
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
            return new ExecutionResult(SubmissionStatus.INTERNAL_ERROR, "", "Execution interrupted", null,
                    elapsedMs(started), properties.sandbox().memory());
        } catch (IOException exception) {
            return new ExecutionResult(SubmissionStatus.INTERNAL_ERROR, "", safeMessage(exception), null,
                    elapsedMs(started), properties.sandbox().memory());
        } finally {
            cleanup(workDir);
        }
    }

    private List<String> buildDockerCommand(LanguageSpec spec, Path workDir, int timeoutSeconds) {
        List<String> command = new ArrayList<>();
        command.add("docker");
        command.add("run");
        command.add("--rm");
        command.add("--network");
        command.add("none");
        command.add("--read-only");
        command.add("--user");
        command.add("10001:10001");
        command.add("--memory");
        command.add(properties.sandbox().memory());
        command.add("--cpus");
        command.add(properties.sandbox().cpus());
        command.add("--pids-limit");
        command.add(String.valueOf(properties.sandbox().pidsLimit()));
        command.add("--cap-drop");
        command.add("ALL");
        command.add("--security-opt");
        command.add("no-new-privileges");
        command.add("--workdir");
        command.add("/workspace");
        command.add("--mount");
        command.add("type=bind,src=" + workDir.toAbsolutePath() + ",dst=/workspace");
        command.add("--tmpfs");
        command.add("/tmp:rw,noexec,nosuid,size=32m");
        command.add(spec.image());
        command.add("timeout");
        command.add(String.valueOf(timeoutSeconds));
        command.add("sh");
        command.add("-c");
        command.add(spec.command());
        return command;
    }

    private Path createWorkDir() throws IOException {
        String configuredRoot = properties.tempRoot();
        if (configuredRoot == null || configuredRoot.isBlank()) {
            return Files.createTempDirectory("coderank-");
        }
        Files.createDirectories(Path.of(configuredRoot));
        return Files.createTempDirectory(Path.of(configuredRoot), "coderank-");
    }

    private void allowSandboxUserWrites(Path workDir, Path sourceFile) {
        try {
            Files.setPosixFilePermissions(workDir, EnumSet.allOf(PosixFilePermission.class));
            Files.setPosixFilePermissions(sourceFile, EnumSet.of(
                    PosixFilePermission.OWNER_READ,
                    PosixFilePermission.OWNER_WRITE,
                    PosixFilePermission.GROUP_READ,
                    PosixFilePermission.GROUP_WRITE,
                    PosixFilePermission.OTHERS_READ,
                    PosixFilePermission.OTHERS_WRITE));
        } catch (UnsupportedOperationException | IOException ignored) {
        }
    }

    private Thread processStream(java.io.InputStream inputStream, ByteArrayOutputStream outputStream) {
        Thread thread = new Thread(() -> {
            byte[] buffer = new byte[4096];
            int total = 0;
            try {
                int read;
                while ((read = inputStream.read(buffer)) != -1 && total < properties.maxOutputBytes()) {
                    int allowed = Math.min(read, properties.maxOutputBytes() - total);
                    outputStream.write(buffer, 0, allowed);
                    total += allowed;
                }
            } catch (IOException ignored) {
            }
        });
        thread.start();
        return thread;
    }

    private SubmissionStatus statusFor(Language language, int exitCode, String stderr) {
        if (exitCode == 0) {
            return SubmissionStatus.SUCCESS;
        }
        if ((language == Language.JAVA || language == Language.CPP) && looksLikeCompilationError(stderr)) {
            return SubmissionStatus.COMPILATION_ERROR;
        }
        if (exitCode == 124) {
            return SubmissionStatus.TIMEOUT;
        }
        return SubmissionStatus.RUNTIME_ERROR;
    }

    private boolean looksLikeCompilationError(String stderr) {
        String lower = stderr.toLowerCase();
        return lower.contains("error:") || lower.contains("compilation failed") || lower.contains("undefined reference");
    }

    private ExecutionResult result(SubmissionStatus status, ByteArrayOutputStream stdout, ByteArrayOutputStream stderr,
                                   Integer exitCode, long started) {
        return new ExecutionResult(status, trim(stdout), trim(stderr), exitCode, elapsedMs(started),
                properties.sandbox().memory());
    }

    private String trim(ByteArrayOutputStream stream) {
        String value = stream.toString(StandardCharsets.UTF_8);
        if (value.length() > properties.maxOutputBytes()) {
            return value.substring(0, properties.maxOutputBytes());
        }
        return value;
    }

    private String safeMessage(IOException exception) {
        String message = exception.getMessage();
        if (message == null || message.isBlank()) {
            return "Docker execution failed";
        }
        return message;
    }

    private long elapsedMs(long started) {
        return TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - started);
    }

    private void cleanup(Path workDir) {
        if (workDir == null) {
            return;
        }
        try (var paths = Files.walk(workDir)) {
            paths.sorted(Comparator.reverseOrder()).forEach(path -> {
                try {
                    Files.deleteIfExists(path);
                } catch (IOException ignored) {
                }
            });
        } catch (IOException ignored) {
        }
    }

    private record LanguageSpec(String image, String fileName, String command) {
        private static LanguageSpec of(Language language, ExecutionProperties.Sandbox sandbox) {
            return switch (language) {
                case PYTHON -> new LanguageSpec(sandbox.pythonImage(), "main.py", "python3 main.py");
                case JAVA -> new LanguageSpec(sandbox.javaImage(), "Main.java", "javac Main.java && java Main");
                case JAVASCRIPT -> new LanguageSpec(sandbox.javascriptImage(), "main.js", "node main.js");
                case CPP -> new LanguageSpec(sandbox.cppImage(), "main.cpp",
                        "g++ -std=c++17 -O2 -pipe -o main main.cpp && ./main");
            };
        }
    }
}
