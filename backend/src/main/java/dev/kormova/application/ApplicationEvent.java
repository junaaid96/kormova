package dev.kormova.application;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

/** Audit trail of an application's journey through the pipeline (shown as a timeline to both sides). */
@Entity
@Table(name = "application_events")
@Getter
@Setter
@NoArgsConstructor
public class ApplicationEvent {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "application_id", nullable = false)
    private Long applicationId;

    @Enumerated(EnumType.STRING)
    @Column(name = "from_stage")
    private ApplicationStage fromStage;

    @Enumerated(EnumType.STRING)
    @Column(name = "to_stage", nullable = false)
    private ApplicationStage toStage;

    @Column(name = "actor_id")
    private Long actorId;

    private String note;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    public ApplicationEvent(Long applicationId, ApplicationStage from, ApplicationStage to, Long actorId, String note) {
        this.applicationId = applicationId;
        this.fromStage = from;
        this.toStage = to;
        this.actorId = actorId;
        this.note = note;
    }
}
