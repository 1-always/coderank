package com.coderank.execution;

import com.coderank.submission.CodeSubmission;
import com.coderank.submission.CodeSubmissionRepository;
import com.coderank.submission.SubmissionStatus;
import com.coderank.user.AppUser;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import static org.springframework.http.HttpStatus.BAD_REQUEST;
import static org.springframework.http.HttpStatus.SERVICE_UNAVAILABLE;

@Service
public class ExecutionService {
    private final CodeSubmissionRepository submissionRepository;
    private final SandboxExecutor sandboxExecutor;
    private final ExecutionProperties properties;
    private final ThreadPoolExecutor executor;

    public ExecutionService(CodeSubmissionRepository submissionRepository, SandboxExecutor sandboxExecutor,
                            ExecutionProperties properties) {
        this.submissionRepository = submissionRepository;
        this.sandboxExecutor = sandboxExecutor;
        this.properties = properties;
        this.executor = new ThreadPoolExecutor(
                properties.maxConcurrentJobs(),
                properties.maxConcurrentJobs(),
                0L,
                TimeUnit.MILLISECONDS,
                new ArrayBlockingQueue<>(properties.queueCapacity()),
                new ThreadPoolExecutor.AbortPolicy());
    }

    public ExecutionResponse execute(AppUser user, ExecutionRequest request) {
        validatePayload(request);
        CodeSubmission submission = submissionRepository.save(
                new CodeSubmission(user, request.language(), request.sourceCode(), nullToEmpty(request.stdin())));

        try {
            return executor.submit(() -> runSubmission(submission.getId(), request)).get();
        } catch (java.util.concurrent.RejectedExecutionException rejected) {
            markRejected(submission);
            throw new ResponseStatusException(SERVICE_UNAVAILABLE, "Execution queue is full");
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
            throw new ResponseStatusException(SERVICE_UNAVAILABLE, "Execution interrupted");
        } catch (Exception exception) {
            Throwable cause = exception.getCause() == null ? exception : exception.getCause();
            if (cause instanceof ResponseStatusException responseStatusException) {
                throw responseStatusException;
            }
            throw new ResponseStatusException(SERVICE_UNAVAILABLE, "Execution failed");
        }
    }

    protected ExecutionResponse runSubmission(Long submissionId, ExecutionRequest request) {
        CodeSubmission submission = submissionRepository.findById(submissionId)
                .orElseThrow(() -> new ResponseStatusException(BAD_REQUEST, "Submission not found"));
        submission.markRunning();
        submissionRepository.saveAndFlush(submission);

        ExecutionResult result = sandboxExecutor.execute(request.language(), request.sourceCode(), nullToEmpty(request.stdin()),
                timeoutFor(request));
        submission.complete(result.status(), result.stdout(), result.stderr(), result.exitCode(),
                result.executionTimeMs(), result.memoryLimit());
        submissionRepository.saveAndFlush(submission);
        return toResponse(submission);
    }

    private void validatePayload(ExecutionRequest request) {
        if (request.sourceCode().getBytes(StandardCharsets.UTF_8).length > properties.maxSourceBytes()) {
            throw new ResponseStatusException(BAD_REQUEST, "Source code is too large");
        }
        if (nullToEmpty(request.stdin()).getBytes(StandardCharsets.UTF_8).length > properties.maxStdinBytes()) {
            throw new ResponseStatusException(BAD_REQUEST, "Standard input is too large");
        }
        if (request.timeoutSeconds() != null && request.timeoutSeconds() > properties.maxTimeoutSeconds()) {
            throw new ResponseStatusException(BAD_REQUEST, "Timeout exceeds maximum allowed value");
        }
    }

    private int timeoutFor(ExecutionRequest request) {
        if (request.timeoutSeconds() == null) {
            return properties.timeoutSeconds();
        }
        return Math.max(1, request.timeoutSeconds());
    }

    private void markRejected(CodeSubmission submission) {
        submission.complete(SubmissionStatus.REJECTED, "", "Execution queue is full", null, 0L,
                properties.sandbox().memory());
        submissionRepository.save(submission);
    }

    private String nullToEmpty(String value) {
        return value == null ? "" : value;
    }

    public static ExecutionResponse toResponse(CodeSubmission submission) {
        return new ExecutionResponse(
                submission.getId(),
                submission.getLanguage(),
                submission.getStatus(),
                submission.getStdoutText(),
                submission.getStderrText(),
                submission.getExitCode(),
                submission.getExecutionTimeMs(),
                submission.getMemoryLimit(),
                submission.getCreatedAt());
    }
}
