package dev.kormova.job;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;

/** A user's flag on a suspicious posting; reviewed in the admin moderation queue. */
@Entity
@Table(name = "job_reports")
@Getter
@Setter
public class JobReport {
    public enum Status {OPEN, RESOLVED, DISMISSED}

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "job_id")
    private Job job;

    @Column(name = "reporter_id")
    private Long reporterId;

    @Column(nullable = false)
    private String reason;

    private String details;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Status status = Status.OPEN;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    @Column(name = "resolved_at")
    private Instant resolvedAt;
}
