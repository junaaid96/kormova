package dev.kormova.alert;

import dev.kormova.job.ExperienceLevel;
import dev.kormova.job.JobCategory;
import dev.kormova.job.WorkMode;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;

@Entity
@Table(name = "job_alerts")
@Getter
@Setter
public class JobAlert {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(nullable = false)
    private String name;

    private String keywords;

    @Enumerated(EnumType.STRING)
    private JobCategory category;

    @Enumerated(EnumType.STRING)
    @Column(name = "work_mode")
    private WorkMode workMode;

    @Enumerated(EnumType.STRING)
    @Column(name = "experience_level")
    private ExperienceLevel experienceLevel;

    private String location;

    @Column(name = "min_salary")
    private Integer minSalary;

    @Column(nullable = false)
    private boolean active = true;

    @Column(name = "match_count", nullable = false)
    private int matchCount;

    @Column(name = "last_matched_at")
    private Instant lastMatchedAt;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();
}
