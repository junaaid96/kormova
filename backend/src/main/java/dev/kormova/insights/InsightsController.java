package dev.kormova.insights;

import dev.kormova.job.ExperienceLevel;
import dev.kormova.job.JobCategory;
import dev.kormova.job.WorkMode;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Tag(name = "Market insights")
public class InsightsController {
    private final SalaryInsightsService salaries;

    public InsightsController(SalaryInsightsService salaries) {
        this.salaries = salaries;
    }

    @GetMapping("/api/insights/salaries")
    @Operation(summary = "Salary transparency: percentiles and bands from live, published jobs")
    SalaryInsightsService.Insights salaries(@RequestParam(required = false) JobCategory category,
                                            @RequestParam(required = false) ExperienceLevel level,
                                            @RequestParam(required = false) WorkMode workMode) {
        return salaries.insights(category, level, workMode);
    }
}
