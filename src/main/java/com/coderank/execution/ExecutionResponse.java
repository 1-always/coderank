package com.coderank.execution;

import com.coderank.submission.Language;
import com.coderank.submission.SubmissionStatus;
import java.time.Instant;

public record ExecutionResponse(
        Long submissionId,
        Language language,
        SubmissionStatus status,
        String stdout,
        String stderr,
        Integer exitCode,
        Long executionTimeMs,
        String memoryLimit,
        Instant createdAt
) {
}
