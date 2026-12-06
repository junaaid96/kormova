package dev.kormova.job;

public enum ExperienceLevel {
    ENTRY("Entry level", 0), MID("Mid level", 2), SENIOR("Senior", 5), LEAD("Lead / Principal", 8);

    private final String label;
    private final int minYears;

    ExperienceLevel(String label, int minYears) {
        this.label = label;
        this.minYears = minYears;
    }

    public String label() {
        return label;
    }

    public int minYears() {
        return minYears;
    }

    public static ExperienceLevel fromYears(int years) {
        if (years >= LEAD.minYears) return LEAD;
        if (years >= SENIOR.minYears) return SENIOR;
        if (years >= MID.minYears) return MID;
        return ENTRY;
    }
}
