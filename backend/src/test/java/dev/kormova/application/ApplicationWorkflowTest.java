package dev.kormova.application;

import dev.kormova.common.ApiException;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

import static dev.kormova.application.ApplicationStage.*;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ApplicationWorkflowTest {
    private final ApplicationWorkflow workflow = new ApplicationWorkflow();

    @Test
    void allowsForwardMovesAlongThePipeline() {
        assertThatCode(() -> workflow.ensureEmployerMove(APPLIED, SCREENING)).doesNotThrowAnyException();
        assertThatCode(() -> workflow.ensureEmployerMove(OFFER, HIRED)).doesNotThrowAnyException();
        assertThatCode(() -> workflow.ensureEmployerMove(REJECTED, SCREENING)).doesNotThrowAnyException();
    }

    @Test
    void rejectsIllegalMoves() {
        assertThatThrownBy(() -> workflow.ensureEmployerMove(APPLIED, HIRED)).isInstanceOf(ApiException.class);
        assertThatThrownBy(() -> workflow.ensureEmployerMove(HIRED, INTERVIEW)).isInstanceOf(ApiException.class);
        assertThatThrownBy(() -> workflow.ensureEmployerMove(SCREENING, SCREENING)).isInstanceOf(ApiException.class);
        assertThatThrownBy(() -> workflow.ensureEmployerMove(INTERVIEW, WITHDRAWN))
                .isInstanceOf(ApiException.class).hasMessageContaining("candidate");
    }

    @Test
    void candidateCanOnlyWithdrawActiveApplications() {
        assertThatCode(() -> workflow.ensureCandidateWithdraw(INTERVIEW)).doesNotThrowAnyException();
        assertThatThrownBy(() -> workflow.ensureCandidateWithdraw(HIRED))
                .isInstanceOfSatisfying(ApiException.class, e -> org.assertj.core.api.Assertions.assertThat(e.status()).isEqualTo(HttpStatus.CONFLICT));
    }
}
