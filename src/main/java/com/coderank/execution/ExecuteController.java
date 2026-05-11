package com.coderank.execution;

import com.coderank.user.AppUser;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class ExecuteController {
    private final ExecutionService executionService;

    public ExecuteController(ExecutionService executionService) {
        this.executionService = executionService;
    }

    @PostMapping("/execute")
    public ExecutionResponse execute(@AuthenticationPrincipal AppUser user, @Valid @RequestBody ExecutionRequest request) {
        return executionService.execute(user, request);
    }
}
