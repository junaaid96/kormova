package dev.kormova.insights;

import dev.kormova.ai.SkillCatalog;
import dev.kormova.job.*;
import dev.kormova.job.JobDtos.SalaryComparison;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

/**
 * Salary transparency from the platform's own published ranges (midpoints): percentiles per slice, level ladder,
 * remote premium, top-paying skills and a "this job vs market" comparison. Pure SQL statistics, no AI needed.
 */
@Service
public class SalaryInsightsService {
    private final JdbcClient jdbc;
    private final SkillCatalog catalog;

    public SalaryInsightsService(JdbcClient jdbc, SkillCatalog catalog) {
        this.jdbc = jdbc;
        this.catalog = catalog;
    }

    public record Band(String key, String label, long count, Integer p25, Integer median, Integer p75) {
    }

    public record SkillPay(String skill, long jobs, Integer median) {
    }

    public record Insights(JobCategory category, ExperienceLevel level, WorkMode workMode, long sampleSize,
                           Integer min, Integer p25, Integer median, Integer p75, Integer max, List<Band> byLevel,
                           List<Band> byWorkMode, List<Band> byCategory, List<SkillPay> topSkills,
                           Integer remotePremiumPercent, long jobsWithoutSalary, List<String> highlights) {
    }

    private static final String MID = "((coalesce(j.salary_min, j.salary_max) + coalesce(j.salary_max, j.salary_min)) / 2.0)";
    private static final String BASE = " from jobs j where j.status = 'PUBLISHED' and coalesce(j.salary_min, j.salary_max) is not null";

    private record Filter(String sql, Map<String, Object> params) {
    }

    private Filter filter(JobCategory category, ExperienceLevel level, WorkMode mode) {
        var sql = new StringBuilder();
        var params = new HashMap<String, Object>();
        if (category != null) {
            sql.append(" and j.category = :cat");
            params.put("cat", category.name());
        }
        if (level != null) {
            sql.append(" and j.experience_level = :lvl");
            params.put("lvl", level.name());
        }
        if (mode != null) {
            sql.append(" and j.work_mode = :mode");
            params.put("mode", mode.name());
        }
        return new Filter(sql.toString(), params);
    }

    @Transactional(readOnly = true)
    public Insights insights(JobCategory category, ExperienceLevel level, WorkMode mode) {
        var f = filter(category, level, mode);
        var stats = jdbc.sql("select count(*) n, min(" + MID + ") mn, percentile_cont(0.25) within group (order by " + MID + ") p25, "
                        + "percentile_cont(0.5) within group (order by " + MID + ") p50, percentile_cont(0.75) within group (order by " + MID + ") p75, "
                        + "max(" + MID + ") mx" + BASE + f.sql())
                .params(f.params())
                .query((rs, i) -> new long[]{rs.getLong("n"), round(rs.getObject("mn")), round(rs.getObject("p25")),
                        round(rs.getObject("p50")), round(rs.getObject("p75")), round(rs.getObject("mx"))})
                .single();
        var byLevel = bands(filter(category, null, mode), "j.experience_level", v -> ExperienceLevel.valueOf(v).label(),
                Comparator.comparing(b -> ExperienceLevel.valueOf(b.key()).ordinal()));
        var byMode = bands(filter(category, level, null), "j.work_mode", v -> WorkMode.valueOf(v).label(),
                Comparator.comparing(b -> WorkMode.valueOf(b.key()).ordinal()));
        var byCategory = bands(filter(null, level, mode), "j.category", v -> JobCategory.valueOf(v).label(),
                Comparator.comparing(Band::median, Comparator.nullsLast(Comparator.reverseOrder())));
        var noSalary = jdbc.sql("select count(*) from jobs j where j.status = 'PUBLISHED' and j.salary_min is null and j.salary_max is null"
                + f.sql()).params(f.params()).query(Long.class).single();
        var remote = byMode.stream().filter(b -> b.key().equals("REMOTE")).findFirst().map(Band::median).orElse(null);
        var onsite = byMode.stream().filter(b -> b.key().equals("ONSITE")).findFirst().map(Band::median).orElse(null);
        Integer premium = remote != null && onsite != null && onsite > 0 ? (int) Math.round(100.0 * (remote - onsite) / onsite) : null;
        var skills = topSkills(f);
        var insights = new Insights(category, level, mode, stats[0], nz(stats[1]), nz(stats[2]), nz(stats[3]), nz(stats[4]), nz(stats[5]),
                byLevel, byMode, byCategory, skills, premium, noSalary, List.of());
        return withHighlights(insights);
    }

    private static Integer nz(long v) {
        return v < 0 ? null : (int) v;
    }

    private static long round(Object o) {
        return o == null ? -1 : Math.round(((Number) o).doubleValue() / 500.0) * 500;
    }

