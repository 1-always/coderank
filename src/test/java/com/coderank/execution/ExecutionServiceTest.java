package com.coderank.execution;

import com.coderank.submission.CodeSubmissionRepository;
import com.coderank.submission.Language;
import com.coderank.submission.SubmissionStatus;
import com.coderank.user.AppUser;
import com.coderank.user.AppUserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.test.context.ActiveProfiles;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
class ExecutionServiceTest {
    @Autowired
    private ExecutionService executionService;

    @Autowired
    private AppUserRepository userRepository;

    @Autowired
    private CodeSubmissionRepository submissionRepository;

    @Test
    void executePersistsSuccessfulSubmission() {
        AppUser user = userRepository.save(new AppUser("runner", "hash", "ROLE_USER"));

        ExecutionResponse response = executionService.execute(
                user,
                new ExecutionRequest(Language.PYTHON, "print('ok')", "", 1));

        assertThat(response.status()).isEqualTo(SubmissionStatus.SUCCESS);
        assertThat(response.stdout()).isEqualTo("ok\n");
        assertThat(submissionRepository.findById(response.submissionId())).isPresent();
    }

    @TestConfiguration
    static class StubExecutionConfig {
        @Bean
        @Primary
        SandboxExecutor sandboxExecutor() {
            return (language, sourceCode, stdin, timeoutSeconds) ->
                    new ExecutionResult(SubmissionStatus.SUCCESS, "ok\n", "", 0, 12, "64m");
        }
    }
}
