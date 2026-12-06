package dev.kormova.profile;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ExperienceRepository extends JpaRepository<Experience, Long> {
    List<Experience> findByUserIdOrderBySortOrderAsc(Long userId);

    void deleteByUserId(Long userId);
}
