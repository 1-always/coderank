package com.coderank.execution;

import com.coderank.submission.Language;

public interface SandboxExecutor {
    ExecutionResult execute(Language language, String sourceCode, String stdin, int timeoutSeconds);
}
