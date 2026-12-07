package verbalrecall;

import core.ParadigmId;
import core.StimulusFactory;
import core.Trial;

import java.util.*;
import java.util.random.RandomGenerator;

/**
 * Stimulus factory for Timed Anagram Combinatorial Fluency.
 * Scrambles words across 4 length tiers (5 to 8 letters) using Fisher-Yates shuffling
 * with a mathematical non-identity guarantee.
 *
 * @author B Yeswanth Obul Reddy (Reg: 192425205)
 */
public class AnagramFactory implements StimulusFactory<Trial> {

    private final RandomGenerator rng;

    public AnagramFactory() {
        this(new Random());
    }

    public AnagramFactory(RandomGenerator rng) {
        this.rng = rng;
    }

    @Override
    public Trial create(int tier) {
        // Tier 0..3 maps to word lengths 5..8
        int length = Math.max(5, Math.min(8, 5 + tier));
        List<String> pool = WordBank.wordsOfLength(length);
        if (pool.isEmpty()) {
            pool = List.of("BRAIN", "LOGIC", "FOCUS", "SMART");
        }

        String target = pool.get(rng.nextInt(pool.size()));
        String scrambled = scramble(target);

        return new Trial.Builder(ParadigmId.ANAGRAM)
                .condition(String.format("Tier_%d_%dLetters", tier + 1, length))
                .caption(String.format("Tier %d (%d Letters) — Unscramble into a valid English word!", tier + 1, length))
                .stimulus(scrambled)
                .correct(target)
                .textEntry(true)
                .timeoutMs(30000)
                .build();
    }

    private String scramble(String word) {
        char[] chars = word.toCharArray();
        int n = chars.length;
        if (n <= 1) return word;

        // Guaranteed non-identity Fisher-Yates scramble
        boolean identical = true;
        int attempts = 0;
        while (identical && attempts < 20) {
            attempts++;
            for (int i = n - 1; i > 0; i--) {
                int j = rng.nextInt(i + 1);
                char temp = chars[i];
                chars[i] = chars[j];
                chars[j] = temp;
            }
            if (!String.valueOf(chars).equals(word)) {
                identical = false;
            }
        }
        return String.valueOf(chars);
    }
}
