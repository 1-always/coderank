package com.coderank.execution;

import com.coderank.submission.SubmissionStatus;

public record ExecutionResult(
        SubmissionStatus status,
        String stdout,
        String stderr,
        Integer exitCode,
        long executionTimeMs,
        String memoryLimit
) {
}
