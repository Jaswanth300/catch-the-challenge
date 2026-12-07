package core;

import java.util.Optional;

/**
 * Common contract for all cognitive test paradigms.
 * Manages trial generation, real-time response ingestion, and psychometric aggregation.
 */
public interface Paradigm {

    /**
     * @return Unique identifier of this cognitive paradigm.
     */
    ParadigmId id();

    /**
     * @return High-level introductory instructions displayed before testing begins.
     */
    String instructions();

    /**
     * Fetches the next trial in the paradigm queue.
     * @return Next Trial, or null if the paradigm is exhausted.
     */
    Trial next();

    /**
     * Ingests participant response for the given trial, evaluates correctness,
     * logs trial outcome, and triggers any adaptive staircase updates.
     *
     * @param trial The trial stimulus presented.
     * @param response Participant's response latency and choice.
     * @return Immutable record of the completed trial.
     */
    TrialRecord submit(Trial trial, Response response);

    /**
     * Compiles session records into full psychometric metrics and scoring.
     * @return ParadigmResult containing score, metrics, and latency groupings.
     */
    ParadigmResult summarize();

    /**
     * Generates a contextual hint for the current trial if supported.
     *
     * @param trial Active trial stimulus.
     * @param hintsSoFar Number of hints already consumed on this trial.
     * @return Optional hint string, or empty if unsupported or exhausted.
     */
    Optional<String> hint(Trial trial, int hintsSoFar);
}
