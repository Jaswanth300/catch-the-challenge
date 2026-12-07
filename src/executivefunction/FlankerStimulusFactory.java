package executivefunction;

import core.AbstractParadigm;
import core.ParadigmId;
import core.StimulusFactory;
import core.Trial;

import java.util.List;
import java.util.Random;
import java.util.random.RandomGenerator;

/**
 * Stimulus factory for Eriksen Flanker & Go/No-Go motor impulse restraint.
 * Generates congruent, incongruent, neutral arrow arrays with probabilistic No-Go stop cues.
 *
 * @author Naga Jaswanth B (Reg: 192424300)
 */
public class FlankerStimulusFactory implements StimulusFactory<Trial> {

    private final RandomGenerator rng;

    public FlankerStimulusFactory() {
        this(new Random());
    }

    public FlankerStimulusFactory(RandomGenerator rng) {
        this.rng = rng;
    }

    @Override
    public Trial create(int trialIndex) {
        boolean isNoGo = rng.nextDouble() < 0.20; // 20% probabilistic Red No-Go
        boolean targetPointsLeft = rng.nextBoolean();
        int arrowType = rng.nextInt(isNoGo ? 2 : 3); // 0=congruent, 1=incongruent, 2=neutral

        String arrows;
        String condition;

        if (isNoGo) {
            condition = "NoGo_Stop";
            arrows = targetPointsLeft ? "< < < < <" : "> > > > >";
        } else {
            switch (arrowType) {
                case 1 -> {
                    condition = "Incongruent_Go";
                    arrows = targetPointsLeft ? "> > < > >" : "< < > < <";
                }
                case 2 -> {
                    condition = "Neutral_Go";
                    arrows = targetPointsLeft ? "- - < - -" : "- - > - -";
                }
                default -> {
                    condition = "Congruent_Go";
                    arrows = targetPointsLeft ? "< < < < <" : "> > > > >";
                }
            }
        }

        String caption = isNoGo ?
                "RED ALERT: NO-GO TRIAL — INHIBIT ALL RESPONSES (WITHHOLD)" :
                "Indicate direction of the CENTER target arrow";
        String inkHex = isNoGo ? "#FF5252" : "#00E5FF";
        String correct = isNoGo ? AbstractParadigm.WITHHOLD_SENTINEL : (targetPointsLeft ? "Left" : "Right");

        return new Trial.Builder(ParadigmId.FLANKER_GNG)
                .condition(condition)
                .caption(caption)
                .stimulus(arrows)
                .inkHex(inkHex)
                .redSignal(isNoGo)
                .options(List.of("Left", "Right"))
                .correct(correct)
                .timeoutMs(1200)
                .build();
    }
}
