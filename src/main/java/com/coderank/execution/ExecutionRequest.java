package com.coderank.execution;

import com.coderank.submission.Language;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ExecutionRequest(
        @NotNull Language language,
        @NotBlank @Size(max = 65535) String sourceCode,
        @Size(max = 8192) String stdin,
        Integer timeoutSeconds
) {
}
