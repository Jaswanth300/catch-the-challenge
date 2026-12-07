package executivefunction;

import analytics.DescriptiveStats;
import analytics.Psychometrics;
import core.*;

import java.util.*;
import java.util.random.RandomGenerator;

/**
 * Module 2: Stroop Color-Word Interference Paradigm.
 * Evaluates cognitive selective attention, prefrontal inhibition, and interference latency (Delta RT).
 *
 * Fully thread-safe.
 *
 * @author Naga Jaswanth B (Reg: 192424300)
 */
public class StroopParadigm extends AbstractParadigm {

    private final StroopStimulusFactory factory;
    private final int totalTrials;
    private int generatedCount = 0;

    public StroopParadigm(double scale, RandomGenerator rng) {
        super(ParadigmId.STROOP);
        this.factory = new StroopStimulusFactory(rng);
        this.totalTrials = Math.max(12, (int) Math.round(20 * scale));
    }

    @Override
    public String instructions() {
        return """
            STROOP COLOR-WORD INTERFERENCE ASSESSMENT
            -----------------------------------------------------------
            1. Selective Attention & Cognitive Inhibition Assessment.
            2. Name the INK COLOR of the word as quickly and accurately as possible.
            3. Ignore what the word says!
            Options: [1] Red | [2] Green | [3] Blue | [4] Yellow.
            Sub-millisecond reaction time measures prefrontal interference resolution.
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
    protected double scoreOf() {
        List<Double> conRts = getRtsForCondition("Congruent");
        List<Double> incRts = getRtsForCondition("Incongruent");

        double meanCon = DescriptiveStats.mean(conRts);
        double meanInc = DescriptiveStats.mean(incRts);
        double deltaRt = (meanInc > 0 && meanCon > 0) ? (meanInc - meanCon) : 150.0;

        double acc = accuracy();
        // Lower delta RT indicates superior cognitive inhibition
        double baseScore = 100.0 - (deltaRt / 8.0) - ((1.0 - acc) * 120.0);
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
        List<Double> conRts = getRtsForCondition("Congruent");
        List<Double> incRts = getRtsForCondition("Incongruent");

        double meanCon = DescriptiveStats.mean(conRts);
        double meanInc = DescriptiveStats.mean(incRts);
        double deltaRt = (meanInc > 0 && meanCon > 0) ? (meanInc - meanCon) : 0.0;

        // Compute accuracies
        long conCount = trialLog.stream().filter(r -> "Congruent".equalsIgnoreCase(r.trial().condition())).count();
        long conCorrect = trialLog.stream().filter(r -> "Congruent".equalsIgnoreCase(r.trial().condition()) && r.correct()).count();
        double conAcc = conCount > 0 ? (double) conCorrect / conCount : 1.0;

        long incCount = trialLog.stream().filter(r -> "Incongruent".equalsIgnoreCase(r.trial().condition())).count();
        long incCorrect = trialLog.stream().filter(r -> "Incongruent".equalsIgnoreCase(r.trial().condition()) && r.correct()).count();
        double incAcc = incCount > 0 ? (double) incCorrect / incCount : 1.0;

        // EZ-diffusion metrics per condition
        List<Double> conSec = conRts.stream().map(ms -> ms / 1000.0).toList();
        List<Double> incSec = incRts.stream().map(ms -> ms / 1000.0).toList();

        Psychometrics.EzDiffusionResult ezCon = Psychometrics.ezDiffusion(conAcc, DescriptiveStats.variance(conSec), DescriptiveStats.mean(conSec), 0.1);
        Psychometrics.EzDiffusionResult ezInc = Psychometrics.ezDiffusion(incAcc, DescriptiveStats.variance(incSec), DescriptiveStats.mean(incSec), 0.1);

        LinkedHashMap<String, Object> metrics = new LinkedHashMap<>();
        metrics.put("Stroop Interference (ΔRT)", String.format(Locale.US, "%.1f ms", deltaRt));
        metrics.put("Congruent Mean RT", String.format(Locale.US, "%.1f ms", meanCon));
        metrics.put("Incongruent Mean RT", String.format(Locale.US, "%.1f ms", meanInc));
        metrics.put("Congruent Accuracy", String.format(Locale.US, "%.1f%% (%d/%d)", conAcc * 100.0, conCorrect, conCount));
        metrics.put("Incongruent Accuracy", String.format(Locale.US, "%.1f%% (%d/%d)", incAcc * 100.0, incCorrect, incCount));
        metrics.put("Congruent EZ Drift (v)", String.format(Locale.US, "%.3f", ezCon.driftV()));
        metrics.put("Incongruent EZ Drift (v)", String.format(Locale.US, "%.3f", ezInc.driftV()));
        metrics.put("Congruent Non-Decision (Ter)", String.format(Locale.US, "%.3f s", ezCon.nonDecisionTimeTer()));
        metrics.put("Incongruent Non-Decision (Ter)", String.format(Locale.US, "%.3f s", ezInc.nonDecisionTimeTer()));

        Map<String, List<Long>> latencyGroups = groupLatenciesByCondition();

        return new ParadigmResult(id, scoreOf(), metrics, latencyGroups, records());
    }
}
