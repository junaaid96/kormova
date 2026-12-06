package dev.kormova.profile;

import dev.kormova.common.Csv;
import dev.kormova.job.ExperienceLevel;
import dev.kormova.job.WorkMode;
import dev.kormova.user.User;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;
import java.util.List;

@Entity
@Table(name = "candidate_profiles")
@Getter
@Setter
public class CandidateProfile {
    @Id
    @Column(name = "user_id")
    private Long id;

    @OneToOne(fetch = FetchType.LAZY)
    @MapsId
    @JoinColumn(name = "user_id")
    private User user;

    private String summary;

    @Column(name = "years_experience", nullable = false)
    private int yearsExperience;

    @Enumerated(EnumType.STRING)
    @Column(name = "experience_level", nullable = false)
    private ExperienceLevel experienceLevel = ExperienceLevel.MID;

    @Column(nullable = false)
    private String skills = "";

    @Column(name = "desired_title")
    private String desiredTitle;

    @Column(name = "desired_salary")
    private Integer desiredSalary;

    @Enumerated(EnumType.STRING)
    @Column(name = "preferred_work_mode")
    private WorkMode preferredWorkMode;

    @Column(name = "open_to_work", nullable = false)
    private boolean openToWork = true;

    @Column(name = "linkedin_url")
    private String linkedinUrl;

    @Column(name = "github_url")
    private String githubUrl;

    @Column(name = "portfolio_url")
    private String portfolioUrl;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt = Instant.now();

    public List<String> skillList() {
        return Csv.split(skills);
    }

    @PreUpdate
    void touch() {
        updatedAt = Instant.now();
    }
}
