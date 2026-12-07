package workingmemory;

import analytics.DescriptiveStats;
import analytics.Psychometrics;
import core.*;

import java.util.*;
import java.util.random.RandomGenerator;

/**
 * Module 1: Spatial Memory Matrix with Distractor Noise Filtering.
 * Evaluates visual-spatial working memory capacity using Cowan's K formula:
 * K = S * (H - F) across an adaptive 1-Up/2-Down staircase.
 *
 * Fully thread-safe.
 *
 * @author A. Reddy Prasad (Reg: 192472045)
 */
public class SpatialMatrixParadigm extends AbstractParadigm {

    private final RandomGenerator rng;
    private final OneUpTwoDownStaircase staircase;
    private final int totalItems;
    private int generatedItems = 0;

    // Track targets vs foils for SDT and Cowan's K
    private final Map<Integer, List<Boolean>> outcomesBySetSize = new LinkedHashMap<>();
    private int hits = 0;
    private int misses = 0;
    private int falseAlarms = 0;
    private int correctRejections = 0;

    public SpatialMatrixParadigm(double scale, RandomGenerator rng) {
        super(ParadigmId.SPATIAL_MATRIX);
        this.rng = rng;
        this.staircase = new OneUpTwoDownStaircase(3, 2, 8);
        this.totalItems = Math.max(4, (int) Math.round(10 * scale));
    }

    @Override
    public String instructions() {
        return """
            SPATIAL MEMORY MATRIX ASSESSMENT
            -------------------------------------------------------------
            1. Memorize the illuminated target cells on the 5x5 matrix.
            2. Ignore sensory distractor noise cells and tones.
            3. On the PROBE trial, decide if the probed cell was in the original set.
            Press 1 or Left Arrow for 'Yes', 2 or Right Arrow for 'No'.
            Difficulty adapts automatically to your working memory capacity.
            """;
    }

    @Override
    protected void refill(int block) {
        if (generatedItems >= totalItems) {
            return; // Exhausted
        }

        while (generatedItems < totalItems) {
            generatedItems++;
            int setSize = staircase.currentLevel();

            // 1. Pick S distinct cells from 25
            List<Integer> allCells = new ArrayList<>(25);
            for (int i = 0; i < 25; i++) allCells.add(i);
            Collections.shuffle(allCells, new Random(rng.nextLong()));

            List<Integer> litCells = new ArrayList<>(allCells.subList(0, setSize));
            Set<Integer> litSet = new HashSet<>(litCells);

            // 2. Pick 6 noise cells
            List<Integer> noiseCells = new ArrayList<>();
            for (int i = 0; i < 25; i++) {
                if (rng.nextDouble() < 0.25) noiseCells.add(i);
            }

            // 3. Pick probe (50% target, 50% foil)
            boolean isTarget = rng.nextBoolean();
            int probeCell;
            if (isTarget) {
                probeCell = litCells.get(rng.nextInt(litCells.size()));
            } else {
                List<Integer> foils = new ArrayList<>();
                for (int i = 0; i < 25; i++) {
                    if (!litSet.contains(i)) foils.add(i);
                }
                probeCell = foils.get(rng.nextInt(foils.size()));
            }

            // ENCODE Trial
            long encodeMs = Math.max(800, setSize * 350L + 500L);
            Trial encodeTrial = new Trial.Builder(id)
                    .condition("ENCODE")
                    .caption(String.format("Item %d/%d — Memorize %d target positions", generatedItems, totalItems, setSize))
                    .gridSize(5)
                    .lit(litCells)
                    .exposureMs(encodeMs)
                    .timeoutMs(encodeMs)
                    .build();

            // DISTRACTOR Trial
            Trial distractorTrial = new Trial.Builder(id)
                    .condition("DISTRACTOR")
                    .caption("Sensory Distractor Noise — Inhibit Attention")
                    .gridSize(5)
                    .noise(noiseCells)
                    .toneHz(220)
                    .exposureMs(850)
                    .timeoutMs(850)
                    .build();

            // PROBE Trial
            Trial probeTrial = new Trial.Builder(id)
                    .condition(isTarget ? "Probe_Target" : "Probe_Foil")
                    .caption("Was the highlighted cell part of the original set?")
                    .gridSize(5)
                    .probe(probeCell)
                    .options(List.of("Yes", "No"))
                    .correct(isTarget ? "Yes" : "No")
                    .timeoutMs(4500)
                    .build();

            pendingTrials.addLast(encodeTrial);
            pendingTrials.addLast(distractorTrial);
            pendingTrials.addLast(probeTrial);
        }
    }

