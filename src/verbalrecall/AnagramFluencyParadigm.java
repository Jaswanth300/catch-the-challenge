package verbalrecall;

import core.*;

import java.util.*;
import java.util.random.RandomGenerator;

/**
 * Module 3: Timed Anagram Combinatorial Reasoning & Lexical Fluency.
 * Accepts any valid English dictionary word matching the scrambled pool multiset.
 * Features logarithmic latency point decay, progressive hint penalties, and a final
 * 45-second sub-word combinatorial fluency test.
 *
 * Fully thread-safe.
 *
 * @author B Yeswanth Obul Reddy (Reg: 192425205)
 */
public class AnagramFluencyParadigm extends AbstractParadigm {

    private final RandomGenerator rng;
    private final AnagramFactory factory;
    private final Trie trie;
    private final OneUpTwoDownStaircase staircase;
    private final int totalPuzzles;

    private int generatedCount = 0;
    private double accumulatedPoints = 0.0;
    private double maxPossiblePoints = 0.0;
    private int puzzlesSolved = 0;

    // Final Fluency round
    private String fluencyPool;
    private Set<String> validFluencySolutions = Collections.emptySet();
    private final Set<String> candidateFluencySubmissions = new HashSet<>();

    public AnagramFluencyParadigm(double scale, RandomGenerator rng) {
        super(ParadigmId.ANAGRAM);
        this.rng = rng;
        this.factory = new AnagramFactory(rng);
        this.trie = new Trie();
        WordBank.populateTrie(this.trie);
        this.staircase = new OneUpTwoDownStaircase(0, 0, 3); // Tiers 0..3 (lengths 5..8)
        this.totalPuzzles = Math.max(3, (int) Math.round(5 * scale));
    }

    @Override
    public String instructions() {
        return """
            ANAGRAM LEXICAL FLUENCY ASSESSMENT
            --------------------------------------------------------------
            1. Unscramble the letters to form ANY valid English dictionary word.
            2. High-speed retrieval is rewarded: points decay logarithmically.
            3. Hints reveal leading letters at a 25% score reduction.
            4. Concludes with a 45-second combinatorial fluency round:
               Enter as many sub-words (>= 3 letters) as you can!
            Words Per Minute (WPM) and combinatorial yield are evaluated.
            """;
    }

    @Override
    protected void refill(int block) {
        if (block > 2) {
            return;
        }

        if (block == 1) {
            // Puzzle Phase: totalPuzzles anagrams
            while (generatedCount < totalPuzzles) {
                generatedCount++;
                int tier = staircase.currentLevel();
                Trial puzzle = factory.create(tier);
                maxPossiblePoints += 10.0 * ((5 + tier) - 3);
                pendingTrials.addLast(puzzle);
            }
        } else if (block == 2) {
            // Fluency Phase: 1 45-second sub-anagram combinatorial sprint
            List<String> pool7 = WordBank.wordsOfLength(7);
            fluencyPool = pool7.get(rng.nextInt(pool7.size()));
            validFluencySolutions = trie.subAnagrams(fluencyPool, 3);

            Trial fluencyTrial = new Trial.Builder(id)
                    .condition("FLUENCY_SPRINT")
                    .caption(String.format("45s Combinatorial Sprint: Type words (>=3 letters) from [%s]", fluencyPool))
                    .stimulus(fluencyPool)
                    .textEntry(true)
                    .timeoutMs(45000)
                    .build();

            pendingTrials.addLast(fluencyTrial);
        }
    }

