package mnc;

import core.*;
import java.util.*;
import java.util.random.RandomGenerator;

/**
 * MNC Interview Paradigm 3: Raven's Progressive Pattern Matrix (SHL / Google / Goldman Sachs).
 * Candidate identifies the missing 9th element in a 3x3 geometric progression matrix.
 */
public class PatternMatrixParadigm extends MncAptitudeParadigm {

    private static final String[] SHAPES = {"△", "◇", "○", "□"};
    private static final String[] FILLS = {"▲", "◆", "●", "■"};
    private final int totalTrials;
    private final RandomGenerator rng;

    public PatternMatrixParadigm(double scale, RandomGenerator rng) {
        super(ParadigmId.PATTERN_MATRIX, "Fluid IQ Index");
        this.totalTrials = Math.max(4, (int) Math.round(10 * scale));
        this.rng = rng;
    }

    @Override
    public String instructions() {
        return "Analyze the row and column pattern across the 3x3 matrix and choose the missing '?' tile.";
    }

    @Override
    protected void refill(int block) {
        if (block > 1) return;
        for (int t = 0; t < totalTrials; t++) {
            int offset = rng.nextInt(4);
            boolean filled = rng.nextBoolean();
            String[] pool = filled ? FILLS : SHAPES;

            StringBuilder sb = new StringBuilder();
            String answer = "";
            for (int r = 0; r < 3; r++) {
                for (int c = 0; c < 3; c++) {
                    String sym = pool[(offset + r + c) % 4];
                    if (r == 2 && c == 2) {
                        answer = sym;
                        sb.append("?");
                    } else {
                        sb.append(sym);
                    }
                    if (c < 2) sb.append("   ");
                }
                if (r < 2) sb.append("\n");
            }

            pendingTrials.add(new Trial.Builder(id)
                    .condition("RAVEN_3X3")
                    .caption("Complete the 3×3 Progressive Pattern Matrix")
                    .stimulus(sb.toString())
                    .options(Arrays.asList(pool))
                    .correct(answer)
                    .timeoutMs(15000)
                    .build());
        }
    }
}
