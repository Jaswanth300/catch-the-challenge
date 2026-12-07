package core;

import java.util.Random;
import java.util.random.RandomGenerator;

/**
 * Thread-safe mathematical equation generator for working memory distractor tasks.
 * Generates verified arithmetic equations across specified difficulty tiers.
 */
public class MathEquationFactory implements StimulusFactory<MathEquationFactory.Equation> {

    public record Equation(
            String text,
            boolean isValid,
            int trueResult,
            int displayedResult
    ) {}

    private final RandomGenerator rng;

    public MathEquationFactory() {
        this(new Random());
    }

    public MathEquationFactory(RandomGenerator rng) {
        this.rng = rng;
    }

    @Override
    public Equation create(int difficultyTier) {
        difficultyTier = Math.max(1, Math.min(3, difficultyTier));
        int op = rng.nextInt(difficultyTier > 1 ? 3 : 2); // 0 = add, 1 = sub, 2 = mult
        int a, b, trueResult;
        String opStr;

        switch (op) {
            case 2 -> { // Multiplication
                a = rng.nextInt(6) + 3; // 3..8
                b = rng.nextInt(6) + 2; // 2..7
                trueResult = a * b;
                opStr = "×";
            }
            case 1 -> { // Subtraction
                a = rng.nextInt(30) + 15; // 15..44
                b = rng.nextInt(15) + 3;  // 3..17
                trueResult = a - b;
                opStr = "−";
            }
            default -> { // Addition
                a = rng.nextInt(25) + 6;  // 6..30
                b = rng.nextInt(25) + 6;  // 6..30
                trueResult = a + b;
                opStr = "+";
            }
        }

        boolean isValid = rng.nextBoolean();
        int displayedResult = trueResult;
        if (!isValid) {
            int offset = (rng.nextBoolean() ? 1 : -1) * (rng.nextInt(3) + 1);
            if (offset == 0) offset = 2;
            displayedResult = trueResult + offset;
        }

        String text = String.format("%d %s %d = %d", a, opStr, b, displayedResult);
        return new Equation(text, isValid, trueResult, displayedResult);
    }
}
