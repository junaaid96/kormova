package dev.kormova.analytics;

import dev.kormova.analytics.AnalyticsDtos.Point;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

/** Daily time series with zero-filled gaps (generate_series), shared by all dashboards (DRY). */
@Component
public class SeriesQueries {
    private final JdbcClient jdbc;

    public SeriesQueries(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    /** @param fromWhere SQL after SELECT ... e.g. "from applications a where ..." with a timestamp column {@code tsColumn} */
    public List<Point> daily(int days, String tsColumn, String fromWhere, Map<String, Object> params) {
        var sql = "with d as (select generate_series(current_date - (:days - 1), current_date, interval '1 day')::date as day) "
                + "select d.day, coalesce(x.n, 0) as n from d left join (select (" + tsColumn + ")::date as day, count(*) as n "
                + fromWhere + " group by 1) x on x.day = d.day order by d.day";
        var all = new java.util.HashMap<>(params);
        all.put("days", days);
        return jdbc.sql(sql).params(all).query((rs, i) -> new Point(rs.getDate("day").toLocalDate(), rs.getLong("n"))).list();
    }
}
