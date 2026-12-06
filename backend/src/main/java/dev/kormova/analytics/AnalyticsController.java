package dev.kormova.analytics;

import dev.kormova.analytics.AnalyticsDtos.*;
import dev.kormova.security.CurrentUser;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Tag(name = "Dashboards & analytics")
public class AnalyticsController {
    private final AnalyticsService analytics;

    public AnalyticsController(AnalyticsService analytics) {
        this.analytics = analytics;
    }

    @GetMapping("/api/candidate/dashboard")
    CandidateDashboard candidate(Authentication auth) {
        return analytics.candidate(CurrentUser.require(auth));
    }

    @GetMapping("/api/employer/analytics")
    EmployerAnalytics employer(Authentication auth) {
        return analytics.employer(CurrentUser.require(auth));
    }

    @GetMapping("/api/admin/dashboard")
    AdminDashboard admin() {
        return analytics.admin();
    }
}
