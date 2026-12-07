package mnc;

import core.*;
import java.util.*;
import java.util.random.RandomGenerator;

/**
 * Stage 16: Shepard-Metzler Mental Rotation & Spatial Orientation.
 * Evaluates whether two rotated symbolic configurations are identical or mirrored.
 */
public class MentalRotationParadigm extends MncAptitudeParadigm {

    private static final String[][] PAIRS = {
            {"↱  ↴", "↳  ↰", "Same"},
            {"↱  ↴", "↰  ↴", "Mirrored"},
            {"⬔  ⬕", "⬕  ⬔", "Same"},
            {"⬔  ⬕", "⬔  ⬔", "Mirrored"},
            {"▛  ▟", "▟  ▛", "Same"},
            {"▛  ▟", "▛  ▜", "Mirrored"}
    };
    private final int totalTrials;
    private final RandomGenerator rng;

    public MentalRotationParadigm(double scale, RandomGenerator rng) {
        super(ParadigmId.MENTAL_ROTATION, "Spatial Rotation");
        this.totalTrials = Math.max(5, (int) Math.round(10 * scale));
        this.rng = rng;
    }

    @Override
    public String instructions() {
        return "Mentally rotate the first pair by 180° and decide if the second pair is the Same or Mirrored.";
    }

    @Override
    protected void refill(int block) {
        if (block > 1) return;
        for (int t = 0; t < totalTrials; t++) {
            String[] p = PAIRS[rng.nextInt(PAIRS.length)];
            pendingTrials.add(new Trial.Builder(id)
                    .condition(p[2].toUpperCase(Locale.ROOT))
                    .caption("Are these two figures Rotated (Same) or Mirrored?")
                    .stimulus(p[0] + "     vs     " + p[1])
                    .options(List.of("Same", "Mirrored"))
                    .correct(p[2])
                    .timeoutMs(9000)
                    .build());
        }
    }
}
