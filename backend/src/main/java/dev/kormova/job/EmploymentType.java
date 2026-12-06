package dev.kormova.job;

public enum EmploymentType {
    FULL_TIME("Full-time"), PART_TIME("Part-time"), CONTRACT("Contract"), INTERNSHIP("Internship");

    private final String label;

    EmploymentType(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }
}
