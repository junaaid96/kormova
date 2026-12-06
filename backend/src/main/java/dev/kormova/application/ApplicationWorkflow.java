package dev.kormova.application;

import dev.kormova.common.ApiException;
import org.springframework.stereotype.Component;

/** Guards pipeline moves: employers move candidates along the board, candidates may only withdraw. */
@Component
public class ApplicationWorkflow {

    public void ensureEmployerMove(ApplicationStage from, ApplicationStage to) {
        if (from == to) throw ApiException.badRequest("The application is already in " + to.label());
        if (to == ApplicationStage.WITHDRAWN) throw ApiException.badRequest("Only the candidate can withdraw an application");
        if (!from.next().contains(to)) {
            throw ApiException.conflict("Cannot move an application from " + from.label() + " to " + to.label());
        }
    }

    public void ensureCandidateWithdraw(ApplicationStage from) {
        if (!from.isActive()) throw ApiException.conflict("This application is already closed (" + from.label() + ")");
    }
}