    private List<Band> bands(Filter f, String column, java.util.function.Function<String, String> label, Comparator<Band> order) {
        return jdbc.sql("select " + column + " k, count(*) n, percentile_cont(0.25) within group (order by " + MID + ") p25, "
                        + "percentile_cont(0.5) within group (order by " + MID + ") p50, percentile_cont(0.75) within group (order by " + MID + ") p75"
                        + BASE + f.sql() + " group by " + column)
                .params(f.params())
                .query((rs, i) -> new Band(rs.getString("k"), label.apply(rs.getString("k")), rs.getLong("n"),
                        nz(round(rs.getObject("p25"))), nz(round(rs.getObject("p50"))), nz(round(rs.getObject("p75")))))
                .list().stream().sorted(order).toList();
    }

    private List<SkillPay> topSkills(Filter f) {
        var rows = jdbc.sql("select j.skills s, " + MID + " m" + BASE + f.sql()).params(f.params())
                .query((rs, i) -> Map.entry(rs.getString("s"), rs.getDouble("m"))).list();
        var bySkill = new HashMap<String, List<Double>>();
        for (var row : rows) {
            for (var s : catalog.canonicalAll(dev.kormova.common.Csv.split(row.getKey()))) {
                bySkill.computeIfAbsent(s, k -> new ArrayList<>()).add(row.getValue());
            }
        }
        return bySkill.entrySet().stream().filter(e -> e.getValue().size() >= 3)
                .map(e -> new SkillPay(e.getKey(), e.getValue().size(), (int) round(median(e.getValue()))))
                .sorted(Comparator.comparing(SkillPay::median).reversed()).limit(10).toList();
    }

    static double median(List<Double> values) {
        var sorted = values.stream().sorted().toList();
        var n = sorted.size();
        return n % 2 == 1 ? sorted.get(n / 2) : (sorted.get(n / 2 - 1) + sorted.get(n / 2)) / 2;
    }

    private Insights withHighlights(Insights i) {
        var h = new ArrayList<String>();
        if (i.median() != null) h.add("Typical pay is $" + fmt(i.median()) + " a year, and half of roles pay between $" + fmt(i.p25()) + " and $" + fmt(i.p75()) + ".");
        if (i.remotePremiumPercent() != null) {
            h.add(i.remotePremiumPercent() >= 0 ? "Remote roles pay " + i.remotePremiumPercent() + "% more than on-site roles."
                    : "Remote roles pay " + Math.abs(i.remotePremiumPercent()) + "% less than on-site roles.");
        }
        var levels = i.byLevel();
        if (levels.size() >= 2 && levels.getFirst().median() != null && levels.getLast().median() != null && levels.getFirst().median() > 0) {
            var jump = Math.round(100.0 * (levels.getLast().median() - levels.getFirst().median()) / levels.getFirst().median());
            h.add("Moving from " + levels.getFirst().label().toLowerCase() + " to " + levels.getLast().label().toLowerCase() + " raises the median by " + jump + "%.");
        }
        if (!i.topSkills().isEmpty()) h.add(i.topSkills().getFirst().skill() + " is the best-paying skill in this slice (median $" + fmt(i.topSkills().getFirst().median()) + ").");
        var total = i.sampleSize() + i.jobsWithoutSalary();
        if (total > 0) h.add(Math.round(100.0 * i.sampleSize() / total) + "% of postings here publish a salary range.");
        return new Insights(i.category(), i.level(), i.workMode(), i.sampleSize(), i.min(), i.p25(), i.median(), i.p75(), i.max(),
                i.byLevel(), i.byWorkMode(), i.byCategory(), i.topSkills(), i.remotePremiumPercent(), i.jobsWithoutSalary(), h);
    }

    private static String fmt(Integer v) {
        return v == null ? "?" : String.format("%,d", v);
    }

    /** Compares a posting with published roles of the same category and level. */
    public SalaryComparison compare(Job job) {
        var mid = job.salaryMidpoint();
        var f = filter(job.getCategory(), job.getExperienceLevel(), null);
        var row = jdbc.sql("select count(*) n, percentile_cont(0.5) within group (order by " + MID + ") p50" + BASE + f.sql())
                .params(f.params()).query((rs, i) -> new long[]{rs.getLong("n"), round(rs.getObject("p50"))}).single();
        var median = nz(row[1]);
        if (mid == null || median == null || row[0] < 3) return new SalaryComparison(median, mid, null, row[0], mid == null ? "No salary published" : "Not enough data");
        var diff = (int) Math.round(100.0 * (mid - median) / median);
        var label = diff >= 10 ? "Above market" : diff <= -10 ? "Below market" : "At market";
        return new SalaryComparison(median, mid, diff, row[0], label);
    }
}
