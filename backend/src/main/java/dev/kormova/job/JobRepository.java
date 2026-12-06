package dev.kormova.job;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface JobRepository extends JpaRepository<Job, Long> {
    @EntityGraph(attributePaths = "company")
    Optional<Job> findBySlug(String slug);

    /** Job with its company eagerly loaded, safe to use outside a transaction. */
    @org.springframework.data.jpa.repository.EntityGraph(attributePaths = "company")
    Optional<Job> findWithCompanyById(Long id);

    @EntityGraph(attributePaths = "company")
    List<Job> findByIdIn(Collection<Long> ids);

    @EntityGraph(attributePaths = "company")
    List<Job> findByCompanyIdOrderByCreatedAtDesc(Long companyId);

    @EntityGraph(attributePaths = "company")
    List<Job> findByCompanyIdAndStatusOrderByPublishedAtDesc(Long companyId, JobStatus status);

    @EntityGraph(attributePaths = "company")
    Page<Job> findByStatusOrderByCreatedAtAsc(JobStatus status, Pageable pageable);

    @EntityGraph(attributePaths = "company")
    List<Job> findTop8ByStatusAndFeaturedTrueOrderByPublishedAtDesc(JobStatus status);

    @EntityGraph(attributePaths = "company")
    List<Job> findByStatus(JobStatus status);

    long countByStatus(JobStatus status);

    long countByCompanyIdAndStatus(Long companyId, JobStatus status);

    boolean existsBySlug(String slug);

    @Modifying
    @Query("update Job j set j.viewCount = j.viewCount + 1 where j.id = :id")
    void incrementViews(Long id);
}
