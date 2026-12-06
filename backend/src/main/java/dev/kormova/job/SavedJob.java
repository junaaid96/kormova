package dev.kormova.job;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.io.Serializable;
import java.time.Instant;

@Entity
@Table(name = "saved_jobs")
@IdClass(SavedJob.Key.class)
@Getter
@Setter
@NoArgsConstructor
public class SavedJob {
    @Id
    @Column(name = "user_id")
    private Long userId;

    @Id
    @Column(name = "job_id")
    private Long jobId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "job_id", insertable = false, updatable = false)
    private Job job;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    public SavedJob(Long userId, Long jobId) {
        this.userId = userId;
        this.jobId = jobId;
    }

    public record Key(Long userId, Long jobId) implements Serializable {
        public Key() {
            this(null, null);
        }
    }
}
