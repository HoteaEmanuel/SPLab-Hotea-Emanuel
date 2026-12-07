package com.example.spacemission.state;

import com.example.spacemission.model.Location;
import com.example.spacemission.model.Phase;
import com.example.spacemission.model.PhaseStatus;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PhaseLifecycleTest {

    private Phase phase() {
        return new Phase("Launch", Location.EARTH, Location.LEO);
    }

    private Phase active() {
        Phase phase = phase();
        phase.start();
        return phase;
    }

    private Phase completed() {
        Phase phase = active();
        phase.complete();
        return phase;
    }

    @Test
    void newPhaseIsPlannedAndEditable() {
        Phase phase = phase();

        assertThat(phase.getStatus()).isEqualTo(PhaseStatus.PLANNED);
        phase.checkEditable();
    }

    @Test
    void startMovesPlannedToActive() {
        Phase phase = phase();

        phase.start();

        assertThat(phase.getStatus()).isEqualTo(PhaseStatus.ACTIVE);
    }

    @Test
    void completeMovesActiveToCompleted() {
        Phase phase = active();

        phase.complete();

        assertThat(phase.getStatus()).isEqualTo(PhaseStatus.COMPLETED);
    }

    @Test
    void aPlannedPhaseCannotBeCompletedOrReset() {
        Phase phase = phase();

        assertThatThrownBy(phase::complete)
                .isInstanceOf(IllegalPhaseTransitionException.class)
                .hasMessage("Cannot complete a phase that is PLANNED");
        assertThatThrownBy(phase::reset)
                .isInstanceOf(IllegalPhaseTransitionException.class)
                .hasMessage("Cannot reset a phase that is PLANNED");
        assertThat(phase.getStatus()).isEqualTo(PhaseStatus.PLANNED);
    }

    @Test
    void anActivePhaseCannotBeStartedAgain() {
        Phase phase = active();

        assertThatThrownBy(phase::start)
                .isInstanceOf(IllegalPhaseTransitionException.class)
                .hasMessage("Cannot start a phase that is ACTIVE");
        assertThat(phase.getStatus()).isEqualTo(PhaseStatus.ACTIVE);
    }

    @Test
    void aCompletedPhaseCannotBeStartedOrCompletedAgain() {
        Phase phase = completed();

        assertThatThrownBy(phase::start).isInstanceOf(IllegalPhaseTransitionException.class);
        assertThatThrownBy(phase::complete).isInstanceOf(IllegalPhaseTransitionException.class);
        assertThat(phase.getStatus()).isEqualTo(PhaseStatus.COMPLETED);
    }

    @Test
    void resetSendsAnActiveOrCompletedPhaseBackToPlanned() {
        Phase aborted = active();
        Phase finished = completed();

        aborted.reset();
        finished.reset();

        assertThat(aborted.getStatus()).isEqualTo(PhaseStatus.PLANNED);
        assertThat(finished.getStatus()).isEqualTo(PhaseStatus.PLANNED);
    }

    @Test
    void onlyAPlannedPhaseCanBeEdited() {
        assertThatThrownBy(active()::checkEditable)
                .isInstanceOf(IllegalPhaseTransitionException.class)
                .hasMessage("Cannot edit a phase that is ACTIVE");
        assertThatThrownBy(completed()::checkEditable)
                .isInstanceOf(IllegalPhaseTransitionException.class)
                .hasMessage("Cannot edit a phase that is COMPLETED");
    }

    @Test
    void aResetPhaseCanBeEditedAndRunAgain() {
        Phase phase = completed();

        phase.reset();
        phase.checkEditable();
        phase.start();
        phase.complete();

        assertThat(phase.getStatus()).isEqualTo(PhaseStatus.COMPLETED);
    }

    @Test
    void theExceptionCarriesTheStatusItWasRaisedFor() {
        Phase phase = completed();

        assertThatThrownBy(phase::start)
                .isInstanceOfSatisfying(IllegalPhaseTransitionException.class,
                        e -> assertThat(e.getStatus()).isEqualTo(PhaseStatus.COMPLETED));
    }

    @Test
    void everyStatusHasAStateThatReportsItself() {
        for (PhaseStatus status : PhaseStatus.values()) {
            assertThat(PhaseStates.of(status).status()).isEqualTo(status);
        }
    }
}
