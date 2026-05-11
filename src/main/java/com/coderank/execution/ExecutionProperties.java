package com.coderank.execution;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties(prefix = "execution")
public record ExecutionProperties(
        @Min(1) int timeoutSeconds,
        @Min(1) int maxTimeoutSeconds,
        @Min(1) int maxSourceBytes,
        @Min(0) int maxStdinBytes,
        @Min(1024) int maxOutputBytes,
        @Min(1) int maxConcurrentJobs,
        @Min(1) int queueCapacity,
        String tempRoot,
        @Valid Sandbox sandbox
) {
    public record Sandbox(
            String memory,
            String cpus,
            @Min(1) int pidsLimit,
            String pythonImage,
            String javaImage,
            String javascriptImage,
            String cppImage
    ) {
    }
}
