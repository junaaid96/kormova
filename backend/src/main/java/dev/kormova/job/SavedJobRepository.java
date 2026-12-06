package dev.kormova.job;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.Collection;
import java.util.List;
import java.util.Set;

public interface SavedJobRepository extends JpaRepository<SavedJob, SavedJob.Key> {
    @Query("select s from SavedJob s join fetch s.job j join fetch j.company where s.userId = :userId order by s.createdAt desc")
    List<SavedJob> findForUser(Long userId);

    @Query("select s.jobId from SavedJob s where s.userId = :userId and s.jobId in :jobIds")
    Set<Long> savedAmong(Long userId, Collection<Long> jobIds);

    long countByUserId(Long userId);
}
