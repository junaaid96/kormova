package dev.kormova.job;

import dev.kormova.ai.JobIndexService;
import dev.kormova.ai.match.MatchService;
import dev.kormova.common.PageResponse;
import dev.kormova.application.ApplicationRepository;
import dev.kormova.job.JobDtos.*;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Hybrid job search: keyword filters in SQL plus (when an embedding model is available) semantic hits from pgvector,
 * faceted counts that ignore their own dimension, and per-candidate personalisation (match score, saved, applied).
 */
@Service
public class JobSearchService {
    private static final int SEMANTIC_TOP_K = 30;

    private final JdbcClient jdbc;
    private final JobRepository jobs;
    private final JobIndexService index;
    private final MatchService match;
    private final SavedJobRepository saved;
    private final ApplicationRepository applications;

    public JobSearchService(JdbcClient jdbc, JobRepository jobs, JobIndexService index, MatchService match,
                            SavedJobRepository saved, ApplicationRepository applications) {
        this.jdbc = jdbc;
        this.jobs = jobs;
        this.index = index;
        this.match = match;
        this.saved = saved;
        this.applications = applications;
    }

    private enum Dim {CATEGORY, TYPE, MODE, LEVEL}

    /** WHERE clause and parameters for a query, optionally leaving one facet dimension out. */
    private record Where(String sql, Map<String, Object> params) {
    }

    private Where where(JobQuery q, List<Long> semanticIds, Dim skip) {
        var sql = new StringBuilder(" from jobs j join companies c on c.id = j.company_id where j.status = 'PUBLISHED'"
                + " and (j.expires_at is null or j.expires_at >= current_date)");
        var params = new HashMap<String, Object>();
        if (q.hasText()) {
            var words = Arrays.stream(q.q().toLowerCase(Locale.ROOT).split("\\s+")).filter(w -> w.length() > 1).limit(6).toList();
            if (!words.isEmpty()) {
                var clauses = new ArrayList<String>();
                for (int i = 0; i < words.size(); i++) {
                    var p = "w" + i;
                    params.put(p, "%" + words.get(i).replace("%", "").replace("_", "") + "%");
                    clauses.add("(j.title ilike :" + p + " or j.skills ilike :" + p + " or coalesce(j.summary,'') ilike :" + p
                            + " or c.name ilike :" + p + " or j.description ilike :" + p + " or j.location ilike :" + p + ")");
                }
                var keyword = String.join(" and ", clauses);
                if (semanticIds.isEmpty()) sql.append(" and ").append(keyword);
                else {
                    sql.append(" and ((").append(keyword).append(") or j.id = any(cast(:sem as bigint[])))");
                    params.put("sem", pgArray(semanticIds));
                }
            }
        }
        addIn(sql, params, skip == Dim.CATEGORY ? List.of() : q.category(), "j.category", "cat");
        addIn(sql, params, skip == Dim.TYPE ? List.of() : q.type(), "j.employment_type", "typ");
        addIn(sql, params, skip == Dim.MODE ? List.of() : q.mode(), "j.work_mode", "mode");
        addIn(sql, params, skip == Dim.LEVEL ? List.of() : q.level(), "j.experience_level", "lvl");
        if (q.location() != null && !q.location().isBlank()) {
            sql.append(" and (j.location ilike :loc or j.work_mode = 'REMOTE')");
            params.put("loc", "%" + q.location().trim() + "%");
        }
        if (q.minSalary() != null && q.minSalary() > 0) {
            sql.append(" and coalesce(j.salary_max, j.salary_min) >= :minSalary");
            params.put("minSalary", q.minSalary());
        }
        if (q.company() != null && !q.company().isBlank()) {
            sql.append(" and c.slug = :company");
            params.put("company", q.company());
        }
        if (q.postedWithinDays() != null && q.postedWithinDays() > 0) {
            sql.append(" and j.published_at >= now() - make_interval(days => :days)");
            params.put("days", q.postedWithinDays());
        }
        return new Where(sql.toString(), params);
    }

    private static void addIn(StringBuilder sql, Map<String, Object> params, List<? extends Enum<?>> values, String column, String name) {
        if (values.isEmpty()) return;
        sql.append(" and ").append(column).append(" in (:").append(name).append(")");
        params.put(name, values.stream().map(Enum::name).toList());
    }

    private static String pgArray(Collection<Long> ids) {
        return ids.stream().map(String::valueOf).collect(Collectors.joining(",", "{", "}"));
    }

