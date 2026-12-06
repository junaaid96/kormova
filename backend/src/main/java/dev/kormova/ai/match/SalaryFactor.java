package dev.kormova.ai.match;

import dev.kormova.ai.match.MatchModels.FactorResult;
import dev.kormova.ai.match.MatchModels.MatchContext;
import dev.kormova.ai.match.MatchModels.Reason;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@Order(4)
public class SalaryFactor implements MatchFactor {
    @Override
    public FactorResult evaluate(MatchContext ctx) {
        var desired = ctx.candidate().desiredSalary();
        var top = ctx.job().salaryMax() != null ? ctx.job().salaryMax() : ctx.job().salaryMin();
        if (top == null) return result(0.6, new Reason(false, "No salary range published"));
        if (desired == null) return result(0.8, new Reason(true, "Salary range is published"));
        if (top >= desired) return result(1.0, new Reason(true, "Pays up to $" + String.format("%,d", top) + ", meeting your $" + String.format("%,d", desired) + " target"));
        var ratio = top / (double) desired;
        return result(Math.max(0, (ratio - 0.6) / 0.4), new Reason(false, "Tops out at $" + String.format("%,d", top) + ", below your $" + String.format("%,d", desired) + " target"));
    }

    private FactorResult result(double score, Reason reason) {
        return new FactorResult("salary", "Salary", 10, score, List.of(reason));
    }
}
