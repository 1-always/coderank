package com.coderank.submission;

import com.coderank.execution.ExecutionResponse;
import com.coderank.execution.ExecutionService;
import com.coderank.user.AppUser;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import static org.springframework.http.HttpStatus.NOT_FOUND;

@RestController
@RequestMapping("/api/submissions")
public class SubmissionController {
    private final CodeSubmissionRepository submissionRepository;

    public SubmissionController(CodeSubmissionRepository submissionRepository) {
        this.submissionRepository = submissionRepository;
    }

    @GetMapping
    public Page<ExecutionResponse> list(@AuthenticationPrincipal AppUser user,
                                        @RequestParam(defaultValue = "0") int page,
                                        @RequestParam(defaultValue = "20") int size) {
        int safeSize = Math.min(Math.max(size, 1), 100);
        Pageable pageable = PageRequest.of(Math.max(page, 0), safeSize);
        return submissionRepository.findByUserOrderByCreatedAtDesc(user, pageable)
                .map(ExecutionService::toResponse);
    }

    @GetMapping("/{id}")
    public ExecutionResponse get(@AuthenticationPrincipal AppUser user, @PathVariable Long id) {
        return submissionRepository.findByIdAndUser(id, user)
                .map(ExecutionService::toResponse)
                .orElseThrow(() -> new ResponseStatusException(NOT_FOUND, "Submission not found"));
    }
}
