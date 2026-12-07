package ui;

import core.Paradigm;
import core.ParadigmId;
import executivefunction.FlankerGoNoGoParadigm;
import executivefunction.StroopParadigm;
import executivefunction.TaskSwitchParadigm;
import verbalrecall.AnagramFluencyParadigm;
import verbalrecall.DelayedRecallParadigm;
import workingmemory.DualNBackParadigm;
import workingmemory.OperationSpanParadigm;
import workingmemory.SpatialMatrixParadigm;

import java.util.random.RandomGenerator;

/**
 * Central factory registry for creating psychometric paradigm instances.
 * Supports scaling parameters (e.g. 0.5 for Quick Mode evaluation).
 */
public final class ParadigmRegistry {

    private ParadigmRegistry() {}

    public static Paradigm create(ParadigmId id, double scale, RandomGenerator rng) {
        return switch (id) {
            case SPATIAL_MATRIX -> new SpatialMatrixParadigm(scale, rng);
            case OSPAN -> new OperationSpanParadigm(scale, rng);
            case DUAL_NBACK -> new DualNBackParadigm(scale, rng);
            case STROOP -> new StroopParadigm(scale, rng);
            case TASK_SWITCH -> new TaskSwitchParadigm(scale, rng);
            case FLANKER_GNG -> new FlankerGoNoGoParadigm(scale, rng);
            case ANAGRAM -> new AnagramFluencyParadigm(scale, rng);
            case DELAYED_RECALL -> new DelayedRecallParadigm(scale, rng);
        };
    }
}
