package dev.kormova.interview;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface InterviewRepository extends JpaRepository<Interview, Long> {
    List<Interview> findByApplicationIdOrderByScheduledAtAsc(Long applicationId);

    @Query("select i from Interview i join fetch i.application a join fetch a.job j join fetch j.company join fetch a.candidate where a.candidate.id = :candidateId order by i.scheduledAt")
    List<Interview> findForCandidate(Long candidateId);

    @Query("select i from Interview i join fetch i.application a join fetch a.job j join fetch j.company join fetch a.candidate where j.company.id = :companyId order by i.scheduledAt")
    List<Interview> findForCompany(Long companyId);

    @Query("select i from Interview i join fetch i.application a join fetch a.job j join fetch j.company join fetch a.candidate where i.id = :id")
    Optional<Interview> findDetailed(Long id);
}
