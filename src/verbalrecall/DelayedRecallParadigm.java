package verbalrecall;

import core.*;

import java.util.*;
import java.util.random.RandomGenerator;

/**
 * Module 3: Delayed Cued Verbal Recall with Arithmetic Distractor (RAVLT Protocol).
 * Assesses long-term episodic verbal storage, retroactive interference resistance,
 * and semantic lure intrusion susceptibility.
 *
 * Fully thread-safe.
 *
 * @author B Yeswanth Obul Reddy (Reg: 192425205)
 */
public class DelayedRecallParadigm extends AbstractParadigm {

    private final RandomGenerator rng;
    private final MathEquationFactory mathFactory;

    // Study list configuration: 4 categories x 3 words = 12 targets
    private final List<String> studiedCategories = new ArrayList<>();
    private final Set<String> targetWords = new LinkedHashSet<>();
    private final Set<String> semanticLures = new HashSet<>();

    // Candidate recall tracking
    private final Set<String> freeRecalledTargets = new HashSet<>();
    private final Set<String> cuedRecalledTargets = new HashSet<>();
    private final Set<String> semanticIntrusions = new HashSet<>();
    private final Set<String> extraneousIntrusions = new HashSet<>();

    private int mathTrialsCount = 0;
    private int mathCorrectCount = 0;

    public DelayedRecallParadigm(double scale, RandomGenerator rng) {
        super(ParadigmId.DELAYED_RECALL);
        this.rng = rng;
        this.mathFactory = new MathEquationFactory(rng);
        initWordLists();
    }

    private void initWordLists() {
        List<String> allCats = new ArrayList<>(WordBank.categories());
        Collections.shuffle(allCats, new Random(rng.nextLong()));
        studiedCategories.addAll(allCats.subList(0, 4)); // 4 categories

        for (String cat : studiedCategories) {
            List<String> words = new ArrayList<>(WordBank.categoryWords(cat));
            Collections.shuffle(words, new Random(rng.nextLong()));

            // Take first 3 as targets
            for (int i = 0; i < 3 && i < words.size(); i++) {
                targetWords.add(words.get(i));
            }
            // Remaining are semantic distractor lures
            for (int i = 3; i < words.size(); i++) {
                semanticLures.add(words.get(i));
            }
        }
    }

    @Override
    public String instructions() {
        return """
            DELAYED CUED RECALL ASSESSMENT
            -----------------------------------------------------------------
            1. Encoding Phase (15s): Memorize the 12 categorized target words.
            2. Interference Phase (15s): Fast mental math purges working memory rehearsal.
            3. Free Recall Phase (60s): Type all remembered words (separated by spaces).
            4. Cued Recall Phase: Category cues are provided to test retrieval indexing.
            Automated psychometrics evaluate semantic lure intrusion susceptibility.
            """;
    }

    @Override
    protected void refill(int block) {
        if (block > 4) {
            return;
        }

        switch (block) {
            case 1 -> {
                // Phase 1: Encoding Phase (15 seconds display of 12 words)
                StringBuilder sb = new StringBuilder();
                int idx = 0;
                for (String w : targetWords) {
                    if (idx > 0 && idx % 4 == 0) sb.append("\n");
                    else if (idx > 0) sb.append("    ");
                    sb.append(w);
                    idx++;
                }

                Trial encodeTrial = new Trial.Builder(id)
                        .condition("ENCODING")
                        .caption("PHASE 1: MEMORIZE 12 TARGET WORDS (15 Seconds)")
                        .stimulus(sb.toString())
                        .exposureMs(15000)
                        .timeoutMs(15000)
                        .build();

                pendingTrials.addLast(encodeTrial);
            }
            case 2 -> {
                // Phase 2: Rapid mental arithmetic distractor (15 seconds of equations)
                for (int i = 0; i < 4; i++) {
                    MathEquationFactory.Equation eq = mathFactory.create(2);
                    Trial mathTrial = new Trial.Builder(id)
                            .condition("INTERFERENCE_MATH")
                            .caption(String.format("PHASE 2: INTERFERENCE (%d/4) — Solve rapidly!", (i + 1)))
                            .stimulus(eq.text())
                            .options(List.of("True", "False"))
                            .correct(eq.isValid() ? "True" : "False")
                            .timeoutMs(4000)
                            .build();

                    pendingTrials.addLast(mathTrial);
                }
            }
            case 3 -> {
                // Phase 3: Free Recall (type all words remembered)
                Trial freeTrial = new Trial.Builder(id)
                        .condition("FREE_RECALL")
                        .caption("PHASE 3: FREE RECALL — Type all remembered words (space-separated)")
                        .stimulus("Recall target words from Phase 1")
                        .textEntry(true)
                        .timeoutMs(60000)
                        .build();

                pendingTrials.addLast(freeTrial);
            }
            case 4 -> {
                // Phase 4: Cued Recall (one trial per studied category)
                for (String cat : studiedCategories) {
                    Trial cuedTrial = new Trial.Builder(id)
                            .condition("CUED_RECALL")
                            .caption(String.format("PHASE 4: CUED RECALL — Category: [%s]", cat))
                            .stimulus("Target Category: " + cat)
                            .textEntry(true)
                            .timeoutMs(20000)
                            .build();

                    pendingTrials.addLast(cuedTrial);
                }
            }
        }
    }

