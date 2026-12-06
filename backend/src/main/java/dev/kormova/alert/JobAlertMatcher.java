package dev.kormova.alert;

import dev.kormova.job.Job;
import dev.kormova.job.WorkMode;

import java.util.Arrays;
import java.util.Locale;

/** Decides whether a newly published job satisfies a saved alert. Pure function, unit tested. */
public final class JobAlertMatcher {
    private JobAlertMatcher() {
    }

    public static boolean matches(JobAlert alert, Job job) {
        if (alert.getCategory() != null && alert.getCategory() != job.getCategory()) return false;
        if (alert.getWorkMode() != null && alert.getWorkMode() != job.getWorkMode()) return false;
        if (alert.getExperienceLevel() != null && alert.getExperienceLevel() != job.getExperienceLevel()) return false;
        if (alert.getMinSalary() != null) {
            var top = job.getSalaryMax() != null ? job.getSalaryMax() : job.getSalaryMin();
            if (top == null || top < alert.getMinSalary()) return false;
        }
        if (alert.getLocation() != null && !alert.getLocation().isBlank() && job.getWorkMode() != WorkMode.REMOTE
                && !job.getLocation().toLowerCase(Locale.ROOT).contains(alert.getLocation().toLowerCase(Locale.ROOT).trim())) {
            return false;
        }
        if (alert.getKeywords() != null && !alert.getKeywords().isBlank()) {
            var haystack = (job.getTitle() + " " + job.getSkills() + " " + job.getSummary() + " " + job.getDescription()).toLowerCase(Locale.ROOT);
            return Arrays.stream(alert.getKeywords().toLowerCase(Locale.ROOT).split("[,\\s]+"))
                    .filter(k -> !k.isBlank()).allMatch(haystack::contains);
        }
        return true;
    }
}