    @Override
    protected boolean isCorrect(Trial trial, Response response) {
        if (response == null || response.answer() == null || response.answer().trim().isEmpty()) {
            return false;
        }

        String userWord = response.answer().trim().toUpperCase();

        if ("FLUENCY_SPRINT".equalsIgnoreCase(trial.condition())) {
            // Check if submitted word is in precomputed valid sub-anagrams
            if (validFluencySolutions.contains(userWord) && !candidateFluencySubmissions.contains(userWord)) {
                candidateFluencySubmissions.add(userWord);
                return true;
            }
            return false;
        }

        // Standard anagram trial: correct if exact target OR valid dictionary word with identical multiset
        if (userWord.equalsIgnoreCase(trial.correct())) {
            return true;
        }

        return userWord.length() == trial.correct().length()
                && trie.contains(userWord)
                && isSameMultiset(userWord, trial.stimulus());
    }

    private boolean isSameMultiset(String a, String b) {
        char[] ca = a.toUpperCase().toCharArray();
        char[] cb = b.toUpperCase().toCharArray();
        Arrays.sort(ca);
        Arrays.sort(cb);
        return Arrays.equals(ca, cb);
    }

    @Override
    protected void onOutcome(TrialRecord record) {
        if ("FLUENCY_SPRINT".equalsIgnoreCase(record.trial().condition())) {
            return;
        }

        boolean correct = record.correct();
        staircase.registerOutcome(correct);

        if (correct) {
            puzzlesSolved++;
            int len = record.trial().correct().length();
            double base = 10.0 * (len - 3);

            // Logarithmic latency decay: max(0.15, 1 - ln(1+t)/ln(1+T))
            double t = record.rtMillis() / 1000.0;
            double bigT = record.trial().timeoutMs() / 1000.0;
            double decay = Math.max(0.15, 1.0 - (Math.log(1.0 + t) / Math.log(1.0 + bigT)));

            // Hint penalty: -25% per hint
            double hintFactor = Math.max(0.25, 1.0 - (0.25 * record.response().hints()));

            accumulatedPoints += base * decay * hintFactor;
        }
    }

    @Override
    public Optional<String> hint(Trial trial, int hintsSoFar) {
        if (hintsSoFar >= 3 || trial == null || trial.correct().isEmpty()) {
            return Optional.empty();
        }
        int numLetters = hintsSoFar + 1;
        String prefix = trial.correct().substring(0, Math.min(numLetters, trial.correct().length()));
        return Optional.of("Leading letters: " + prefix + "...");
    }

    @Override
    protected double scoreOf() {
        double puzzleRatio = maxPossiblePoints > 0 ? (accumulatedPoints / maxPossiblePoints) : 0.5;
        double fluencyYield = validFluencySolutions.isEmpty() ? 0.3 : (double) candidateFluencySubmissions.size() / Math.min(15, validFluencySolutions.size());

        double composite = (puzzleRatio * 65.0) + (fluencyYield * 35.0);
        return Math.max(10.0, Math.min(100.0, composite * 100.0 / 75.0));
    }

    @Override
    public ParadigmResult summarize() {
        double totalMinutes = (totalPuzzles * 30.0 + 45.0) / 60.0;
        int totalWordsFound = puzzlesSolved + candidateFluencySubmissions.size();
        double wpm = totalWordsFound / totalMinutes;

        LinkedHashMap<String, Object> metrics = new LinkedHashMap<>();
        metrics.put("Anagram Lexical Score", String.format(Locale.US, "%.1f / 100", scoreOf()));
        metrics.put("Retrieval Speed (WPM)", String.format(Locale.US, "%.1f WPM", wpm));
        metrics.put("Puzzles Solved", String.format("%d / %d", puzzlesSolved, totalPuzzles));
        metrics.put("Points Accrued", String.format(Locale.US, "%.1f / %.1f pts", accumulatedPoints, maxPossiblePoints));
        metrics.put("Sprint Words Yield", String.format("%d found (out of %d possible)", candidateFluencySubmissions.size(), validFluencySolutions.size()));
        metrics.put("Trie Vocabulary Indexed", trie.size());

        Map<String, List<Long>> latencyGroups = groupLatenciesByCondition();

        return new ParadigmResult(id, scoreOf(), metrics, latencyGroups, records());
    }
}
