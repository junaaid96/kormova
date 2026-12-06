package dev.kormova.job;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface JobReportRepository extends JpaRepository<JobReport, Long> {
    @Query("select r from JobReport r join fetch r.job j join fetch j.company where r.status = :status order by r.createdAt desc")
    List<JobReport> findByStatusWithJob(JobReport.Status status);

    long countByStatus(JobReport.Status status);
}
