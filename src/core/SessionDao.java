package core;

import java.io.IOException;

/**
 * Data Access Object contract for persisting cognitive session results and trial logs.
 */
public interface SessionDao {

    /**
     * Persists the given session summary and all constituent paradigm trial records.
     *
     * @param session The immutable session summary.
     * @throws IOException If persistence fails.
     */
    void saveSession(SessionSummary session) throws IOException;
}