    @Override
    protected void onOutcome(TrialRecord record) {
        String cond = record.trial().condition();

        if ("INTERFERENCE_MATH".equals(cond)) {
            mathTrialsCount++;
            if (record.correct()) mathCorrectCount++;
        } else if ("FREE_RECALL".equals(cond)) {
            processRecalledText(record.response().answer(), true, null);
        } else if ("CUED_RECALL".equals(cond)) {
            String cue = record.trial().stimulus().replace("Target Category: ", "").trim();
            processRecalledText(record.response().answer(), false, cue);
        }
    }

    private void processRecalledText(String text, boolean isFree, String cueCategory) {
        if (text == null || text.trim().isEmpty()) return;

        // Split on spaces, commas, semicolons
        String[] tokens = text.toUpperCase().split("[,;\\s]+");
        for (String raw : tokens) {
            String word = raw.trim();
            if (word.isEmpty()) continue;

            if (targetWords.contains(word)) {
                if (isFree) {
                    freeRecalledTargets.add(word);
                } else {
                    cuedRecalledTargets.add(word);
                }
            } else if (semanticLures.contains(word)) {
                semanticIntrusions.add(word);
            } else {
                extraneousIntrusions.add(word);
            }
        }
    }

    @Override
    protected double scoreOf() {
        Set<String> totalUnion = new HashSet<>(freeRecalledTargets);
        totalUnion.addAll(cuedRecalledTargets);

        int unionCount = totalUnion.size();
        int semCount = semanticIntrusions.size();
        int extCount = extraneousIntrusions.size();

        // Formula: 100 * clamp(union/12 - 0.06*semantic - 0.03*extraneous)
        double raw = ((double) unionCount / 12.0) - (0.06 * semCount) - (0.03 * extCount);
        double score = raw * 100.0;
        return Math.max(10.0, Math.min(100.0, score));
    }

    @Override
    public ParadigmResult summarize() {
        Set<String> totalUnion = new HashSet<>(freeRecalledTargets);
        totalUnion.addAll(cuedRecalledTargets);

        int freeCount = freeRecalledTargets.size();
        int cuedCount = cuedRecalledTargets.size();
        int cuedGain = totalUnion.size() - freeCount;
        int unionCount = totalUnion.size();

        double retentionRate = (unionCount / 12.0) * 100.0;
        double mathAcc = mathTrialsCount > 0 ? (double) mathCorrectCount / mathTrialsCount : 1.0;

        LinkedHashMap<String, Object> metrics = new LinkedHashMap<>();
        metrics.put("Delayed Recall Score", String.format(Locale.US, "%.1f / 100", scoreOf()));
        metrics.put("Net Retention Rate", String.format(Locale.US, "%.1f%% (%d/12 targets)", retentionRate, unionCount));
        metrics.put("Free Recall Targets", freeCount);
        metrics.put("Cued Recall Targets", cuedCount);
        metrics.put("Cued Retrieval Gain", String.format("+%d targets", cuedGain));
        metrics.put("Semantic Lure Intrusions", semanticIntrusions.size());
        metrics.put("Extraneous False Intrusions", extraneousIntrusions.size());
        metrics.put("Interference Math Accuracy", String.format(Locale.US, "%.1f%% (%d/%d)", mathAcc * 100.0, mathCorrectCount, mathTrialsCount));

        Map<String, List<Long>> latencyGroups = groupLatenciesByCondition();

        return new ParadigmResult(id, scoreOf(), metrics, latencyGroups, records());
    }
}
