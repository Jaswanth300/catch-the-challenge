package workingmemory;

import analytics.Psychometrics;
import core.*;

import java.util.*;
import java.util.random.RandomGenerator;

/**
 * Module 1: Dual N-Back Multi-Modal Working Memory Updating.
 * Concurrently presents visual-spatial 3x3 matrix locations and auditory phonological consonants.
 * Evaluates working memory updating across 2-Back and 3-Back blocks using Signal Detection Theory (d', c).
 *
 * Fully thread-safe.
 *
 * @author A. Reddy Prasad (Reg: 192472045)
 */
public class DualNBackParadigm extends AbstractParadigm {

    private static final String[] LETTERS = {"C", "H", "K", "L", "Q", "R", "S", "T"};
    private static final int[] TONES = {261, 293, 329, 349, 392, 440, 493, 523}; // C4 to C5 musical scale

    private final RandomGenerator rng;
    private final int trialsPerBlock;

    // Block 1 = 2-Back, Block 2 = 3-Back
    private int activeN = 2;

    // Modality tracking: Pos and Audio (Sound)
    private int posHits = 0, posMisses = 0, posFalseAlarms = 0, posCorrectRejections = 0;
    private int audHits = 0, audMisses = 0, audFalseAlarms = 0, audCorrectRejections = 0;

    private final List<Integer> posStream = new ArrayList<>();
    private final List<String> letterStream = new ArrayList<>();

    public DualNBackParadigm(double scale, RandomGenerator rng) {
        super(ParadigmId.DUAL_NBACK);
        this.rng = rng;
        this.trialsPerBlock = Math.max(8, (int) Math.round(14 * scale));
    }

    @Override
    public String instructions() {
        return """
            DUAL N-BACK UPDATING ASSESSMENT
            -----------------------------------------------------------
            1. Multi-modal Updating: Continuous visual position & phonetic audio stream.
            2. Block 1: 2-Back (compare with stimulus 2 steps ago).
            3. Block 2: 3-Back (compare with stimulus 3 steps ago).
            Options:
              - 'Position' (spatial match only)
              - 'Sound' (letter match only)
              - 'Both' (both position and letter match)
              - 'None' (neither matches)
            A timeout automatically records as 'None'.
            """;
    }

    @Override
    protected void refill(int block) {
        if (block > 2) {
            return; // 2 blocks total (2-back and 3-back)
        }

        activeN = (block == 1) ? 2 : 3;
        posStream.clear();
        letterStream.clear();

        // Introduce block with an informational card
        Trial infoTrial = Trial.passive(id,
                String.format("Block %d of 2 — Starting %d-Back Paradigm", block, activeN),
                String.format("Look & listen: Match stimuli occurring exactly %d steps prior. Click Continue to begin.", activeN));
        pendingTrials.addLast(infoTrial);

        for (int i = 0; i < trialsPerBlock; i++) {
            boolean posMatch = false;
            boolean audMatch = false;

            int pos;
            if (i >= activeN && rng.nextDouble() < 0.28) {
                pos = posStream.get(i - activeN);
                posMatch = true;
            } else {
                pos = rng.nextInt(9);
                if (i >= activeN && pos == posStream.get(i - activeN)) {
                    posMatch = true;
                }
            }

            int letIdx;
            String letter;
            if (i >= activeN && rng.nextDouble() < 0.28) {
                letter = letterStream.get(i - activeN);
                audMatch = true;
                letIdx = Arrays.asList(LETTERS).indexOf(letter);
            } else {
                letIdx = rng.nextInt(LETTERS.length);
                letter = LETTERS[letIdx];
                if (i >= activeN && letter.equals(letterStream.get(i - activeN))) {
                    audMatch = true;
                }
            }

            posStream.add(pos);
            letterStream.add(letter);

            String correct;
            if (i < activeN) {
                correct = "None"; // Warm-up baseline
            } else if (posMatch && audMatch) {
                correct = "Both";
            } else if (posMatch) {
                correct = "Position";
            } else if (audMatch) {
                correct = "Sound";
            } else {
                correct = "None";
            }

            Trial trial = new Trial.Builder(id)
                    .condition(String.format("%d-Back", activeN))
                    .caption(String.format("Trial %d/%d (%d-Back) — Evaluate matches with %d steps prior", (i + 1), trialsPerBlock, activeN, activeN))
                    .stimulus(letter)
                    .gridSize(3)
                    .lit(List.of(pos))
                    .toneHz(TONES[letIdx])
                    .options(List.of("Position", "Sound", "Both", "None"))
                    .correct(correct)
                    .timeoutMs(2800)
                    .build();

            pendingTrials.addLast(trial);
        }
    }

