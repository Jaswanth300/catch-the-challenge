package core;

/**
 * Strategy interface for adaptive difficulty control across trials.
 */
public interface DifficultyStrategy {

    /**
     * @return Current difficulty level or set size.
     */
    int currentLevel();

    /**
     * Registers whether the participant solved the trial correctly.
     *
     * @param correct True if correct, false otherwise.
     */
    void registerOutcome(boolean correct);

    /**
     * @return Number of trajectory direction reversals recorded.
     */
    int reversals();
}
