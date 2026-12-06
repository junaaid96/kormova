package dev.kormova.job;

import dev.kormova.common.Csv;
import dev.kormova.company.Company;
import dev.kormova.user.User;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

@Entity
@Table(name = "jobs")
@Getter
@Setter
public class Job {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String slug;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "company_id")
    private Company company;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "posted_by")
    private User postedBy;

    @Column(nullable = false)
    private String title;

    private String summary;

    @Column(nullable = false)
    private String description;

    private String responsibilities;
    private String requirements;
    private String benefits;

    @Column(nullable = false)
    private String skills = "";

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private JobCategory category;

    @Enumerated(EnumType.STRING)
    @Column(name = "employment_type", nullable = false)
    private EmploymentType employmentType;

    @Enumerated(EnumType.STRING)
    @Column(name = "work_mode", nullable = false)
    private WorkMode workMode;

    @Enumerated(EnumType.STRING)
    @Column(name = "experience_level", nullable = false)
    private ExperienceLevel experienceLevel;

    @Column(nullable = false)
    private String location;

    @Column(name = "salary_min")
    private Integer salaryMin;

    @Column(name = "salary_max")
    private Integer salaryMax;

    @Column(name = "salary_currency", nullable = false)
    private String salaryCurrency = "USD";

    @Column(nullable = false)
    private int openings = 1;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private JobStatus status = JobStatus.DRAFT;

    @Column(nullable = false)
    private boolean featured;

    @Column(name = "view_count", nullable = false)
    private int viewCount;

    @Column(name = "moderation_note")
    private String moderationNote;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt = Instant.now();

    @Column(name = "published_at")
    private Instant publishedAt;

    @Column(name = "expires_at")
    private LocalDate expiresAt;

    @Version
    private long version;

    public List<String> skillList() {
        return Csv.split(skills);
    }

    public boolean isOpen() {
        return status == JobStatus.PUBLISHED && (expiresAt == null || !expiresAt.isBefore(LocalDate.now()));
    }

    /** Midpoint of the advertised range, used for salary statistics. */
    public Integer salaryMidpoint() {
        if (salaryMin == null && salaryMax == null) return null;
        if (salaryMin == null) return salaryMax;
        if (salaryMax == null) return salaryMin;
        return (salaryMin + salaryMax) / 2;
    }

    @PreUpdate
    void touch() {
        updatedAt = Instant.now();
    }
}