    @Override
    protected void onOutcome(TrialRecord record) {
        if ("INFO".equalsIgnoreCase(record.trial().condition())) return;

        String correct = record.trial().correct();
        String answer = record.response().timedOut() ? "None" : record.response().answer();

        boolean isPosTarget = "Position".equalsIgnoreCase(correct) || "Both".equalsIgnoreCase(correct);
        boolean isAudTarget = "Sound".equalsIgnoreCase(correct) || "Both".equalsIgnoreCase(correct);

        boolean userClaimedPos = "Position".equalsIgnoreCase(answer) || "Both".equalsIgnoreCase(answer);
        boolean userClaimedAud = "Sound".equalsIgnoreCase(answer) || "Both".equalsIgnoreCase(answer);

        if (isPosTarget) {
            if (userClaimedPos) posHits++;
            else posMisses++;
        } else {
            if (userClaimedPos) posFalseAlarms++;
            else posCorrectRejections++;
        }

        if (isAudTarget) {
            if (userClaimedAud) audHits++;
            else audMisses++;
        } else {
            if (userClaimedAud) audFalseAlarms++;
            else audCorrectRejections++;
        }
    }

    @Override
    protected double scoreOf() {
        Psychometrics.SdtResult sdtPos = Psychometrics.sdt(posHits, posMisses, posFalseAlarms, posCorrectRejections);
        Psychometrics.SdtResult sdtAud = Psychometrics.sdt(audHits, audMisses, audFalseAlarms, audCorrectRejections);

        double meanDPrime = (sdtPos.dPrime() + sdtAud.dPrime()) / 2.0;
        // In Dual N-Back, d' of 3.0 represents top-tier working memory updating
        double scaled = (meanDPrime / 3.0) * 100.0;
        return Math.max(10.0, Math.min(100.0, scaled));
    }

    @Override
    public ParadigmResult summarize() {
        Psychometrics.SdtResult sdtPos = Psychometrics.sdt(posHits, posMisses, posFalseAlarms, posCorrectRejections);
        Psychometrics.SdtResult sdtAud = Psychometrics.sdt(audHits, audMisses, audFalseAlarms, audCorrectRejections);
        double meanDPrime = (sdtPos.dPrime() + sdtAud.dPrime()) / 2.0;

        LinkedHashMap<String, Object> metrics = new LinkedHashMap<>();
        metrics.put("Dual N-Back Composite Score", String.format(Locale.US, "%.1f / 100", scoreOf()));
        metrics.put("Combined Sensitivity (d')", String.format(Locale.US, "%.2f", meanDPrime));
        metrics.put("Spatial Sensitivity (d'_pos)", String.format(Locale.US, "%.2f", sdtPos.dPrime()));
        metrics.put("Spatial Bias (c_pos)", String.format(Locale.US, "%.2f", sdtPos.criterion()));
        metrics.put("Auditory Sensitivity (d'_aud)", String.format(Locale.US, "%.2f", sdtAud.dPrime()));
        metrics.put("Auditory Bias (c_aud)", String.format(Locale.US, "%.2f", sdtAud.criterion()));
        metrics.put("Overall Accuracy", String.format(Locale.US, "%.1f%%", accuracy() * 100.0));

        Map<String, List<Long>> latencyGroups = groupLatenciesByCondition();

        return new ParadigmResult(id, scoreOf(), metrics, latencyGroups, records());
    }
}
