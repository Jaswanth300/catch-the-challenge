package executivefunction;

import core.ParadigmId;
import core.StimulusFactory;
import core.Trial;

import java.util.List;
import java.util.Random;
import java.util.random.RandomGenerator;

/**
 * Stimulus factory for Stroop Color-Word interference assessment.
 * Generates balanced congruent and incongruent color-word stimulus pairs.
 *
 * @author Naga Jaswanth B (Reg: 192424300)
 */
public class StroopStimulusFactory implements StimulusFactory<Trial> {

    public static final String[] COLOR_NAMES = {"Red", "Green", "Blue", "Yellow"};
    public static final String[] COLOR_HEXES = {"#FF5252", "#4CAF50", "#2196F3", "#FFC107"};

    private final RandomGenerator rng;

    public StroopStimulusFactory() {
        this(new Random());
    }

    public StroopStimulusFactory(RandomGenerator rng) {
        this.rng = rng;
    }

    @Override
    public Trial create(int trialIndex) {
        boolean isCongruent = rng.nextBoolean();
        int wordIdx = rng.nextInt(COLOR_NAMES.length);
        int inkIdx;

        if (isCongruent) {
            inkIdx = wordIdx;
        } else {
            inkIdx = (wordIdx + 1 + rng.nextInt(COLOR_NAMES.length - 1)) % COLOR_NAMES.length;
        }

        String word = COLOR_NAMES[wordIdx].toUpperCase();
        String inkHex = COLOR_HEXES[inkIdx];
        String correct = COLOR_NAMES[inkIdx];
        String condition = isCongruent ? "Congruent" : "Incongruent";

        return new Trial.Builder(ParadigmId.STROOP)
                .condition(condition)
                .caption("Identify the INK COLOR — Ignore the printed word!")
                .stimulus(word)
                .inkHex(inkHex)
                .options(List.of(COLOR_NAMES))
                .correct(correct)
                .timeoutMs(2500)
                .build();
    }
}
