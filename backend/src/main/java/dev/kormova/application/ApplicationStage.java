package dev.kormova.application;

import java.util.EnumSet;
import java.util.Set;

/** Applicant-tracking pipeline. Each stage knows where it may go next (a small state machine). */
public enum ApplicationStage {
    APPLIED("Applied"),
    SCREENING("Screening"),
    INTERVIEW("Interview"),
    OFFER("Offer"),
    HIRED("Hired"),
    REJECTED("Not selected"),
    WITHDRAWN("Withdrawn");

    private final String label;

    ApplicationStage(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }

    public Set<ApplicationStage> next() {
        return switch (this) {
            case APPLIED -> EnumSet.of(SCREENING, INTERVIEW, REJECTED, WITHDRAWN);
            case SCREENING -> EnumSet.of(APPLIED, INTERVIEW, REJECTED, WITHDRAWN);
            case INTERVIEW -> EnumSet.of(SCREENING, OFFER, REJECTED, WITHDRAWN);
            case OFFER -> EnumSet.of(INTERVIEW, HIRED, REJECTED, WITHDRAWN);
            case REJECTED -> EnumSet.of(SCREENING);
            case HIRED, WITHDRAWN -> EnumSet.noneOf(ApplicationStage.class);
        };
    }

    public boolean isActive() {
        return this != HIRED && this != REJECTED && this != WITHDRAWN;
    }

    /** Pipeline columns shown on the employer kanban board, in order. */
    public static final Set<ApplicationStage> BOARD = EnumSet.of(APPLIED, SCREENING, INTERVIEW, OFFER, HIRED, REJECTED);
}
