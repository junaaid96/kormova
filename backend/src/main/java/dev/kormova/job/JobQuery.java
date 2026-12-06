package dev.kormova.job;

import java.util.List;

/** Search criteria for the public job board (all optional). */
public record JobQuery(String q, List<JobCategory> category, List<EmploymentType> type, List<WorkMode> mode,
                       List<ExperienceLevel> level, String location, Integer minSalary, String company,
                       Integer postedWithinDays, String sort, int page, int size) {

    public JobQuery {
        category = category == null ? List.of() : category;
        type = type == null ? List.of() : type;
        mode = mode == null ? List.of() : mode;
        level = level == null ? List.of() : level;
        q = q == null ? null : q.trim();
        sort = sort == null || sort.isBlank() ? (q != null && !q.isBlank() ? "relevance" : "newest") : sort;
        page = Math.max(0, page);
        size = Math.clamp(size, 1, 50);
    }

    public boolean hasText() {
        return q != null && !q.isBlank();
    }
}
