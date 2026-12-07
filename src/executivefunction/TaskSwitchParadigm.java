package executivefunction;

import analytics.DescriptiveStats;
import core.*;

import java.util.*;
import java.util.random.RandomGenerator;

/**
 * Module 2: Alternating-Runs Task-Switching Paradigm (Rogers & Monsell, 1995).
 * Evaluates cognitive set-shifting, rule reconfiguration latency, and prefrontal flexibility.
 * Decomposes latencies into Cognitive Switch Cost and Mixing Cost.
 *
 * Fully thread-safe.
 *
 * @author Naga Jaswanth B (Reg: 192424300)
 */
public class TaskSwitchParadigm extends AbstractParadigm {

    private static final char[] VOWELS = {'A', 'E', 'I', 'U'};
    private static final char[] CONSONANTS = {'G', 'K', 'M', 'R'};
    private static final int[] EVENS = {2, 4, 6, 8};
    private static final int[] ODDS = {3, 5, 7, 9};

    private final RandomGenerator rng;
    private final int trialsPerBlock;

    public TaskSwitchParadigm(double scale, RandomGenerator rng) {
        super(ParadigmId.TASK_SWITCH);
        this.rng = rng;
        this.trialsPerBlock = Math.max(6, (int) Math.round(10 * scale));
    }

    @Override
    public String instructions() {
        return """
            TASK-SWITCHING SET-SHIFTING ASSESSMENT
            ------------------------------------------------------
            1. Cognitive Flexibility & Set-Shifting Assessment.
            2. Bivalent stimulus: Letter and Digit presented together (e.g. 'G 4').
            3. Header says LETTER TASK:
               - Is letter Vowel or Consonant?
            4. Header says NUMBER TASK:
               - Is number Even or Odd?
            Blocks: (1) Letter Only, (2) Number Only, (3) Alternating AABB Runs.
            Measures Cognitive Switch Cost (ms) and Mixing Cost (ms).
            """;
    }

    @Override
    protected void refill(int block) {
        if (block > 3) {
            return; // 3 blocks: Single-Letter, Single-Number, Mixed-AABB
        }

        switch (block) {
            case 1 -> {
                // Block 1: Single-task Letter
                pendingTrials.addLast(Trial.passive(id,
                        "Block 1 of 3: Single-Task (LETTER RULE)",
                        "Rule: Focus ONLY on whether the letter is a VOWEL or CONSONANT. Ignore the number."));

                for (int i = 0; i < trialsPerBlock; i++) {
                    pendingTrials.addLast(generateTrial(true, "SINGLE", i + 1, trialsPerBlock));
                }
            }
            case 2 -> {
                // Block 2: Single-task Number
                pendingTrials.addLast(Trial.passive(id,
                        "Block 2 of 3: Single-Task (NUMBER RULE)",
                        "Rule: Focus ONLY on whether the number is EVEN or ODD. Ignore the letter."));

                for (int i = 0; i < trialsPerBlock; i++) {
                    pendingTrials.addLast(generateTrial(false, "SINGLE", i + 1, trialsPerBlock));
                }
            }
            case 3 -> {
                // Block 3: Mixed AABB alternating runs (Letter, Letter, Number, Number...)
                pendingTrials.addLast(Trial.passive(id,
                        "Block 3 of 3: Alternating-Runs (MIXED RULES)",
                        "Rules alternate in AABB sequence: 2 Letter trials, then 2 Number trials. Adapt swiftly!"));

                int mixedCount = trialsPerBlock * 2;
                boolean lastWasLetter = true;

                for (int i = 0; i < mixedCount; i++) {
                    boolean isLetterTask = ((i / 2) % 2 == 0);
                    String condition;
                    if (i == 0) {
                        condition = "MIXED_FIRST";
                    } else if (isLetterTask == lastWasLetter) {
                        condition = "REPEAT";
                    } else {
                        condition = "SWITCH";
                    }
                    lastWasLetter = isLetterTask;

                    pendingTrials.addLast(generateTrial(isLetterTask, condition, i + 1, mixedCount));
                }
            }
        }
    }

