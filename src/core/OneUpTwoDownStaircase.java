package core;

import java.util.concurrent.atomic.AtomicReference;

/**
 * Lock-free 1-Up / 2-Down Adaptive Psychometric Staircase.
 * Decreases difficulty after 1 error (1-Up in error count -> easier),
 * increases difficulty after 2 consecutive correct answers (2-Down in correct count -> harder).
 * Converges to the 70.7% psychometric threshold (Levitt, 1971).
 * Completely thread-safe using AtomicReference CAS operations.
 */
public class OneUpTwoDownStaircase implements DifficultyStrategy {

    public record State(int level, int consecutiveCorrect, int lastDirection, int reversals) {}

    private final int minLevel;
    private final int maxLevel;
    private final int step;
    private final AtomicReference<State> stateRef;

    public OneUpTwoDownStaircase(int initialLevel, int minLevel, int maxLevel) {
        this(initialLevel, minLevel, maxLevel, 1);
    }

    public OneUpTwoDownStaircase(int initialLevel, int minLevel, int maxLevel, int step) {
        this.minLevel = minLevel;
        this.maxLevel = maxLevel;
        this.step = step;
        int clamped = Math.max(minLevel, Math.min(maxLevel, initialLevel));
        this.stateRef = new AtomicReference<>(new State(clamped, 0, 0, 0));
    }

    @Override
    public int currentLevel() {
        return stateRef.get().level();
    }

    @Override
    public int reversals() {
        return stateRef.get().reversals();
    }

    @Override
    public void registerOutcome(boolean correct) {
        stateRef.updateAndGet(cur -> {
            int lvl = cur.level();
            int streak = cur.consecutiveCorrect();
            int dir = cur.lastDirection();
            int rev = cur.reversals();

            if (correct) {
                streak++;
                if (streak >= 2) {
                    streak = 0;
                    int nextLvl = Math.min(maxLevel, lvl + step);
                    if (nextLvl > lvl) {
                        int newDir = 1; // went up in difficulty
                        if (dir != 0 && newDir != dir) rev++;
                        return new State(nextLvl, streak, newDir, rev);
                    }
                }
                return new State(lvl, streak, dir, rev);
            } else {
                streak = 0;
                int nextLvl = Math.max(minLevel, lvl - step);
                if (nextLvl < lvl) {
                    int newDir = -1; // went down in difficulty
                    if (dir != 0 && newDir != dir) rev++;
                    return new State(nextLvl, streak, newDir, rev);
                }
                return new State(lvl, streak, dir, rev);
            }
        });
    }
}
