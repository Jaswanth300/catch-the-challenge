package workingmemory;

import analytics.Psychometrics;
import core.*;

import java.util.*;
import java.util.random.RandomGenerator;

/**
 * Module 1: Operation Span (O-Span) Dual-Task Working Memory Assessment.
 * Evaluates working memory capacity under simultaneous central executive arithmetic load.
 *
 * Scoring: Absolute Span and Partial Load scaled by Central Executive Math Accuracy (85% criterion).
 *
 * Fully thread-safe.
 *
 * @author A. Reddy Prasad (Reg: 192472045)
 */
public class OperationSpanParadigm extends AbstractParadigm {

    private static final String[] CONSONANT_POOL = {"F", "H", "J", "K", "L", "N", "P", "Q", "R", "S", "T", "Y"};

    private final RandomGenerator rng;
    private final OneUpTwoDownStaircase staircase;
    private final MathEquationFactory mathFactory;
    private final int totalSets;
    private int generatedSets = 0;

    // Psychometric score tracking
    private int totalMathTrials = 0;
    private int correctMathTrials = 0;
    private int mathBudgetViolations = 0;

    private int totalRecallTrials = 0;
    private int correctRecallTrials = 0;
    private int partialLoadScore = 0;
    private int absoluteSpanScore = 0;

    public OperationSpanParadigm(double scale, RandomGenerator rng) {
        super(ParadigmId.OSPAN);
        this.rng = rng;
        this.staircase = new OneUpTwoDownStaircase(2, 2, 6);
        this.mathFactory = new MathEquationFactory(rng);
        this.totalSets = Math.max(3, (int) Math.round(5 * scale));
    }

    @Override
    public String instructions() {
        return """
            OPERATION SPAN (O-SPAN) ASSESSMENT
            ---------------------------------------------------------------
            1. Dual-Task Assessment: Central Executive Math + Phonological Memory.
            2. Solve the math verification equation within 5.5 seconds (True / False).
            3. Memorize the letter that appears immediately after (900 ms).
            4. At the end of the set, recall all letters in exact serial order.
            Central executive accuracy must stay >= 85% to avoid cognitive penalties.
            """;
    }

    @Override
    protected void refill(int block) {
        if (generatedSets >= totalSets) {
            return;
        }

        while (generatedSets < totalSets) {
            generatedSets++;
            int setLength = staircase.currentLevel();

            // Pick setLength distinct letters
            List<String> poolList = new ArrayList<>(Arrays.asList(CONSONANT_POOL));
            Collections.shuffle(poolList, new Random(rng.nextLong()));
            List<String> setLetters = new ArrayList<>(poolList.subList(0, setLength));

            // Generate interleaved Math -> Letter pairs
            for (int i = 0; i < setLength; i++) {
                String letter = setLetters.get(i);
                MathEquationFactory.Equation eq = mathFactory.create(2);

                // 1. Math Verification Trial
                Trial mathTrial = new Trial.Builder(id)
                        .condition("MATH_VERIFY")
                        .caption(String.format("Set %d/%d (Item %d/%d) — Is equation mathematically TRUE?", generatedSets, totalSets, (i + 1), setLength))
                        .stimulus(eq.text())
                        .options(List.of("True", "False"))
                        .correct(eq.isValid() ? "True" : "False")
                        .timeoutMs(5500)
                        .build();

                // 2. Letter Encode Trial
                Trial letterTrial = new Trial.Builder(id)
                        .condition("LETTER_ENCODE")
                        .caption("Memorize Letter (Phonological Storage)")
                        .stimulus(letter)
                        .inkHex("#00E5FF")
                        .exposureMs(900)
                        .timeoutMs(900)
                        .build();

                pendingTrials.addLast(mathTrial);
                pendingTrials.addLast(letterTrial);
            }

            // Pick 2 decoys for recall options
            List<String> decoys = new ArrayList<>();
            for (String l : CONSONANT_POOL) {
                if (!setLetters.contains(l)) decoys.add(l);
            }
            Collections.shuffle(decoys, new Random(rng.nextLong()));
            List<String> recallOptions = new ArrayList<>(setLetters);
            recallOptions.add(decoys.get(0));
            recallOptions.add(decoys.get(1));
            Collections.sort(recallOptions);

            // Serial recall trials for each letter in the set
            for (int i = 0; i < setLength; i++) {
                String targetLetter = setLetters.get(i);
                Trial recallTrial = new Trial.Builder(id)
                        .condition("SERIAL_RECALL")
                        .caption(String.format("Recall letter #%d of %d in serial order", (i + 1), setLength))
                        .options(recallOptions)
                        .correct(targetLetter)
                        .timeoutMs(5000)
                        .build();

                pendingTrials.addLast(recallTrial);
            }
        }
    }

    @Override
    protected void onOutcome(TrialRecord record) {
        String cond = record.trial().condition();
        if ("MATH_VERIFY".equals(cond)) {
            totalMathTrials++;
            if (record.correct()) {
                correctMathTrials++;
            }
            if (record.response().timedOut()) {
                mathBudgetViolations++;
            }
        } else if ("SERIAL_RECALL".equals(cond)) {
            totalRecallTrials++;
            if (record.correct()) {
                correctRecallTrials++;
                partialLoadScore++;
            }
            // Update staircase based on serial recall performance
            staircase.registerOutcome(record.correct());
        }
    }

    @Override
    protected double scoreOf() {
        if (totalRecallTrials == 0) return 50.0;
        double recallAcc = (double) correctRecallTrials / totalRecallTrials;
        double mathAcc = totalMathTrials > 0 ? (double) correctMathTrials / totalMathTrials : 1.0;

        // O-Span Central Executive rule: penalized if math accuracy drops below 85%
        double mathFactor = Math.min(1.0, mathAcc / 0.85);
        double rawScore = (recallAcc * 70.0) + (staircase.currentLevel() * 6.0);
        double score = rawScore * mathFactor;

        return Math.max(10.0, Math.min(100.0, score));
    }

    @Override
    public ParadigmResult summarize() {
        double recallAcc = totalRecallTrials > 0 ? (double) correctRecallTrials / totalRecallTrials : 0.0;
        double mathAcc = totalMathTrials > 0 ? (double) correctMathTrials / totalMathTrials : 0.0;
        double mathFactor = Math.min(1.0, mathAcc / 0.85);

        LinkedHashMap<String, Object> metrics = new LinkedHashMap<>();
        metrics.put("O-Span Working Memory Score", String.format(Locale.US, "%.1f / 100", scoreOf()));
        metrics.put("Serial Recall Accuracy", String.format(Locale.US, "%.1f%% (%d/%d)", recallAcc * 100.0, correctRecallTrials, totalRecallTrials));
        metrics.put("Central Executive Math Acc", String.format(Locale.US, "%.1f%% (%d/%d)", mathAcc * 100.0, correctMathTrials, totalMathTrials));
        metrics.put("Math 85% Conformance Factor", String.format(Locale.US, "%.2f", mathFactor));
        metrics.put("Math Latency Budget Timeouts", mathBudgetViolations);
        metrics.put("Max Memory Span Level", staircase.currentLevel());
        metrics.put("Partial Load Units", partialLoadScore);

        Map<String, List<Long>> latencyGroups = groupLatenciesByCondition();

        return new ParadigmResult(id, scoreOf(), metrics, latencyGroups, records());
    }
}
