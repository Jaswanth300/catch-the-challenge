package mnc;

import core.*;
import java.util.*;
import java.util.random.RandomGenerator;

/**
 * MNC Interview Paradigm 5: Pymetrics Balloon Analogue Risk Task (BCG / PwC / Unilever).
 * Evaluates calculated risk-taking vs impulsivity under probabilistic expected-value choices.
 */
public class BalloonRiskParadigm extends MncAptitudeParadigm {

    private final int totalTrials;
    private final RandomGenerator rng;

    public BalloonRiskParadigm(double scale, RandomGenerator rng) {
        super(ParadigmId.BALLOON_RISK, "Risk Calibration Index");
        this.totalTrials = Math.max(5, (int) Math.round(10 * scale));
        this.rng = rng;
    }

    @Override
    public String instructions() {
        return "Evaluate the reward vs. burst risk. Choose 'Pump (+Risk)' when Expected Value > Bank, or 'Bank Safe'.";
    }

    @Override
    protected void refill(int block) {
        if (block > 1) return;
        for (int t = 0; t < totalTrials; t++) {
            int currentPot = (1 + rng.nextInt(6)) * 20;
            int burstPct = 10 + rng.nextInt(7) * 12; // 10% to 82%
            int bonus = 40;
            // EV of pumping = (1 - p) * (currentPot + bonus) vs Safe = currentPot
            double evPump = (1.0 - burstPct / 100.0) * (currentPot + bonus);
            boolean shouldPump = evPump > currentPot;
            String correct = shouldPump ? "Pump (+40)" : "Bank Safe";

            String stim = "Pot: " + currentPot + " pts  |  Burst Risk: " + burstPct + "%";
            pendingTrials.add(new Trial.Builder(id)
                    .condition(shouldPump ? "OPTIMAL_PUMP" : "OPTIMAL_BANK")
                    .caption("Maximize Expected Value: Pump (+40 pts) or Bank Safe?")
                    .stimulus(stim)
                    .options(List.of("Pump (+40)", "Bank Safe"))
                    .correct(correct)
                    .timeoutMs(10000)
                    .build());
        }
    }
}
