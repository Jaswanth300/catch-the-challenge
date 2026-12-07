package mnc;

import core.*;
import java.util.*;
import java.util.random.RandomGenerator;

/**
 * MNC Interview Paradigm 6: Digit-Symbol Processing Speed Coding (Deloitte / Pymetrics / WAIS).
 * Measures rapid perceptual-motor encoding speed against a 4-symbol cipher key.
 */
public class SymbolCodingParadigm extends MncAptitudeParadigm {

    private static final String[] SYMBOLS = {"★", "◆", "▲", "●"};
    private final int totalTrials;
    private final RandomGenerator rng;

    public SymbolCodingParadigm(double scale, RandomGenerator rng) {
        super(ParadigmId.SYMBOL_CODING, "Coding Speed Index");
        this.totalTrials = Math.max(6, (int) Math.round(14 * scale));
        this.rng = rng;
    }

    @Override
    public String instructions() {
        return "Use the cipher key (★=1  ◆=2  ▲=3  ●=4) and tap the matching digit as fast as possible.";
    }

    @Override
    protected void refill(int block) {
        if (block > 1) return;
        for (int t = 0; t < totalTrials; t++) {
            int idx = rng.nextInt(SYMBOLS.length);
            String sym = SYMBOLS[idx];
            String digit = String.valueOf(idx + 1);
            pendingTrials.add(new Trial.Builder(id)
                    .condition("CIPHER_CODING")
                    .caption("Key:   ★ = 1     ◆ = 2     ▲ = 3     ● = 4")
                    .stimulus(sym)
                    .options(List.of("1", "2", "3", "4"))
                    .correct(digit)
                    .timeoutMs(5000)
                    .build());
        }
    }
}
