package mnc;

import core.*;
import java.util.*;
import java.util.random.RandomGenerator;

/**
 * Stage 17: Schulte Peripheral Visual Search & Attention Speed.
 * Rapidly locates the row containing a target number inside a scrambled 4x4 grid.
 */
public class SchulteGridParadigm extends MncAptitudeParadigm {

    private final int totalTrials;
    private final RandomGenerator rng;

    public SchulteGridParadigm(double scale, RandomGenerator rng) {
        super(ParadigmId.SCHULTE_TABLE, "Visual Search Speed");
        this.totalTrials = Math.max(5, (int) Math.round(10 * scale));
        this.rng = rng;
    }

    @Override
    public String instructions() {
        return "Scan the 4x4 number grid and select which Row (1-4) contains the target number.";
    }

    @Override
    protected void refill(int block) {
        if (block > 1) return;
        for (int t = 0; t < totalTrials; t++) {
            List<Integer> nums = new ArrayList<>();
            for (int i = 10; i <= 25; i++) nums.add(i);
            Collections.shuffle(nums, new Random(rng.nextLong()));
            int targetIdx = rng.nextInt(16);
            int targetVal = nums.get(targetIdx);
            int targetRow = (targetIdx / 4) + 1;

            StringBuilder sb = new StringBuilder();
            for (int r = 0; r < 4; r++) {
                for (int c = 0; c < 4; c++) {
                    sb.append(nums.get(r * 4 + c));
                    if (c < 3) sb.append("   ");
                }
                if (r < 3) sb.append("\n");
            }

            pendingTrials.add(new Trial.Builder(id)
                    .condition("PERIPHERAL_SCAN")
                    .caption("Locate target  [ " + targetVal + " ]  — Which Row (1–4)?")
                    .stimulus(sb.toString())
                    .options(List.of("Row 1", "Row 2", "Row 3", "Row 4"))
                    .correct("Row " + targetRow)
                    .timeoutMs(8000)
                    .build());
        }
    }
}
