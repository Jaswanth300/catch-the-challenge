package test;

import analytics.DescriptiveStats;
import analytics.Psychometrics;
import analytics.ScoreCard;
import core.*;
import ui.ParadigmRegistry;
import verbalrecall.Trie;

import java.io.BufferedReader;
import java.io.IOException;
import java.nio.file.*;
import java.util.*;

/**
 * Autonomous Headless Smoke & Regression Test Suite.
 * Validates psychometric algorithms, SDT, EZ-diffusion, Trie recursive backtracking,
 * adaptive staircases, trial generation and simulation across all 8 paradigms,
 * and RFC-4180 CSV persistence without requiring a graphical display.
 */
public class HeadlessSmokeTest {

    private static int testsRun = 0;
    private static int testsPassed = 0;

    public static void main(String[] args) {
        System.out.println("==========================================================================");
        System.out.println(" CATCH THE CHALLENGE: AUTONOMOUS HEADLESS PSYCHOMETRIC TEST SUITE");
        System.out.println("==========================================================================");

        try {
            testProbitAndNormalCdf();
            testPercentiles();
            testSignalDetectionTheory();
            testEzDiffusion();
            testOneUpTwoDownStaircase();
            testTrieSubAnagrams();
            testAllEightParadigmsHeadless();
            testCsvPersistenceAndHeaders();

            System.out.println("==========================================================================");
            System.out.printf(" ALL HEADLESS SMOKE TESTS PASSED! (%d/%d tests successful)\n", testsPassed, testsRun);
            System.out.println("==========================================================================");
        } catch (Throwable t) {
            System.err.println("\nTEST SUITE FAILED with exception:");
            t.printStackTrace();
            System.exit(1);
        }
    }

    private static void assertTrue(String message, boolean condition) {
        testsRun++;
        if (!condition) {
            throw new AssertionError("ASSERTION FAILED: " + message);
        }
        testsPassed++;
        System.out.println("  [PASS] " + message);
    }

    private static void testProbitAndNormalCdf() {
        System.out.println("\n--- Testing Mathematical & Psychometric Functions ---");

        double p = Psychometrics.probit(0.975);
        assertTrue(String.format(Locale.US, "probit(0.975) ≈ 1.95996 (Actual: %.5f)", p),
                Math.abs(p - 1.95996) < 1e-4);

        double cdf0 = Psychometrics.normalCdf(0.0);
        assertTrue(String.format(Locale.US, "normalCdf(0) == 0.5 (Actual: %.6f)", cdf0),
                Math.abs(cdf0 - 0.5) < 1e-9);

        double erf0 = Psychometrics.erf(0.0);
        assertTrue("erf(0) == 0.0", Math.abs(erf0) < 1e-9);
    }

    private static void testPercentiles() {
        System.out.println("\n--- Testing Norm-Referenced Percentile Scoring ---");

        int p70 = Psychometrics.normScore(70.0);
        assertTrue("percentile(70.0) == 50 (Population Mean)", p70 == 50);

        int p82 = Psychometrics.normScore(82.0);
        assertTrue(String.format("percentile(82.0) ≈ 84 (Mean + 1 SD) (Actual: %d)", p82),
                Math.abs(p82 - 84) <= 1);

        int pFloor = Psychometrics.normScore(10.0);
        assertTrue("percentile clamped to minimum 1", pFloor >= 1);

        int pCeil = Psychometrics.normScore(120.0);
        assertTrue("percentile clamped to maximum 99", pCeil <= 99);
    }

    private static void testSignalDetectionTheory() {
        System.out.println("\n--- Testing Signal Detection Theory (SDT) ---");

        // Hit rate (18/20 = 0.90) > False Alarm rate (3/20 = 0.15) -> d' > 0
        Psychometrics.SdtResult res = Psychometrics.sdt(18, 2, 3, 17);
        assertTrue(String.format(Locale.US, "SDT d' > 0 when H > FA (Actual d': %.3f)", res.dPrime()),
                res.dPrime() > 0);
        assertTrue("SDT beta is positive and finite",
                res.beta() > 0 && Double.isFinite(res.beta()));
    }

