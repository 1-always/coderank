package com.coderank.submission;

import com.coderank.user.AppUser;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CodeSubmissionRepository extends JpaRepository<CodeSubmission, Long> {
    Page<CodeSubmission> findByUserOrderByCreatedAtDesc(AppUser user, Pageable pageable);

    Optional<CodeSubmission> findByIdAndUser(Long id, AppUser user);
}