    private String orderBy(JobQuery q, List<Long> semanticIds, Map<String, Object> params) {
        return switch (q.sort()) {
            case "salary" -> " order by coalesce(j.salary_max, j.salary_min) desc nulls last, j.published_at desc";
            case "relevance" -> {
                if (!q.hasText()) yield " order by j.featured desc, j.published_at desc";
                params.put("qq", "%" + q.q().replace("%", "") + "%");
                var semantic = "";
                if (!semanticIds.isEmpty()) {
                    params.putIfAbsent("sem", pgArray(semanticIds));
                    semantic = " + coalesce(" + (SEMANTIC_TOP_K + 1) + " - array_position(cast(:sem as bigint[]), j.id), 0) / 6.0";
                }
                yield " order by (case when j.title ilike :qq then 6 else 0 end + case when j.skills ilike :qq then 3 else 0 end"
                        + " + case when j.featured then 1 else 0 end" + semantic + ") desc, j.published_at desc";
            }
            default -> " order by j.published_at desc";
        };
    }

    @Transactional(readOnly = true)
    public SearchResult search(JobQuery q, Long candidateId) {
        var semanticIds = q.hasText() ? index.search(q.q(), SEMANTIC_TOP_K) : List.<Long>of();
        var where = where(q, semanticIds, null);
        var params = new HashMap<>(where.params());
        var total = jdbc.sql("select count(*)" + where.sql()).params(params).query(Long.class).single();

        List<Job> pageJobs;
        Map<Long, Integer> scores = Map.of();
        if ("match".equals(q.sort()) && candidateId != null) {
            var allIds = jdbc.sql("select j.id" + where.sql() + " order by j.published_at desc limit 400").params(params).query(Long.class).list();
            var all = jobs.findByIdIn(allIds);
            scores = match.scores(candidateId, all);
            var finalScores = scores;
            pageJobs = all.stream()
                    .sorted(Comparator.comparing((Job j) -> finalScores.getOrDefault(j.getId(), 0)).reversed())
                    .skip((long) q.page() * q.size()).limit(q.size()).toList();
        } else {
            var order = orderBy(q, semanticIds, params);
            params.put("limit", q.size());
            params.put("offset", q.page() * q.size());
            var ids = jdbc.sql("select j.id" + where.sql() + order + " limit :limit offset :offset").params(params).query(Long.class).list();
            var byId = jobs.findByIdIn(ids).stream().collect(Collectors.toMap(Job::getId, Function.identity()));
            pageJobs = ids.stream().map(byId::get).filter(Objects::nonNull).toList();
            if (candidateId != null) scores = match.scores(candidateId, pageJobs);
        }
        var cards = personalize(pageJobs, candidateId, scores);
        var totalPages = (int) Math.ceil(total / (double) q.size());
        var page = new PageResponse<>(cards, q.page(), q.size(), total, totalPages);
        return new SearchResult(page, facets(q, semanticIds), !semanticIds.isEmpty(), candidateId != null && !scores.isEmpty());
    }

    /** Turns jobs into cards with the viewer's match score, saved and applied flags. */
    public List<JobCard> personalize(List<Job> list, Long candidateId, Map<Long, Integer> scores) {
        if (list.isEmpty()) return List.of();
        var ids = list.stream().map(Job::getId).toList();
        Set<Long> savedIds = candidateId == null ? Set.of() : saved.savedAmong(candidateId, ids);
        Set<Long> appliedIds = candidateId == null ? Set.of() : applications.appliedAmong(candidateId, ids);
        return list.stream().map(j -> JobMapper.card(j, scores.get(j.getId()), savedIds.contains(j.getId()), appliedIds.contains(j.getId()))).toList();
    }

    private Facets facets(JobQuery q, List<Long> semanticIds) {
        return new Facets(
                facet(q, semanticIds, Dim.CATEGORY, "j.category", v -> JobCategory.valueOf(v).label()),
                facet(q, semanticIds, Dim.TYPE, "j.employment_type", v -> EmploymentType.valueOf(v).label()),
                facet(q, semanticIds, Dim.MODE, "j.work_mode", v -> WorkMode.valueOf(v).label()),
                facet(q, semanticIds, Dim.LEVEL, "j.experience_level", v -> ExperienceLevel.valueOf(v).label()));
    }

    private List<FacetValue> facet(JobQuery q, List<Long> semanticIds, Dim dim, String column, Function<String, String> label) {
        var where = where(q, semanticIds, dim);
        return jdbc.sql("select " + column + " as v, count(*) as n" + where.sql() + " group by " + column + " order by n desc")
                .params(where.params())
                .query((rs, i) -> new FacetValue(rs.getString("v"), label.apply(rs.getString("v")), rs.getLong("n")))
                .list();
    }
}
