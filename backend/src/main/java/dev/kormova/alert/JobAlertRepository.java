package dev.kormova.alert;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface JobAlertRepository extends JpaRepository<JobAlert, Long> {
    List<JobAlert> findByUserIdOrderByCreatedAtDesc(Long userId);

    List<JobAlert> findByActiveTrue();

    Optional<JobAlert> findByIdAndUserId(Long id, Long userId);
}
