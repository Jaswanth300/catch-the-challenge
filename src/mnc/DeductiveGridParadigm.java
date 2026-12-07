package mnc;

import core.*;
import java.util.*;
import java.util.random.RandomGenerator;

/**
 * MNC Interview Paradigm 1: Deductive 4x4 Symbol Grid (Accenture / Capgemini / Aon Cut-e).
 * Candidate deduces the missing symbol (?) in a 4x4 Latin-square grid with no repeats per row/column.
 */
public class DeductiveGridParadigm extends MncAptitudeParadigm {

    private static final String[] SYMBOLS = {"▲", "◆", "●", "■"};
    private final int totalTrials;
    private final RandomGenerator rng;

    public DeductiveGridParadigm(double scale, RandomGenerator rng) {
        super(ParadigmId.DEDUCTIVE_GRID, "Deductive Logic Index");
        this.totalTrials = Math.max(4, (int) Math.round(10 * scale));
        this.rng = rng;
    }

    @Override
    public String instructions() {
        return "Each row and column contains ▲, ◆, ●, ■ exactly once. Deduce the symbol at '?'.";
    }

    @Override
    protected void refill(int block) {
        if (block > 1) return;
        for (int t = 0; t < totalTrials; t++) {
            int[][] grid = generateLatinSquare();
            int targetR = rng.nextInt(4);
            int targetC = rng.nextInt(4);
            String answer = SYMBOLS[grid[targetR][targetC]];

            StringBuilder sb = new StringBuilder();
            for (int r = 0; r < 4; r++) {
                for (int c = 0; c < 4; c++) {
                    if (r == targetR && c == targetC) {
                        sb.append("?");
                    } else if (r != targetR && c != targetC && rng.nextDouble() < 0.45) {
                        sb.append("·");
                    } else {
                        sb.append(SYMBOLS[grid[r][c]]);
                    }
                    if (c < 3) sb.append("  ");
                }
                if (r < 3) sb.append("\n");
            }

            pendingTrials.add(new Trial.Builder(id)
                    .condition("LATIN_4X4")
                    .caption("Deduce the missing symbol at '?' (No repeats in row or column)")
                    .stimulus(sb.toString())
                    .options(Arrays.asList(SYMBOLS))
                    .correct(answer)
                    .timeoutMs(15000)
                    .build());
        }
    }

    private int[][] generateLatinSquare() {
        int[][] base = {
                {0, 1, 2, 3},
                {1, 0, 3, 2},
                {2, 3, 0, 1},
                {3, 2, 1, 0}
        };
        List<Integer> symPerm = new ArrayList<>(List.of(0, 1, 2, 3));
        Collections.shuffle(symPerm, new Random(rng.nextLong()));
        List<Integer> rowPerm = new ArrayList<>(List.of(0, 1, 2, 3));
        Collections.shuffle(rowPerm, new Random(rng.nextLong()));
        int[][] out = new int[4][4];
        for (int r = 0; r < 4; r++) {
            for (int c = 0; c < 4; c++) {
                out[r][c] = symPerm.get(base[rowPerm.get(r)][c]);
            }
        }
        return out;
    }

    @Override
    public Optional<String> hint(Trial trial, int hintsSoFar) {
        if (hintsSoFar == 0) {
            return Optional.of("Check which of ▲ ◆ ● ■ is absent from both the '?' row and column.");
        }
        return Optional.empty();
    }
}
