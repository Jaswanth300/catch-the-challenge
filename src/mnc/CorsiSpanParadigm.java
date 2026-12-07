package mnc;

import core.*;
import java.util.*;
import java.util.random.RandomGenerator;

/**
 * Stage 15: Corsi Block Visuospatial Sequence Memory.
 * Presents a 3x3 spatial sequence and probes whether a target step matches the memorized order.
 */
public class CorsiSpanParadigm extends MncAptitudeParadigm {

    private final int totalTrials;
    private final RandomGenerator rng;

    public CorsiSpanParadigm(double scale, RandomGenerator rng) {
        super(ParadigmId.CORSI_SPAN, "Visuospatial Sequence");
        this.totalTrials = Math.max(4, (int) Math.round(8 * scale));
        this.rng = rng;
    }

    @Override
    public String instructions() {
        return "Memorize the lit sequence on the 3x3 board, then verify if the highlighted block was in the sequence.";
    }

    @Override
    protected void refill(int block) {
        if (block > 1) return;
        for (int t = 0; t < totalTrials; t++) {
            List<Integer> cells = new ArrayList<>();
            for (int i = 0; i < 9; i++) cells.add(i);
            Collections.shuffle(cells, new Random(rng.nextLong()));
            List<Integer> seq = cells.subList(0, 4);

            boolean isTarget = rng.nextBoolean();
            int probe = isTarget ? seq.get(rng.nextInt(seq.size())) : cells.get(4 + rng.nextInt(5));

            pendingTrials.add(new Trial.Builder(id)
                    .condition(isTarget ? "CORSI_MATCH" : "CORSI_FOIL")
                    .caption("Memorize the 4 glowing cubes, then check the orange probe")
                    .gridSize(3)
                    .lit(seq)
                    .probe(probe)
                    .options(List.of("Yes", "No"))
                    .correct(isTarget ? "Yes" : "No")
                    .exposureMs(1500)
                    .timeoutMs(10000)
                    .build());
        }
    }
}
