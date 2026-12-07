package executivefunction;

import analytics.DescriptiveStats;
import analytics.Psychometrics;
import core.*;

import java.util.*;
import java.util.random.RandomGenerator;

/**
 * Module 2: Eriksen Flanker Task & Go/No-Go Motor Impulse Inhibition.
 * Measures response competition, selective attention, and motor restraint.
 * Decomposes flanker interference and computes Signal Detection Theory inhibition indices.
 *
 * Fully thread-safe.
 *
 * @author Naga Jaswanth B (Reg: 192424300)
 */
public class FlankerGoNoGoParadigm extends AbstractParadigm {

    private final FlankerStimulusFactory factory;
    private final int totalTrials;
    private int generatedCount = 0;

    // Signal Detection tallies for Motor Inhibition
    private int goHits = 0;
    private int goMisses = 0; // Omissions / Direction errors
    private int noGoFalseAlarms = 0; // Commission errors (failed to withhold)
    private int noGoCorrectRejections = 0; // Successful motor inhibitions

    public FlankerGoNoGoParadigm(double scale, RandomGenerator rng) {
        super(ParadigmId.FLANKER_GNG);
        this.factory = new FlankerStimulusFactory(rng);
        this.totalTrials = Math.max(15, (int) Math.round(25 * scale));
    }

    @Override
    public String instructions() {
        return """
            FLANKER & GO/NO-GO INHIBITION ASSESSMENT
            ----------------------------------------------------------
            1. Spatial Flanker Competition & Impulse Inhibition.
            2. Report the direction of the CENTER target arrow:
               - Left Arrow (or Key 1) for Left (<)
               - Right Arrow (or Key 2) for Right (>)
            3. RED SIGNAL WARNING: When arrows turn RED, DO NOT PRESS ANYTHING!
               Inhibit your motor response until the trial times out.
            """;
    }

    @Override
    protected void refill(int block) {
        if (generatedCount >= totalTrials) {
            return;
        }

        while (generatedCount < totalTrials) {
            generatedCount++;
            pendingTrials.addLast(factory.create(generatedCount));
        }
    }

    @Override
    protected void onOutcome(TrialRecord record) {
        boolean isNoGo = record.trial().redSignal();

        if (isNoGo) {
            if (record.correct()) {
                noGoCorrectRejections++;
            } else {
                noGoFalseAlarms++; // Commission error
            }
        } else {
            if (record.correct()) {
                goHits++;
            } else {
                goMisses++; // Omission or error
            }
        }
    }

    @Override
    protected double scoreOf() {
        List<Double> conRts = getRtsForCondition("Congruent_Go");
        List<Double> incRts = getRtsForCondition("Incongruent_Go");

        double meanCon = DescriptiveStats.mean(conRts);
        double meanInc = DescriptiveStats.mean(incRts);
        double flankerCost = (meanInc > 0 && meanCon > 0) ? (meanInc - meanCon) : 90.0;

        int totalNoGo = noGoFalseAlarms + noGoCorrectRejections;
        double inhibitionRate = totalNoGo > 0 ? (double) noGoCorrectRejections / totalNoGo : 1.0;
        int totalGo = goHits + goMisses;
        double goAcc = totalGo > 0 ? (double) goHits / totalGo : 1.0;

        double baseScore = (inhibitionRate * 45.0) + (goAcc * 45.0) + Math.max(0, 10.0 - (flankerCost / 15.0));
        return Math.max(10.0, Math.min(100.0, baseScore));
    }

    private List<Double> getRtsForCondition(String condition) {
        List<Double> list = new ArrayList<>();
        for (TrialRecord tr : trialLog) {
            if (condition.equalsIgnoreCase(tr.trial().condition()) && tr.correct() && !tr.response().timedOut()) {
                list.add(tr.rtMillis());
            }
        }
        return list;
    }

    @Override
    public ParadigmResult summarize() {
        List<Double> conRts = getRtsForCondition("Congruent_Go");
        List<Double> incRts = getRtsForCondition("Incongruent_Go");
        List<Double> neuRts = getRtsForCondition("Neutral_Go");

        double meanCon = DescriptiveStats.mean(conRts);
        double meanInc = DescriptiveStats.mean(incRts);
        double meanNeu = DescriptiveStats.mean(neuRts);
        double flankerCost = (meanInc > 0 && meanCon > 0) ? (meanInc - meanCon) : 0.0;

        int totalNoGo = noGoFalseAlarms + noGoCorrectRejections;
        double commissionRate = totalNoGo > 0 ? (double) noGoFalseAlarms / totalNoGo : 0.0;

        int totalGo = goHits + goMisses;
        double goAcc = totalGo > 0 ? (double) goHits / totalGo : 1.0;
        long omissions = trialLog.stream().filter(r -> !r.trial().redSignal() && r.response().timedOut()).count();
        double omissionRate = totalGo > 0 ? (double) omissions / totalGo : 0.0;

        Psychometrics.SdtResult sdt = Psychometrics.sdt(goHits, goMisses, noGoFalseAlarms, noGoCorrectRejections);

        LinkedHashMap<String, Object> metrics = new LinkedHashMap<>();
        metrics.put("Flanker Interference Cost", String.format(Locale.US, "%.1f ms", flankerCost));
        metrics.put("Congruent Mean RT", String.format(Locale.US, "%.1f ms", meanCon));
        metrics.put("Incongruent Mean RT", String.format(Locale.US, "%.1f ms", meanInc));
        metrics.put("Neutral Mean RT", String.format(Locale.US, "%.1f ms", meanNeu));
        metrics.put("No-Go Commission Error Rate", String.format(Locale.US, "%.1f%% (%d/%d)", commissionRate * 100.0, noGoFalseAlarms, totalNoGo));
        metrics.put("Go Omission Error Rate", String.format(Locale.US, "%.1f%% (%d/%d)", omissionRate * 100.0, omissions, totalGo));
        metrics.put("Go Choice Accuracy", String.format(Locale.US, "%.1f%%", goAcc * 100.0));
        metrics.put("Inhibition Sensitivity (d')", String.format(Locale.US, "%.2f", sdt.dPrime()));
        metrics.put("Inhibition Bias (c)", String.format(Locale.US, "%.2f", sdt.criterion()));

        Map<String, List<Long>> latencyGroups = groupLatenciesByCondition();

        return new ParadigmResult(id, scoreOf(), metrics, latencyGroups, records());
    }
}
