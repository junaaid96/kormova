package dev.kormova.ai.match;

import dev.kormova.ai.match.MatchModels.FactorResult;
import dev.kormova.ai.match.MatchModels.MatchContext;
import dev.kormova.ai.match.MatchModels.Reason;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.List;

/** Meaning-level similarity of the whole profile and posting (pgvector cosine similarity); only with an embedding model. */
@Component
@Order(5)
public class SemanticFactor implements MatchFactor {
    @Override
    public boolean applies(MatchContext ctx) {
        return ctx.semanticSimilarity() != null;
    }

    @Override
    public FactorResult evaluate(MatchContext ctx) {
        var sim = ctx.semanticSimilarity();
        var score = Math.clamp((sim - 0.45) / 0.35, 0.0, 1.0);
        var reason = score >= 0.6 ? new Reason(true, "Your profile reads very close to this posting (semantic match)")
                : score >= 0.3 ? new Reason(true, "Your profile is related to this posting (semantic match)")
                : new Reason(false, "Your profile and this posting describe different work");
        return new FactorResult("semantic", "Profile similarity", 15, score, List.of(reason));
    }
}
