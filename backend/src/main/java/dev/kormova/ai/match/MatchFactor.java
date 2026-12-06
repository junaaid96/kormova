package dev.kormova.ai.match;

import dev.kormova.ai.match.MatchModels.FactorResult;
import dev.kormova.ai.match.MatchModels.MatchContext;

/**
 * One explainable dimension of a candidate-job match (Strategy). New factors are added as beans
 * without touching {@link MatchEngine} (open/closed).
 */
public interface MatchFactor {
    /** Whether this factor can be evaluated for the given context (e.g. semantic needs embeddings). */
    default boolean applies(MatchContext ctx) {
        return true;
    }

    FactorResult evaluate(MatchContext ctx);
}