    private static void testEzDiffusion() {
        System.out.println("\n--- Testing Wagenmakers' EZ-Diffusion Model ---");

        // Typical cognitive data: accuracy=85%, variance=0.035 s^2, mean RT=0.62 s
        Psychometrics.EzDiffusionResult ez = Psychometrics.ezDiffusion(0.85, 0.035, 0.62, 0.1);
        assertTrue(String.format(Locale.US, "EZ-diffusion drift v > 0 (Actual: %.3f)", ez.driftV()),
                ez.driftV() > 0 && Double.isFinite(ez.driftV()));
        assertTrue(String.format(Locale.US, "EZ-diffusion boundary a > 0 (Actual: %.3f)", ez.boundaryA()),
                ez.boundaryA() > 0 && Double.isFinite(ez.boundaryA()));
        assertTrue(String.format(Locale.US, "EZ-diffusion Ter > 0 (Actual: %.3f s)", ez.nonDecisionTimeTer()),
                ez.nonDecisionTimeTer() > 0 && Double.isFinite(ez.nonDecisionTimeTer()));
    }

    private static void testOneUpTwoDownStaircase() {
        System.out.println("\n--- Testing 1-Up / 2-Down Adaptive Staircase ---");

        OneUpTwoDownStaircase sc = new OneUpTwoDownStaircase(3, 2, 8);
        assertTrue("Initial staircase level == 3", sc.currentLevel() == 3);

        // 1 correct -> no change yet
        sc.registerOutcome(true);
        assertTrue("Level remains 3 after 1 correct", sc.currentLevel() == 3);

        // 2nd consecutive correct -> rises to 4
        sc.registerOutcome(true);
        assertTrue("Level rises to 4 after 2 consecutive correct", sc.currentLevel() == 4);

        // 1 error -> falls to 3
        sc.registerOutcome(false);
        assertTrue("Level falls to 3 after 1 error", sc.currentLevel() == 3);
        assertTrue("Staircase counts reversals", sc.reversals() >= 1);
    }

    private static void testTrieSubAnagrams() {
        System.out.println("\n--- Testing 26-ary Trie Lexicon & Sub-Anagram Backtracking ---");

        Trie trie = new Trie();
        trie.insert("PLANET");
        trie.insert("PLANE");
        trie.insert("PLANT");
        trie.insert("LANE");
        trie.insert("LATE");
        trie.insert("NEAT");
        trie.insert("TEA");
        trie.insert("CAT");

        assertTrue("Trie contains inserted word 'PLANET'", trie.contains("PLANET"));
        assertTrue("Trie contains inserted word 'plane' (case-insensitive)", trie.contains("plane"));
        assertTrue("Trie does NOT contain uninserted word 'DOG'", !trie.contains("DOG"));
        assertTrue("Trie startsWith 'PLA'", trie.startsWith("PLA"));
        assertTrue("Trie startsWith 'CAT'", trie.startsWith("CAT"));
        assertTrue("Trie size == 8", trie.size() == 8);

        Set<String> subWords = trie.subAnagrams("planet", 3);
        assertTrue("subAnagrams('planet', 3) contains 'PLANE'", subWords.contains("PLANE"));
        assertTrue("subAnagrams('planet', 3) contains 'PLANT'", subWords.contains("PLANT"));
        assertTrue("subAnagrams('planet', 3) contains 'LANE'", subWords.contains("LANE"));
        assertTrue("subAnagrams('planet', 3) contains 'TEA'", subWords.contains("TEA"));
        assertTrue("subAnagrams('planet', 3) does NOT contain 'CAT'", !subWords.contains("CAT"));
    }

