package core;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Factory and composite dispatcher for session persistence.
 * Guarantees standard CSV persistence, augmented with embedded SQL when JDBC drivers are available.
 */
public final class DaoFactory {

    private DaoFactory() {}

    public static SessionDao createCompositeDao(Path dataDir) {
        List<SessionDao> daos = new ArrayList<>();
        // 1. CSV is always registered
        daos.add(new CsvSessionDao(dataDir));

        // 2. Dynamically detect SQLite or H2 drivers
        boolean hasSqlite = isClassPresent("org.sqlite.JDBC");
        boolean hasH2 = isClassPresent("org.h2.Driver");

        if (hasSqlite) {
            String dbFile = dataDir.resolve("cognitive_sessions.db").toAbsolutePath().toString();
            daos.add(new JdbcSessionDao("jdbc:sqlite:" + dbFile));
        } else if (hasH2) {
            String dbFile = dataDir.resolve("cognitive_sessions").toAbsolutePath().toString();
            daos.add(new JdbcSessionDao("jdbc:h2:" + dbFile));
        }

        return session -> {
            for (SessionDao dao : daos) {
                try {
                    dao.saveSession(session);
                } catch (IOException e) {
                    System.err.println("Persistence warning in " + dao.getClass().getSimpleName() + ": " + e.getMessage());
                }
            }
        };
    }

    private static boolean isClassPresent(String className) {
        try {
            Class.forName(className);
            return true;
        } catch (ClassNotFoundException e) {
            return false;
        }
    }
}
