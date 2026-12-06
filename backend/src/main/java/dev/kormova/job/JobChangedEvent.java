package dev.kormova.job;

/** Published whenever a posting is created, edited or changes status (search index, alerts, notifications listen). */
public record JobChangedEvent(Long jobId, JobStatus status, boolean newlyPublished) {
}
