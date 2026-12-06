package dev.kormova.insights;

import dev.kormova.job.JobDtos.Responsiveness;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;

/**
 * "Ghosting guard": how fast and how often a company answers applicants, from the pipeline history.
 * A response is the first stage change made after the application was submitted.
 */
@Service
public class ResponsivenessService {
    private final JdbcClient jdbc;

    public ResponsivenessService(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public Responsiveness forCompany(Long companyId) {
        return jdbc.sql("""
                        select count(*) as total,
                               count(r.first_at) as answered,
                               avg(extract(epoch from (r.first_at - a.created_at)) / 86400.0) as avg_days
                        from applications a
                        join jobs j on j.id = a.job_id
                        left join lateral (
                            select min(e.created_at) as first_at from application_events e
                            where e.application_id = a.id and e.from_stage is not null and e.to_stage <> 'WITHDRAWN'
                        ) r on true
                        where j.company_id = :companyId and a.stage <> 'WITHDRAWN'
                        """)
                .param("companyId", companyId)
                .query((rs, i) -> {
                    var total = rs.getLong("total");
                    var answered = rs.getLong("answered");
                    var avg = rs.getObject("avg_days") == null ? null : Math.round(rs.getDouble("avg_days") * 10) / 10.0;
                    Integer rate = total == 0 ? null : (int) Math.round(100.0 * answered / total);
                    return new Responsiveness(avg, rate, total, label(avg, rate, total));
                })
                .single();
    }

    static String label(Double avgDays, Integer rate, long total) {
        if (total < 3 || avgDays == null || rate == null) return "New on Kormova";
        if (avgDays <= 3 && rate >= 80) return "Responds within " + Math.max(1, Math.round(avgDays)) + " days";
        if (avgDays <= 7 && rate >= 60) return "Usually responds within a week";
        return "Slow to respond";
    }
}
