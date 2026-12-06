package dev.kormova.ai.match;

import dev.kormova.ai.SkillCatalog;
import dev.kormova.ai.match.MatchModels.FactorResult;
import dev.kormova.ai.match.MatchModels.MatchContext;
import dev.kormova.ai.match.MatchModels.Reason;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

@Component
@Order(1)
public class SkillFactor implements MatchFactor {
    static final String KEY = "skills";
    private final SkillCatalog catalog;

    public SkillFactor(SkillCatalog catalog) {
        this.catalog = catalog;
    }

    @Override
    public FactorResult evaluate(MatchContext ctx) {
        var required = catalog.canonicalAll(ctx.job().skills());
        if (required.isEmpty()) {
            return new FactorResult(KEY, "Skills", 45, 0.6, List.of(new Reason(true, "The posting lists no specific skills")));
        }
        double total = 0;
        var exact = new ArrayList<String>();
        var partial = new ArrayList<String>();
        var missing = new ArrayList<String>();
        for (var skill : required) {
            var credit = catalog.credit(skill, ctx.candidate().skills());
            total += credit;
            if (credit >= 1) exact.add(skill);
            else if (credit > 0) partial.add(skill);
            else missing.add(skill);
        }
        var reasons = new ArrayList<Reason>();
        if (!exact.isEmpty()) reasons.add(new Reason(true, "You have " + exact.size() + " of " + required.size() + " required skills: " + String.join(", ", exact.subList(0, Math.min(5, exact.size())))));
        if (!partial.isEmpty()) reasons.add(new Reason(true, "Related experience counts toward " + String.join(", ", partial)));
        if (!missing.isEmpty()) reasons.add(new Reason(false, "Missing: " + String.join(", ", missing.subList(0, Math.min(5, missing.size())))));
        return new FactorResult(KEY, "Skills", 45, total / required.size(), reasons);
    }
}
