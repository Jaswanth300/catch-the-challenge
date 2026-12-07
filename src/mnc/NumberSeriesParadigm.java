package mnc;

import core.*;
import java.util.*;
import java.util.random.RandomGenerator;

/**
 * MNC Interview Paradigm 4: Quantitative Number Series Induction (Amazon / Goldman Sachs / McKinsey).
 * Evaluates numerical pattern induction under strict time pressure.
 */
public class NumberSeriesParadigm extends MncAptitudeParadigm {

    private final int totalTrials;
    private final RandomGenerator rng;

    public NumberSeriesParadigm(double scale, RandomGenerator rng) {
        super(ParadigmId.NUMBER_SERIES, "Quant Induction Index");
        this.totalTrials = Math.max(5, (int) Math.round(10 * scale));
        this.rng = rng;
    }

    @Override
    public String instructions() {
        return "Identify the mathematical rule and select the next number in the sequence.";
    }

    @Override
    protected void refill(int block) {
        if (block > 1) return;
        for (int t = 0; t < totalTrials; t++) {
            int type = t % 3;
            int[] seq = new int[5];
            int nextVal;
            String cond;

            if (type == 0) {
                // Second-order increasing differences
                cond = "SECOND_ORDER";
                int start = 2 + rng.nextInt(8);
                int step = 2 + rng.nextInt(4);
                int delta = 1 + rng.nextInt(3);
                seq[0] = start;
                for (int i = 1; i < 5; i++) {
                    seq[i] = seq[i - 1] + step;
                    step += delta;
                }
                nextVal = seq[4] + step;
            } else if (type == 1) {
                // Geometric + offset
                cond = "GEOMETRIC_SHIFT";
                int mul = 2;
                int add = 1 + rng.nextInt(4);
                seq[0] = 2 + rng.nextInt(5);
                for (int i = 1; i < 5; i++) {
                    seq[i] = seq[i - 1] * mul + add;
                }
                nextVal = seq[4] * mul + add;
            } else {
                // Fibonacci-like sum
                cond = "FIBONACCI_VARIANT";
                seq[0] = 1 + rng.nextInt(5);
                seq[1] = 2 + rng.nextInt(6);
                for (int i = 2; i < 5; i++) {
                    seq[i] = seq[i - 1] + seq[i - 2];
                }
                nextVal = seq[4] + seq[3];
            }

            String stim = seq[0] + ",  " + seq[1] + ",  " + seq[2] + ",  " + seq[3] + ",  " + seq[4] + ",  ?";
            Set<Integer> opts = new TreeSet<>();
            opts.add(nextVal);
            while (opts.size() < 4) {
                int offset = rng.nextInt(-6, 7);
                if (offset != 0 && nextVal + offset > 0) opts.add(nextVal + offset);
            }
            List<String> optStrs = new ArrayList<>();
            for (int v : opts) optStrs.add(String.valueOf(v));

            pendingTrials.add(new Trial.Builder(id)
                    .condition(cond)
                    .caption("Find the next number in the sequence")
                    .stimulus(stim)
                    .options(optStrs)
                    .correct(String.valueOf(nextVal))
                    .timeoutMs(14000)
                    .build());
        }
    }
}
