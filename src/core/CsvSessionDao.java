package core;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.UUID;
import java.util.concurrent.locks.ReentrantLock;

/**
 * Thread-safe CSV persistence engine.
 * Records session summaries to sessions.csv and granular trial-by-trial latencies to trials.csv.
 * Features rigorous RFC-4180 CSV escaping and ReentrantLock write synchronization.
 */
public class CsvSessionDao implements SessionDao {

    private static final DateTimeFormatter ISO_FORMATTER =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss").withZone(ZoneId.systemDefault());

    private final Path dataDirectory;
    private final Path sessionsFile;
    private final Path trialsFile;
    private final ReentrantLock lock = new ReentrantLock();

    public CsvSessionDao(Path dataDirectory) {
        this.dataDirectory = dataDirectory;
        this.sessionsFile = dataDirectory.resolve("sessions.csv");
        this.trialsFile = dataDirectory.resolve("trials.csv");
    }

    @Override
    public void saveSession(SessionSummary session) throws IOException {
        lock.lock();
        try {
            Files.createDirectories(dataDirectory);
            String sessionId = UUID.randomUUID().toString().substring(0, 8);
            String timestamp = ISO_FORMATTER.format(Instant.now());

            writeSessionSummary(sessionId, timestamp, session);
            writeTrialRecords(sessionId, session);
        } finally {
            lock.unlock();
        }
    }

    private void writeSessionSummary(String sessionId, String timestamp, SessionSummary session) throws IOException {
        boolean isNew = !Files.exists(sessionsFile) || Files.size(sessionsFile) == 0;
        try (BufferedWriter bw = Files.newBufferedWriter(sessionsFile, StandardCharsets.UTF_8,
                StandardOpenOption.CREATE, StandardOpenOption.APPEND)) {
            if (isNew) {
                bw.write("SessionId,Timestamp,CandidateName,RegisterNo,Department,CompositeCQ,Percentile,AdministeredParadigms\n");
            }

            StringBuilder paradigms = new StringBuilder();
            for (ParadigmId p : session.results().keySet()) {
                if (paradigms.length() > 0) paradigms.append(";");
                paradigms.append(p.name());
            }

            bw.write(String.format(Locale.US, "%s,%s,%s,%s,%s,%.2f,%d,%s\n",
                    escape(sessionId),
                    escape(timestamp),
                    escape(session.candidateName()),
                    escape(session.registerNo()),
                    escape(session.department()),
                    session.compositeCq(),
                    session.percentile(),
                    escape(paradigms.toString())
            ));
        }
    }

    private void writeTrialRecords(String sessionId, SessionSummary session) throws IOException {
        boolean isNew = !Files.exists(trialsFile) || Files.size(trialsFile) == 0;
        try (BufferedWriter bw = Files.newBufferedWriter(trialsFile, StandardCharsets.UTF_8,
                StandardOpenOption.CREATE, StandardOpenOption.APPEND)) {
            if (isNew) {
                bw.write("SessionId,CandidateName,RegisterNo,Paradigm,Condition,Stimulus,Probe,Answer,CorrectTarget,IsCorrect,RtMillis,TimedOut,Hints,TimestampNanos\n");
            }

            for (ParadigmResult pr : session.results().values()) {
                for (TrialRecord tr : pr.records()) {
                    if ("INFO".equalsIgnoreCase(tr.trial().condition())) continue;
                    Trial t = tr.trial();
                    Response r = tr.response();

                    bw.write(String.format(Locale.US, "%s,%s,%s,%s,%s,%s,%s,%s,%s,%b,%.2f,%b,%d,%d\n",
                            escape(sessionId),
                            escape(session.candidateName()),
                            escape(session.registerNo()),
                            escape(t.paradigm().name()),
                            escape(t.condition()),
                            escape(t.stimulus()),
                            t.probe() == null ? "" : String.valueOf(t.probe()),
                            escape(r.answer()),
                            escape(t.correct()),
                            tr.correct(),
                            tr.rtMillis(),
                            r.timedOut(),
                            r.hints(),
                            tr.timestampNanos()
                    ));
                }
            }
        }
    }

    private String escape(String value) {
        if (value == null) return "";
        if (value.contains(",") || value.contains("\"") || value.contains("\n") || value.contains("\r")) {
            return "\"" + value.replace("\"", "\"\"") + "\"";
        }
        return value;
    }

    public Path getSessionsFile() {
        return sessionsFile;
    }

    public Path getTrialsFile() {
        return trialsFile;
    }
}