    private Trial generateTrial(boolean isLetterTask, String condition, int trialIdx, int total) {
        boolean isVowel = rng.nextBoolean();
        char letter = isVowel ? VOWELS[rng.nextInt(VOWELS.length)] : CONSONANTS[rng.nextInt(CONSONANTS.length)];

        boolean isEven = rng.nextBoolean();
        int number = isEven ? EVENS[rng.nextInt(EVENS.length)] : ODDS[rng.nextInt(ODDS.length)];

        String stimulus = String.format("%c  %d", letter, number);
        String caption;
        String inkHex;
        List<String> options;
        String correct;

        if (isLetterTask) {
            caption = String.format("Trial %d/%d [LETTER TASK] — Vowel vs Consonant?", trialIdx, total);
            inkHex = "#00E5FF"; // Cyan
            options = List.of("Vowel", "Consonant");
            correct = isVowel ? "Vowel" : "Consonant";
        } else {
            caption = String.format("Trial %d/%d [NUMBER TASK] — Even vs Odd?", trialIdx, total);
            inkHex = "#FFC107"; // Amber
            options = List.of("Even", "Odd");
            correct = isEven ? "Even" : "Odd";
        }

        return new Trial.Builder(id)
                .condition(condition)
                .caption(caption)
                .stimulus(stimulus)
                .inkHex(inkHex)
                .options(options)
                .correct(correct)
                .timeoutMs(3000)
                .build();
    }

    @Override
    protected double scoreOf() {
        List<Double> singleRts = getRtsForCondition("SINGLE");
        List<Double> repeatRts = getRtsForCondition("REPEAT");
        List<Double> switchRts = getRtsForCondition("SWITCH");

        double meanSingle = DescriptiveStats.mean(singleRts);
        double meanRepeat = DescriptiveStats.mean(repeatRts);
        double meanSwitch = DescriptiveStats.mean(switchRts);

        double switchCost = (meanSwitch > 0 && meanRepeat > 0) ? (meanSwitch - meanRepeat) : 180.0;
        double mixingCost = (meanRepeat > 0 && meanSingle > 0) ? (meanRepeat - meanSingle) : 120.0;

        double acc = accuracy();
        double baseScore = 100.0 - (switchCost / 7.0) - (mixingCost / 12.0) - ((1.0 - acc) * 100.0);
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
        List<Double> singleRts = getRtsForCondition("SINGLE");
        List<Double> repeatRts = getRtsForCondition("REPEAT");
        List<Double> switchRts = getRtsForCondition("SWITCH");

        double meanSingle = DescriptiveStats.mean(singleRts);
        double meanRepeat = DescriptiveStats.mean(repeatRts);
        double meanSwitch = DescriptiveStats.mean(switchRts);

        double switchCost = (meanSwitch > 0 && meanRepeat > 0) ? (meanSwitch - meanRepeat) : 0.0;
        double mixingCost = (meanRepeat > 0 && meanSingle > 0) ? (meanRepeat - meanSingle) : 0.0;

        // Error cost = repeat accuracy - switch accuracy
        long repeatTotal = trialLog.stream().filter(r -> "REPEAT".equalsIgnoreCase(r.trial().condition())).count();
        long repeatCorrect = trialLog.stream().filter(r -> "REPEAT".equalsIgnoreCase(r.trial().condition()) && r.correct()).count();
        double repeatAcc = repeatTotal > 0 ? (double) repeatCorrect / repeatTotal : 1.0;

        long switchTotal = trialLog.stream().filter(r -> "SWITCH".equalsIgnoreCase(r.trial().condition())).count();
        long switchCorrect = trialLog.stream().filter(r -> "SWITCH".equalsIgnoreCase(r.trial().condition()) && r.correct()).count();
        double switchAcc = switchTotal > 0 ? (double) switchCorrect / switchTotal : 1.0;

        double errorCostPct = (repeatAcc - switchAcc) * 100.0;

        LinkedHashMap<String, Object> metrics = new LinkedHashMap<>();
        metrics.put("Cognitive Switch Cost", String.format(Locale.US, "%.1f ms", switchCost));
        metrics.put("Mixing Cost", String.format(Locale.US, "%.1f ms", mixingCost));
        metrics.put("Switch Error Cost", String.format(Locale.US, "%.1f percentage points", errorCostPct));
        metrics.put("Switch Trial Accuracy", String.format(Locale.US, "%.1f%% (%d/%d)", switchAcc * 100.0, switchCorrect, switchTotal));
        metrics.put("Repeat Trial Accuracy", String.format(Locale.US, "%.1f%% (%d/%d)", repeatAcc * 100.0, repeatCorrect, repeatTotal));
        metrics.put("Single-Task Baseline RT", String.format(Locale.US, "%.1f ms", meanSingle));
        metrics.put("Repeat Trials Mean RT", String.format(Locale.US, "%.1f ms", meanRepeat));
        metrics.put("Switch Trials Mean RT", String.format(Locale.US, "%.1f ms", meanSwitch));

        Map<String, List<Long>> latencyGroups = groupLatenciesByCondition();

        return new ParadigmResult(id, scoreOf(), metrics, latencyGroups, records());
    }
}
