package dev.kormova.profile;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface EducationRepository extends JpaRepository<Education, Long> {
    List<Education> findByUserIdOrderBySortOrderAsc(Long userId);

    void deleteByUserId(Long userId);
}