    @Override
    protected void onOutcome(TrialRecord record) {
        String cond = record.trial().condition();
        if ("Probe_Target".equals(cond) || "Probe_Foil".equals(cond)) {
            boolean isTarget = "Probe_Target".equals(cond);
            boolean answeredYes = "Yes".equalsIgnoreCase(record.response().answer());

            if (isTarget) {
                if (answeredYes) hits++;
                else misses++;
            } else {
                if (answeredYes) falseAlarms++;
                else correctRejections++;
            }

            int s = record.trial().lit().isEmpty() ? staircase.currentLevel() : record.trial().lit().size();
            outcomesBySetSize.computeIfAbsent(s, k -> new ArrayList<>()).add(record.correct());

            // Update 1-Up / 2-Down Staircase
            staircase.registerOutcome(record.correct());
        }
    }

    @Override
    protected double scoreOf() {
        int targetTrials = hits + misses;
        int foilTrials = falseAlarms + correctRejections;
        double hRate = targetTrials > 0 ? (double) hits / targetTrials : 0.5;
        double faRate = foilTrials > 0 ? (double) falseAlarms / foilTrials : 0.2;

        double meanS = staircase.currentLevel();
        double k = Psychometrics.cowanK((int) Math.round(meanS), hRate, faRate);

        // Cowan's K ranges from 0 to 5.0 in standard adult populations
        double score = (k / 4.8) * 100.0;
        return Math.max(10.0, Math.min(100.0, score));
    }

    @Override
    public ParadigmResult summarize() {
        int targetTrials = hits + misses;
        int foilTrials = falseAlarms + correctRejections;
        double hRate = targetTrials > 0 ? (double) hits / targetTrials : 0.5;
        double faRate = foilTrials > 0 ? (double) falseAlarms / foilTrials : 0.2;

        double meanS = staircase.currentLevel();
        double kMean = Psychometrics.cowanK((int) Math.round(meanS), hRate, faRate);

        // Calculate maximum K achieved across set sizes
        double maxK = kMean;
        for (Map.Entry<Integer, List<Boolean>> entry : outcomesBySetSize.entrySet()) {
            int s = entry.getKey();
            List<Boolean> list = entry.getValue();
            long correct = list.stream().filter(b -> b).count();
            double acc = (double) correct / list.size();
            double kEst = s * Math.max(0.0, (2.0 * acc - 1.0));
            maxK = Math.max(maxK, kEst);
        }

        Psychometrics.SdtResult sdt = Psychometrics.sdt(hits, misses, falseAlarms, correctRejections);

        List<Long> probeRts = correctTrialRtsNanos();
        List<Double> rtsSeconds = new ArrayList<>();
        for (Long n : probeRts) rtsSeconds.add(n / 1_000_000_000.0);

        double vrt = DescriptiveStats.variance(rtsSeconds);
        double mrt = DescriptiveStats.mean(rtsSeconds);
        Psychometrics.EzDiffusionResult ez = Psychometrics.ezDiffusion(accuracy(), vrt, mrt, 0.1);

        LinkedHashMap<String, Object> metrics = new LinkedHashMap<>();
        metrics.put("Cowan K Capacity", String.format(Locale.US, "%.2f items", kMean));
        metrics.put("Max Set Size (S)", staircase.currentLevel());
        metrics.put("Hit Rate (H)", String.format(Locale.US, "%.1f%%", hRate * 100.0));
        metrics.put("False Alarm Rate (F)", String.format(Locale.US, "%.1f%%", faRate * 100.0));
        metrics.put("Sensitivity (d')", String.format(Locale.US, "%.2f", sdt.dPrime()));
        metrics.put("Response Bias (c)", String.format(Locale.US, "%.2f", sdt.criterion()));
        metrics.put("Staircase Reversals", staircase.reversals());
        metrics.put("EZ Drift Rate (v)", String.format(Locale.US, "%.3f", ez.driftV()));
        metrics.put("Non-Decision Time (Ter)", String.format(Locale.US, "%.3f s", ez.nonDecisionTimeTer()));

        Map<String, List<Long>> latencyGroups = groupLatenciesByCondition();

        return new ParadigmResult(id, scoreOf(), metrics, latencyGroups, records());
    }
}
