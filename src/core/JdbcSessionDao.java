package core;

import java.io.IOException;
import java.sql.*;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.UUID;

/**
 * Embedded Relational Database DAO (SQLite / H2).
 * Operates in a single ACID transaction with batched statement execution.
 * Completely optional: safely reports failure if JDBC driver is absent at runtime.
 */
public class JdbcSessionDao implements SessionDao {

    private static final DateTimeFormatter ISO_FORMATTER =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss").withZone(ZoneId.systemDefault());

    private final String jdbcUrl;

    public JdbcSessionDao(String jdbcUrl) {
        this.jdbcUrl = jdbcUrl;
        initSchema();
    }

    private void initSchema() {
        try (Connection conn = DriverManager.getConnection(jdbcUrl);
             Statement stmt = conn.createStatement()) {
            stmt.execute("""
                CREATE TABLE IF NOT EXISTS cognitive_sessions (
                    session_id VARCHAR(64) PRIMARY KEY,
                    timestamp VARCHAR(32),
                    candidate_name VARCHAR(128),
                    register_no VARCHAR(64),
                    department VARCHAR(64),
                    composite_cq DOUBLE,
                    percentile INT
                );
            """);
            stmt.execute("""
                CREATE TABLE IF NOT EXISTS trial_logs (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    session_id VARCHAR(64),
                    paradigm VARCHAR(32),
                    condition VARCHAR(32),
                    answer VARCHAR(128),
                    correct_target VARCHAR(128),
                    is_correct INT,
                    rt_millis DOUBLE,
                    timed_out INT
                );
            """);
        } catch (SQLException e) {
            System.err.println("Notice: Embedded JDBC database schema initialization skipped (" + e.getMessage() + ")");
        }
    }

    @Override
    public void saveSession(SessionSummary session) throws IOException {
        String sessionId = UUID.randomUUID().toString().substring(0, 8);
        String timestamp = ISO_FORMATTER.format(Instant.now());

        String insertSessionSql = """
            INSERT INTO cognitive_sessions (session_id, timestamp, candidate_name, register_no, department, composite_cq, percentile)
            VALUES (?, ?, ?, ?, ?, ?, ?);
        """;

        String insertTrialSql = """
            INSERT INTO trial_logs (session_id, paradigm, condition, answer, correct_target, is_correct, rt_millis, timed_out)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?);
        """;

        try (Connection conn = DriverManager.getConnection(jdbcUrl)) {
            conn.setAutoCommit(false);

            try (PreparedStatement psSession = conn.prepareStatement(insertSessionSql)) {
                psSession.setString(1, sessionId);
                psSession.setString(2, timestamp);
                psSession.setString(3, session.candidateName());
                psSession.setString(4, session.registerNo());
                psSession.setString(5, session.department());
                psSession.setDouble(6, session.compositeCq());
                psSession.setInt(7, session.percentile());
                psSession.executeUpdate();
            }

            try (PreparedStatement psTrial = conn.prepareStatement(insertTrialSql)) {
                for (ParadigmResult pr : session.results().values()) {
                    for (TrialRecord tr : pr.records()) {
                        if ("INFO".equalsIgnoreCase(tr.trial().condition())) continue;
                        psTrial.setString(1, sessionId);
                        psTrial.setString(2, tr.trial().paradigm().name());
                        psTrial.setString(3, tr.trial().condition());
                        psTrial.setString(4, tr.response().answer());
                        psTrial.setString(5, tr.trial().correct());
                        psTrial.setInt(6, tr.correct() ? 1 : 0);
                        psTrial.setDouble(7, tr.rtMillis());
                        psTrial.setInt(8, tr.response().timedOut() ? 1 : 0);
                        psTrial.addBatch();
                    }
                }
                psTrial.executeBatch();
            }

            conn.commit();
        } catch (SQLException e) {
            throw new IOException("Failed to persist session to JDBC database: " + e.getMessage(), e);
        }
    }
}
