package core;

/**
 * Fixed non-adaptive difficulty strategy for standardized baseline blocks.
 */
public class FixedDifficulty implements DifficultyStrategy {

    private final int level;

    public FixedDifficulty(int level) {
        this.level = level;
    }

    @Override
    public int currentLevel() {
        return level;
    }

    @Override
    public void registerOutcome(boolean correct) {
        // No-op for fixed level
    }

    @Override
    public int reversals() {
        return 0;
    }
}
