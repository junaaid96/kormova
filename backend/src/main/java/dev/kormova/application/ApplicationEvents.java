package dev.kormova.application;

/** Domain events of the hiring pipeline (observers: notifications, live updates). */
public final class ApplicationEvents {
    private ApplicationEvents() {
    }

    public record Submitted(Long applicationId) {
    }

    public record StageChanged(Long applicationId, ApplicationStage from, ApplicationStage to, Long actorId) {
    }

    public record InterviewScheduled(Long interviewId) {
    }

    public record MessageSent(Long messageId) {
    }
}
