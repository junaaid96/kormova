package dev.kormova.ai.match;

import dev.kormova.ai.match.MatchModels.FactorResult;
import dev.kormova.ai.match.MatchModels.MatchContext;
import dev.kormova.ai.match.MatchModels.Reason;
import dev.kormova.job.ExperienceLevel;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@Order(2)
public class ExperienceFactor implements MatchFactor {
    @Override
    public FactorResult evaluate(MatchContext ctx) {
        var years = ctx.candidate().yearsExperience();
        var level = ctx.job().level();
        var needed = level.minYears();
        double score;
        Reason reason;
        if (years >= needed) {
            var overqualified = level == ExperienceLevel.ENTRY && years >= ExperienceLevel.SENIOR.minYears()
                    || level == ExperienceLevel.MID && years >= ExperienceLevel.LEAD.minYears() + 2;
            score = overqualified ? 0.7 : 1.0;
            reason = overqualified
                    ? new Reason(false, "With " + years + " years you may be overqualified for a " + level.label().toLowerCase() + " role")
                    : new Reason(true, years + " years of experience fits a " + level.label().toLowerCase() + " role");
        } else {
            score = Math.max(0, 1.0 - (needed - years) / (double) Math.max(needed, 1));
            reason = new Reason(false, "The role expects about " + needed + "+ years; you have " + years);
        }
        return new FactorResult("experience", "Experience", 20, score, List.of(reason));
    }
}
