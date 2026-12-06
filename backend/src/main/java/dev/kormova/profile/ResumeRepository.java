package dev.kormova.profile;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ResumeRepository extends JpaRepository<Resume, Long> {
    List<Resume> findByUserIdOrderByUploadedAtDesc(Long userId);

    Optional<Resume> findFirstByUserIdAndDefaultResumeTrue(Long userId);

    Optional<Resume> findByIdAndUserId(Long id, Long userId);
}
