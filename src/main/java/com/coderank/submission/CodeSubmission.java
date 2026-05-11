package com.coderank.submission;

import com.coderank.user.AppUser;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Lob;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "code_submissions")
public class CodeSubmission {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private AppUser user;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private Language language;

    @Lob
    @Column(nullable = false)
    private String sourceCode;

    @Lob
    private String stdin;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private SubmissionStatus status = SubmissionStatus.QUEUED;

    @Lob
    private String stdoutText;

    @Lob
    private String stderrText;

    private Integer exitCode;

    private Long executionTimeMs;

    @Column(length = 20)
    private String memoryLimit;

    @Column(nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    @Column(nullable = false)
    private Instant updatedAt = Instant.now();

    protected CodeSubmission() {
    }

    public CodeSubmission(AppUser user, Language language, String sourceCode, String stdin) {
        this.user = user;
        this.language = language;
        this.sourceCode = sourceCode;
        this.stdin = stdin;
    }

    public void markRunning() {
        this.status = SubmissionStatus.RUNNING;
        this.updatedAt = Instant.now();
    }

    public void complete(SubmissionStatus status, String stdoutText, String stderrText, Integer exitCode,
                         Long executionTimeMs, String memoryLimit) {
        this.status = status;
        this.stdoutText = stdoutText;
        this.stderrText = stderrText;
        this.exitCode = exitCode;
        this.executionTimeMs = executionTimeMs;
        this.memoryLimit = memoryLimit;
        this.updatedAt = Instant.now();
    }

    public Long getId() {
        return id;
    }

    public AppUser getUser() {
        return user;
    }

    public Language getLanguage() {
        return language;
    }

    public String getSourceCode() {
        return sourceCode;
    }

    public String getStdin() {
        return stdin;
    }

    public SubmissionStatus getStatus() {
        return status;
    }

    public String getStdoutText() {
        return stdoutText;
    }

    public String getStderrText() {
        return stderrText;
    }

    public Integer getExitCode() {
        return exitCode;
    }

    public Long getExecutionTimeMs() {
        return executionTimeMs;
    }

    public String getMemoryLimit() {
        return memoryLimit;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
