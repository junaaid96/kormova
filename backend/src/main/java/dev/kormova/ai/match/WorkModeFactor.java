package dev.kormova.ai.match;

import dev.kormova.ai.match.MatchModels.FactorResult;
import dev.kormova.ai.match.MatchModels.MatchContext;
import dev.kormova.ai.match.MatchModels.Reason;
import dev.kormova.job.WorkMode;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@Order(3)
public class WorkModeFactor implements MatchFactor {
    @Override
    public FactorResult evaluate(MatchContext ctx) {
        var preferred = ctx.candidate().preferredWorkMode();
        var offered = ctx.job().workMode();
        if (preferred == null) return result(0.8, new Reason(true, offered.label() + " work (no preference set)"));
        if (preferred == offered) return result(1.0, new Reason(true, "Matches your " + preferred.label().toLowerCase() + " preference"));
        if (offered == WorkMode.REMOTE) return result(0.9, new Reason(true, "Remote role offers flexibility"));
        if (preferred == WorkMode.REMOTE && offered == WorkMode.HYBRID) return result(0.5, new Reason(false, "Hybrid, while you prefer remote"));
        if (preferred == WorkMode.HYBRID && offered == WorkMode.ONSITE) return result(0.5, new Reason(false, "Fully on-site, while you prefer hybrid"));
        return result(0.25, new Reason(false, offered.label() + ", while you prefer " + preferred.label().toLowerCase()));
    }

    private FactorResult result(double score, Reason reason) {
        return new FactorResult("workMode", "Work mode", 10, score, List.of(reason));
    }
}
