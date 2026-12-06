package dev.kormova.application;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.Set;

public interface ApplicationRepository extends JpaRepository<Application, Long> {
    @Query("select a from Application a join fetch a.job j join fetch j.company where a.candidate.id = :candidateId order by a.createdAt desc")
    List<Application> findForCandidate(Long candidateId);

    @Query("select a from Application a join fetch a.candidate left join fetch a.resume where a.job.id = :jobId order by a.createdAt desc")
    List<Application> findForJob(Long jobId);

    @Query("select a from Application a join fetch a.job j join fetch j.company join fetch a.candidate where a.id = :id")
    Optional<Application> findDetailed(Long id);

    @Query("select a from Application a join fetch a.job j join fetch a.candidate where j.company.id = :companyId order by a.createdAt desc")
    List<Application> findForCompany(Long companyId);

    boolean existsByJobIdAndCandidateId(Long jobId, Long candidateId);

    @Query("select a.job.id from Application a where a.candidate.id = :candidateId and a.job.id in :jobIds")
    Set<Long> appliedAmong(Long candidateId, Collection<Long> jobIds);

    long countByJobId(Long jobId);

    long countByCreatedAtAfter(Instant since);

    @Query("select a.stage as stage, count(a) as total from Application a where a.job.company.id = :companyId group by a.stage")
    List<StageCount> stageCountsForCompany(Long companyId);

    @Query("select a.stage as stage, count(a) as total from Application a where a.job.id = :jobId group by a.stage")
    List<StageCount> stageCountsForJob(Long jobId);

    @Query("select a.stage as stage, count(a) as total from Application a group by a.stage")
    List<StageCount> stageCounts();

    interface StageCount {
        ApplicationStage getStage();

        long getTotal();
    }
}
