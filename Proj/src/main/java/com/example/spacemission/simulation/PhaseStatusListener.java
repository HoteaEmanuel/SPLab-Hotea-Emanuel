package com.example.spacemission.simulation;

import com.example.spacemission.model.Phase;
import com.example.spacemission.repository.PhaseRepository;
import com.example.spacemission.simulation.SimulationEvent.PhaseCompleted;
import com.example.spacemission.simulation.SimulationEvent.PhaseStarted;
import com.example.spacemission.state.IllegalPhaseTransitionException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.function.Consumer;

@Component
public class PhaseStatusListener implements SimulationListener {

    private static final Logger log = LoggerFactory.getLogger(PhaseStatusListener.class);

    private final PhaseRepository phases;
    private final TransactionTemplate transaction;

    public PhaseStatusListener(PhaseRepository phases, TransactionTemplate transaction) {
        this.phases = phases;
        this.transaction = transaction;
    }

    @Override
    public void onEvent(SimulationEvent event) {
        if (event instanceof PhaseStarted started) {
            apply(started.phaseId(), Phase::start);
        } else if (event instanceof PhaseCompleted completed) {
            apply(completed.phaseId(), Phase::complete);
        }
    }

    private void apply(long phaseId, Consumer<Phase> transition) {
        transaction.executeWithoutResult(status -> phases.findById(phaseId).ifPresentOrElse(phase -> {
            try {
                transition.accept(phase);
            } catch (IllegalPhaseTransitionException e) {
                log.warn("Phase {} left unchanged: {}", phaseId, e.getMessage());
            }
        }, () -> log.warn("Phase {} no longer exists, status not updated", phaseId)));
    }
}