    private static void testAllEightParadigmsHeadless() {
        System.out.println("\n--- Testing All 8 Paradigms Headless Simulation ---");

        Random rng = new Random(42);
        Map<ParadigmId, ParadigmResult> resultsMap = new LinkedHashMap<>();

        for (ParadigmId id : ParadigmId.values()) {
            Paradigm p = ParadigmRegistry.create(id, 0.5, rng);
            Trial t;
            int trialCount = 0;

            while ((t = p.next()) != null) {
                trialCount++;
                if ("INFO".equalsIgnoreCase(t.condition())) {
                    p.submit(t, Response.answer("Continue", 100_000_000L));
                    continue;
                }

                // Simulate ~85% accuracy with 400-900ms RTs
                boolean makeCorrect = rng.nextDouble() < 0.85;
                long rtNanos = (400 + rng.nextInt(500)) * 1_000_000L;
                Response resp;

                if (AbstractParadigm.WITHHOLD_SENTINEL.equalsIgnoreCase(t.correct())) {
                    if (makeCorrect) {
                        resp = Response.timeout(1_200_000_000L); // successfully withheld
                    } else {
                        resp = Response.answer("Left", rtNanos); // commission error
                    }
                } else if (t.textEntry()) {
                    if (makeCorrect) {
                        resp = Response.answer(t.correct().isEmpty() ? "TARGET" : t.correct(), rtNanos);
                    } else {
                        resp = Response.answer("WRONG", rtNanos);
                    }
                } else {
                    if (makeCorrect) {
                        resp = Response.answer(t.correct(), rtNanos);
                    } else {
                        String wrong = "FOIL";
                        for (String opt : t.options()) {
                            if (!opt.equalsIgnoreCase(t.correct())) {
                                wrong = opt;
                                break;
                            }
                        }
                        resp = Response.answer(wrong, rtNanos);
                    }
                }

                p.submit(t, resp);
            }

            ParadigmResult result = p.summarize();
            resultsMap.put(id, result);

            double score = result.score0to100();
            assertTrue(String.format(Locale.US, "%s generated %d trials, Score=%.1f (valid [0, 100], non-NaN)",
                    id.name(), trialCount, score),
                    score >= 0.0 && score <= 100.0 && !Double.isNaN(score));
            assertTrue(id.name() + " metrics map is non-empty", !result.metrics().isEmpty());
        }

        // Test ScoreCard compilation
        ScoreCard sc = ScoreCard.fromResults("Dr. Jane Doe", "192472000", "Computer Science", resultsMap);
        assertTrue("ScoreCard composite CQ is valid [0, 100]",
                sc.compositeCq() >= 0.0 && sc.compositeCq() <= 100.0 && !Double.isNaN(sc.compositeCq()));
        assertTrue("ScoreCard percentile is within [1, 99]",
                sc.percentile() >= 1 && sc.percentile() <= 99);
        assertTrue("ScoreCard 5 radar axes all present and non-zero",
                sc.radarAxes().size() == 5 && sc.radarAxes().values().stream().allMatch(v -> v > 0.0));
        assertTrue("ScoreCard toText() clinical report generated",
                sc.toText().contains("COMPOSITE COGNITIVE QUOTIENT"));
    }

    private static void testCsvPersistenceAndHeaders() throws IOException {
        System.out.println("\n--- Testing RFC-4180 CSV Persistence & Structured Headers ---");

        Path tempDir = Files.createTempDirectory("catch_challenge_test_");
        try {
            CsvSessionDao csvDao = new CsvSessionDao(tempDir);
            Random rng = new Random(101);
            Map<ParadigmId, ParadigmResult> results = new LinkedHashMap<>();

            // Run a quick Stroop paradigm
            Paradigm stroop = ParadigmRegistry.create(ParadigmId.STROOP, 0.5, rng);
            Trial t;
            while ((t = stroop.next()) != null) {
                stroop.submit(t, Response.answer(t.correct(), 550_000_000L));
            }
            results.put(ParadigmId.STROOP, stroop.summarize());

            ScoreCard sc = ScoreCard.fromResults("Test Student", "192400000", "AI & DS", results);
            SessionSummary summary = sc.toSessionSummary(System.nanoTime() - 60_000_000_000L, System.nanoTime());

            csvDao.saveSession(summary);

            Path sessFile = csvDao.getSessionsFile();
            Path trialsFile = csvDao.getTrialsFile();

            assertTrue("sessions.csv file created on disk", Files.exists(sessFile));
            assertTrue("trials.csv file created on disk", Files.exists(trialsFile));

            try (BufferedReader br = Files.newBufferedReader(sessFile)) {
                String header = br.readLine();
                assertTrue("sessions.csv has correct structured header",
                        header != null && header.equals("SessionId,Timestamp,CandidateName,RegisterNo,Department,CompositeCQ,Percentile,AdministeredParadigms"));
            }

            try (BufferedReader br = Files.newBufferedReader(trialsFile)) {
                String header = br.readLine();
                assertTrue("trials.csv has correct structured header",
                        header != null && header.equals("SessionId,CandidateName,RegisterNo,Paradigm,Condition,Stimulus,Probe,Answer,CorrectTarget,IsCorrect,RtMillis,TimedOut,Hints,TimestampNanos"));
            }
        } finally {
            // Cleanup temp directory
            try (var stream = Files.walk(tempDir)) {
                stream.sorted(Comparator.reverseOrder()).forEach(p -> {
                    try { Files.deleteIfExists(p); } catch (Exception ignored) {}
                });
            }
        }
    }
}
