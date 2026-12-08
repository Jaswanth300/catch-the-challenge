package web;

import core.Domain;
import core.ParadigmId;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.security.spec.InvalidKeySpecException;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Hardened Role-Based Access Control (RBAC), PBKDF2-HMAC-SHA256 Credential Store,
 * Brute-Force Rate Limiter, Google OAuth2 Integration, Trial Policy, and Security Audit Logger.
 */
public final class AuthManager {

    public enum Role { GUEST, PLAYER, ADMIN }

    private static final int PBKDF2_ITERATIONS = 120_000;
    private static final int PBKDF2_KEY_BITS = 256;
    private static final int MAX_FAILED_ATTEMPTS = 5;
    private static final long LOCKOUT_SECONDS = 60;

    public record UserRecord(String username, String role, String provider, String saltHex, String hashHex, String createdAt) {}

    public record AuthSession(String token, String username, Role role, long expiresAtEpochSec) {
        public boolean isExpired() {
            return Instant.now().getEpochSecond() > expiresAtEpochSec;
        }
    }

    private record FailTracker(int count, long lockedUntilEpochSec) {}

    private final Path dataDir;
    private final Path usersFile;
    private final Path configFile;
    private final Path oauthFile;
    private final Path auditFile;

    private final Map<String, UserRecord> users = new ConcurrentHashMap<>();
    private final Map<String, AuthSession> activeTokens = new ConcurrentHashMap<>();
    private final Map<String, FailTracker> failTrackers = new ConcurrentHashMap<>();
    private final Map<String, String> oauthStates = new ConcurrentHashMap<>();
    private final Set<String> trialUnlockedStages = ConcurrentHashMap.newKeySet();
    private final SecureRandom rng = new SecureRandom();
    private final SupabaseClient supabase = new SupabaseClient();

    private volatile String googleClientId = "";
    private volatile String googleClientSecret = "";

    public AuthManager(Path dataDir) {
        this.dataDir = dataDir;
        this.usersFile = dataDir.resolve("users.csv");
        this.configFile = dataDir.resolve("trial_config.txt");
        this.oauthFile = dataDir.resolve("oauth_config.properties");
        this.auditFile = dataDir.resolve("security_audit.log");
        initStorage();
    }

    private void initStorage() {
        try {
            Files.createDirectories(dataDir);
            if (Files.exists(usersFile)) {
                List<String> lines = Files.readAllLines(usersFile, StandardCharsets.UTF_8);
                for (int i = 1; i < lines.size(); i++) {
                    String line = lines.get(i).trim();
                    if (line.isEmpty()) continue;
                    String[] parts = line.split(",", -1);
                    if (parts.length >= 6) {
                        users.put(parts[0].toLowerCase(Locale.ROOT),
                                new UserRecord(parts[0], parts[1], parts[2], parts[3], parts[4], parts[5]));
                    } else if (parts.length == 5) {
                        users.put(parts[0].toLowerCase(Locale.ROOT),
                                new UserRecord(parts[0], parts[1], "LOCAL", parts[2], parts[3], parts[4]));
                    }
                }
            }
            if (supabase.isEnabled()) {
                for (UserRecord cu : supabase.fetchAllUsers()) {
                    users.put(cu.username().toLowerCase(Locale.ROOT), cu);
                }
            }
            if (!users.containsKey("admin")) {
                registerInternal("admin", "Admin@2026", Role.ADMIN, "LOCAL");
                logAudit("SYSTEM", "SEED_ADMIN", "Initialized default ADMIN account with PBKDF2-HMAC-SHA256");
            }
            if (Files.exists(configFile)) {
                for (String l : Files.readAllLines(configFile, StandardCharsets.UTF_8)) {
                    if (!l.isBlank()) trialUnlockedStages.add(l.trim());
                }
            } else {
                trialUnlockedStages.addAll(List.of("SPATIAL_MATRIX", "STROOP", "ANAGRAM"));
                saveTrialConfig();
            }
            loadOAuthConfig();
        } catch (IOException e) {
            System.err.println("AuthManager init warning: " + e.getMessage());
        }
    }

    private void loadOAuthConfig() {
        String envId = System.getenv("GOOGLE_CLIENT_ID");
        String envSec = System.getenv("GOOGLE_CLIENT_SECRET");
        if (envId != null && !envId.isBlank()) googleClientId = envId.trim();
        if (envSec != null && !envSec.isBlank()) googleClientSecret = envSec.trim();
        if (Files.exists(oauthFile)) {
            try {
                Properties p = new Properties();
                try (var in = Files.newInputStream(oauthFile)) {
                    p.load(in);
                }
                if (googleClientId.isEmpty()) googleClientId = p.getProperty("google.clientId", "").trim();
                if (googleClientSecret.isEmpty()) googleClientSecret = p.getProperty("google.clientSecret", "").trim();
            } catch (IOException ignored) {}
        }
    }

    public boolean isGoogleOAuthConfigured() {
        return googleClientId != null && !googleClientId.isBlank()
                && googleClientSecret != null && !googleClientSecret.isBlank();
    }

    public String getGoogleClientId() {
        return googleClientId;
    }

    public String getGoogleClientSecret() {
        return googleClientSecret;
    }

    public String createOAuthState(String codeVerifier) {
        String state = generateToken();
        oauthStates.put(state, codeVerifier);
        return state;
    }

    public String consumeOAuthState(String state) {
        if (state == null) return null;
        return oauthStates.remove(state);
    }

    public synchronized Map<String, Object> saveGoogleOAuthConfig(AuthSession actor, String clientId, String clientSecret) {
        if (actor == null || actor.role() != Role.ADMIN) {
            return Map.of("ok", false, "error", "Admin privileges required.");
        }
        this.googleClientId = clientId == null ? "" : clientId.trim();
        this.googleClientSecret = clientSecret == null ? "" : clientSecret.trim();
        try {
            Properties p = new Properties();
            p.setProperty("google.clientId", this.googleClientId);
            p.setProperty("google.clientSecret", this.googleClientSecret);
            try (var out = Files.newOutputStream(oauthFile)) {
                p.store(out, "Google OAuth 2.0 Configuration");
            }
            logAudit(actor.username(), "OAUTH_CONFIG_UPDATE", "Configured=" + isGoogleOAuthConfigured());
            return Map.of("ok", true, "configured", isGoogleOAuthConfigured());
        } catch (IOException e) {
            return Map.of("ok", false, "error", e.getMessage());
        }
    }

    public synchronized Map<String, Object> login(String username, String password) {
        if (username == null || username.isBlank() || password == null || password.isEmpty()) {
            logAudit("UNKNOWN", "LOGIN_FAIL", "Empty credentials");
            return Map.of("ok", false, "error", "Username and password are required.");
        }
        String key = username.trim().toLowerCase(Locale.ROOT);
        long now = Instant.now().getEpochSecond();

        FailTracker ft = failTrackers.get(key);
        if (ft != null && ft.lockedUntilEpochSec() > now) {
            long wait = ft.lockedUntilEpochSec() - now;
            logAudit(key, "RATE_LIMIT_BLOCK", "Locked for " + wait + "s");
            return Map.of("ok", false, "error", "Too many failed attempts. Try again in " + wait + "s.");
        }

        UserRecord rec = users.get(key);
        if (rec == null || "GOOGLE".equals(rec.provider())) {
            recordFailure(key, now);
            logAudit(key, "LOGIN_FAIL", "Invalid account or provider");
            return Map.of("ok", false, "error", "Invalid username or password.");
        }

        boolean valid = verifyPassword(password, rec.saltHex(), rec.hashHex());
        if (!valid) {
            recordFailure(key, now);
            logAudit(rec.username(), "LOGIN_FAIL", "Password mismatch");
            return Map.of("ok", false, "error", "Invalid username or password.");
        }

        failTrackers.remove(key);
        // Upgrade legacy SHA-256 hash to PBKDF2 automatically
        if (rec.hashHex().length() == 64 && !rec.hashHex().startsWith("pbkdf2:")) {
            String newHash = hashPbkdf2(password, rec.saltHex());
            users.put(key, new UserRecord(rec.username(), rec.role(), rec.provider(), rec.saltHex(), newHash, rec.createdAt()));
            saveUsers();
        }

        return issueSession(rec);
    }

    public synchronized Map<String, Object> loginWithGoogleEmail(String email, String displayName, boolean verifiedOAuth) {
        String cleanEmail = sanitizeCsvField(email == null ? "" : email.trim().toLowerCase(Locale.ROOT));
        if (!cleanEmail.contains("@") || cleanEmail.length() < 5) {
            return Map.of("ok", false, "error", "Valid Google email address is required.");
        }
        UserRecord rec = users.get(cleanEmail);
        if (rec == null) {
            byte[] salt = new byte[16];
            rng.nextBytes(salt);
            String saltHex = toHex(salt);
            String now = Instant.now().toString();
            rec = new UserRecord(cleanEmail, Role.PLAYER.name(), "GOOGLE", saltHex, "oauth2:" + toHex(salt), now);
            users.put(cleanEmail, rec);
            saveUsers();
            final UserRecord cloudRec = rec;
            Thread.startVirtualThread(() -> supabase.upsertUser(cloudRec));
            logAudit(cleanEmail, "GOOGLE_SIGNUP", "VerifiedOAuth=" + verifiedOAuth + " Name=" + sanitizeCsvField(displayName));
        } else {
            logAudit(cleanEmail, "GOOGLE_LOGIN", "VerifiedOAuth=" + verifiedOAuth);
        }
        return issueSession(rec);
    }

    private Map<String, Object> issueSession(UserRecord rec) {
        Role role = Role.valueOf(rec.role());
        String token = generateToken();
        long exp = Instant.now().getEpochSecond() + 12 * 3600;
        activeTokens.put(token, new AuthSession(token, rec.username(), role, exp));
        logAudit(rec.username(), "LOGIN_SUCCESS", "Role=" + role + " Provider=" + rec.provider());
        return Map.of("ok", true, "token", token, "username", rec.username(), "role", role.name(), "provider", rec.provider());
    }

    private void recordFailure(String key, long now) {
        FailTracker prev = failTrackers.get(key);
        int nextCount = (prev == null || prev.lockedUntilEpochSec() > 0 && prev.lockedUntilEpochSec() <= now) ? 1 : prev.count() + 1;
        long lockUntil = (nextCount >= MAX_FAILED_ATTEMPTS) ? (now + LOCKOUT_SECONDS) : 0;
        if (lockUntil > 0) {
            logAudit(key, "RATE_LIMIT_LOCKOUT", "Account locked for " + LOCKOUT_SECONDS + "s after " + nextCount + " failures");
        }
        failTrackers.put(key, new FailTracker(nextCount, lockUntil));
    }

    public synchronized Map<String, Object> registerPlayer(String username, String password) {
        String cleanUser = sanitizeUsername(username);
        if (cleanUser.length() < 3) {
            return Map.of("ok", false, "error", "Username must be at least 3 alphanumeric characters.");
        }
        if (password == null || password.length() < 8) {
            return Map.of("ok", false, "error", "Password must be at least 8 characters for security.");
        }
        String key = cleanUser.toLowerCase(Locale.ROOT);
        if (users.containsKey(key)) {
            return Map.of("ok", false, "error", "Username already exists.");
        }
        registerInternal(cleanUser, password, Role.PLAYER, "LOCAL");
        logAudit(cleanUser, "REGISTER", "Created PLAYER account (PBKDF2)");
        return login(cleanUser, password);
    }

    public synchronized Map<String, Object> adminCreateUser(AuthSession actor, String username, String password, String roleStr) {
        if (actor == null || actor.role() != Role.ADMIN) {
            return Map.of("ok", false, "error", "Admin privileges required.");
        }
        String cleanUser = sanitizeUsername(username);
        if (cleanUser.length() < 3 || password == null || password.length() < 8) {
            return Map.of("ok", false, "error", "Valid username (>=3) and password (>=8) required.");
        }
        String key = cleanUser.toLowerCase(Locale.ROOT);
        if (users.containsKey(key)) {
            return Map.of("ok", false, "error", "User already exists.");
        }
        Role targetRole = "ADMIN".equalsIgnoreCase(roleStr) ? Role.ADMIN : Role.PLAYER;
        registerInternal(cleanUser, password, targetRole, "LOCAL");
        logAudit(actor.username(), "ADMIN_CREATE_USER", "Created " + cleanUser + " (" + targetRole + ")");
        return Map.of("ok", true);
    }

    public AuthSession authenticate(String token) {
        if (token == null || token.isBlank()) {
            return new AuthSession("", "Guest", Role.GUEST, Long.MAX_VALUE);
        }
        AuthSession s = activeTokens.get(token);
        if (s == null || s.isExpired()) {
            if (s != null) activeTokens.remove(token);
            return new AuthSession("", "Guest", Role.GUEST, Long.MAX_VALUE);
        }
        return s;
    }

    public void logout(String token) {
        if (token != null && !token.isBlank()) {
            AuthSession s = activeTokens.remove(token);
            if (s != null) logAudit(s.username(), "LOGOUT", "Session ended");
        }
    }

    public boolean isStageAllowed(AuthSession session, String paradigmId) {
        if (session != null && (session.role() == Role.ADMIN || session.role() == Role.PLAYER)) {
            return true;
        }
        return trialUnlockedStages.contains(paradigmId);
    }

    public synchronized Map<String, Object> setTrialStage(AuthSession actor, String paradigmId, boolean unlocked) {
        if (actor == null || actor.role() != Role.ADMIN) {
            return Map.of("ok", false, "error", "Admin privileges required.");
        }
        if (unlocked) trialUnlockedStages.add(paradigmId);
        else trialUnlockedStages.remove(paradigmId);
        saveTrialConfig();
        logAudit(actor.username(), "TRIAL_POLICY_UPDATE", paradigmId + " unlocked=" + unlocked);
        return Map.of("ok", true, "trialStages", new ArrayList<>(trialUnlockedStages));
    }

    public synchronized Map<String, Object> getAdminDashboardData(AuthSession actor) {
        if (actor == null || actor.role() != Role.ADMIN) {
            return Map.of("ok", false, "error", "Admin privileges required.");
        }

        List<Map<String, String>> userList = new ArrayList<>();
        for (UserRecord u : users.values()) {
            Map<String, String> m = new LinkedHashMap<>();
            m.put("username", u.username());
            m.put("role", u.role());
            m.put("provider", u.provider());
            m.put("createdAt", u.createdAt());
            m.put("hashPreview", u.hashHex().substring(0, Math.min(20, u.hashHex().length())) + "...");
            userList.add(m);
        }

        List<List<String>> sessionsRows = supabase.isEnabled()
                ? supabase.fetchRecentSessions(50)
                : readCsvRows(dataDir.resolve("sessions.csv"), 50);
        if (sessionsRows.isEmpty()) {
            sessionsRows = readCsvRows(dataDir.resolve("sessions.csv"), 50);
        }
        List<String> auditLines = readTailLines(auditFile, 50);

        Map<String, Object> security = new LinkedHashMap<>();
        security.put("hashAlgorithm", "PBKDF2-HMAC-SHA256 (120,000 iterations)");
        security.put("rateLimit", MAX_FAILED_ATTEMPTS + " attempts / " + LOCKOUT_SECONDS + "s lockout");
        security.put("cspEnabled", true);
        security.put("googleOAuthConfigured", isGoogleOAuthConfigured());
        security.put("googleClientId", googleClientId);
        security.put("databaseMode", supabase.isEnabled() ? "Supabase PostgreSQL (Cloud) + CSV" : "Local CSV / JDBC");

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("ok", true);
        out.put("users", userList);
        out.put("sessions", sessionsRows);
        out.put("trialsCount", Math.max(0, countLines(dataDir.resolve("trials.csv")) - 1));
        out.put("sessionsCount", Math.max(0, countLines(dataDir.resolve("sessions.csv")) - 1));
        out.put("trialStages", new ArrayList<>(trialUnlockedStages));
        out.put("auditLogs", auditLines);
        out.put("security", security);
        return out;
    }

    /**
     * Builds player-specific session history and an adaptive stage challenge
     * based on past Composite CQ, percentile, and stage coverage.
     */
    public synchronized Map<String, Object> getPlayerSessionInsights(AuthSession actor) {
        boolean isGuest = actor == null || actor.role() == Role.GUEST;
        String uname = actor == null ? "Guest" : actor.username();

        List<List<String>> allRows = supabase.isEnabled()
                ? supabase.fetchRecentSessions(100)
                : readCsvRows(dataDir.resolve("sessions.csv"), 100);
        if (allRows.isEmpty()) {
            allRows = readCsvRows(dataDir.resolve("sessions.csv"), 100);
        }

        List<Map<String, Object>> history = new ArrayList<>();
        Map<String, Integer> playedCounts = new HashMap<>();
        double sumCQ = 0.0;
        double bestCQ = 0.0;
        double latestCQ = 0.0;

        if (!isGuest) {
            for (List<String> row : allRows) {
                ParsedSession ps = parseSessionRow(row);
                if (ps == null) continue;
                if (!ps.candidateName().equalsIgnoreCase(uname)) continue;

                double cq = ps.compositeCQ();
                int pct = ps.percentile();
                String paradigmsRaw = ps.paradigms();

                if (history.isEmpty()) latestCQ = cq;
                if (cq > bestCQ) bestCQ = cq;
                sumCQ += cq;

                for (String pid : paradigmsRaw.split(";")) {
                    String cleanPid = pid.trim();
                    if (!cleanPid.isEmpty()) {
                        playedCounts.merge(cleanPid, 1, Integer::sum);
                    }
                }

                if (history.size() < 20) {
                    Map<String, Object> item = new LinkedHashMap<>();
                    item.put("sessionId", ps.sessionId());
                    item.put("timestamp", ps.timestamp());
                    item.put("compositeCQ", Math.round(cq * 100.0) / 100.0);
                    item.put("percentile", pct);
                    item.put("paradigms", paradigmsRaw.isEmpty() ? "3D Cognitive Session" : paradigmsRaw.replace(";", ", "));
                    history.add(item);
                }
            }
        }

        int count = history.size();
        double avgCQ = count > 0 ? (sumCQ / count) : 0.0;

        // Pick 3 adaptive stages: prioritize unplayed / least-played allowed stages across WM, EF, VR
        List<ParadigmId> allowed = new ArrayList<>();
        for (ParadigmId id : ParadigmId.values()) {
            if (isStageAllowed(actor, id.name())) allowed.add(id);
        }
        allowed.sort(Comparator.comparingInt(id -> playedCounts.getOrDefault(id.name(), 0)));

        List<String> recommendedIds = new ArrayList<>();
        for (Domain d : Domain.values()) {
            for (ParadigmId id : allowed) {
                if (id.domain() == d && !recommendedIds.contains(id.name())) {
                    recommendedIds.add(id.name());
                    break;
                }
            }
        }
        for (ParadigmId id : allowed) {
            if (recommendedIds.size() >= 3) break;
            if (!recommendedIds.contains(id.name())) recommendedIds.add(id.name());
        }

        double recommendedScale;
        String challengeTitle;
        String challengeReason;
        if (count == 0) {
            recommendedScale = 0.5;
            challengeTitle = "Starter Cognitive Baseline";
            challengeReason = isGuest
                    ? "Sign in to save your sessions and unlock personalized adaptive challenges."
                    : "Complete your first 3-stage baseline across Memory, Logic & Verbal to calibrate your adaptive challenges.";
        } else if (avgCQ < 45.0) {
            recommendedScale = 0.45;
            challengeTitle = "Confidence & Focus Builder";
            challengeReason = String.format(Locale.US,
                    "Based on your avg CQ (%.1f across %d sessions), this challenge targets fresh stages at a steady pace.", avgCQ, count);
        } else if (avgCQ < 70.0) {
            recommendedScale = 0.65;
            challengeTitle = "Adaptive Cross-Domain Boost";
            challengeReason = String.format(Locale.US,
                    "Your avg CQ is %.1f (%d sessions) — reordered to fresh stages at intermediate speed.", avgCQ, count);
        } else {
            recommendedScale = 0.85;
            challengeTitle = "Mastery High-Speed Sprint";
            challengeReason = String.format(Locale.US,
                    "Strong avg CQ (%.1f across %d sessions)! High-intensity adaptive stages selected to push your peak.", avgCQ, count);
        }

        Map<String, Object> res = new LinkedHashMap<>();
        res.put("ok", true);
        res.put("isGuest", isGuest);
        res.put("username", uname);
        res.put("sessionsCount", count);
        res.put("bestCQ", Math.round(bestCQ * 100.0) / 100.0);
        res.put("latestCQ", Math.round(latestCQ * 100.0) / 100.0);
        res.put("avgCQ", Math.round(avgCQ * 100.0) / 100.0);
        res.put("recommendedIds", recommendedIds);
        res.put("recommendedScale", recommendedScale);
        res.put("challengeTitle", challengeTitle);
        res.put("challengeReason", challengeReason);
        res.put("playedCounts", playedCounts);
        res.put("history", history);
        return res;
    }

    /**
     * Aggregates session telemetry into a ranked global leaderboard.
     */
    public synchronized Map<String, Object> getLeaderboardData() {
        List<List<String>> allRows = supabase.isEnabled()
                ? supabase.fetchRecentSessions(250)
                : readCsvRows(dataDir.resolve("sessions.csv"), 250);
        if (allRows.isEmpty()) {
            allRows = readCsvRows(dataDir.resolve("sessions.csv"), 250);
        }

        record PlayerAgg(String name, double bestCQ, double sumCQ, int bestPct, int count, String lastTs, String lastStages) {}
        Map<String, PlayerAgg> byPlayer = new LinkedHashMap<>();

        for (List<String> row : allRows) {
            ParsedSession ps = parseSessionRow(row);
            if (ps == null) continue;
            String name = ps.candidateName();
            if (name.isEmpty()
                    || "Guest".equalsIgnoreCase(name)
                    || "Player".equalsIgnoreCase(name)
                    || "Assessment Candidate".equalsIgnoreCase(name)) {
                continue;
            }
            double cq = ps.compositeCQ();
            int pct = ps.percentile();
            String ts = ps.timestamp();
            String stages = ps.paradigms().replace(";", ", ");

            String key = name.toLowerCase(Locale.ROOT);
            PlayerAgg prev = byPlayer.get(key);
            if (prev == null) {
                byPlayer.put(key, new PlayerAgg(name, cq, cq, pct, 1, ts, stages));
            } else {
                byPlayer.put(key, new PlayerAgg(
                        prev.name(),
                        Math.max(prev.bestCQ(), cq),
                        prev.sumCQ() + cq,
                        Math.max(prev.bestPct(), pct),
                        prev.count() + 1,
                        ts.compareTo(prev.lastTs()) > 0 ? ts : prev.lastTs(),
                        ts.compareTo(prev.lastTs()) > 0 ? stages : prev.lastStages()
                ));
            }
        }

        List<PlayerAgg> sorted = new ArrayList<>(byPlayer.values());
        sorted.sort((a, b) -> Double.compare(b.bestCQ(), a.bestCQ()));

        List<Map<String, Object>> leaders = new ArrayList<>();
        int rank = 1;
        for (PlayerAgg p : sorted) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("rank", rank++);
            m.put("name", p.name());
            m.put("bestCQ", Math.round(p.bestCQ() * 100.0) / 100.0);
            m.put("avgCQ", Math.round((p.sumCQ() / p.count()) * 100.0) / 100.0);
            m.put("bestPercentile", p.bestPct());
            m.put("sessionsCount", p.count());
            m.put("lastPlayed", p.lastTs());
            m.put("lastStages", p.lastStages());
            leaders.add(m);
            if (leaders.size() >= 25) break;
        }

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("ok", true);
        out.put("totalPlayers", sorted.size());
        out.put("leaders", leaders);
        return out;
    }

    private record ParsedSession(String sessionId, String timestamp, String candidateName, double compositeCQ, int percentile, String paradigms) {}

    private static ParsedSession parseSessionRow(List<String> row) {
        if (row == null || row.isEmpty()) return null;
        String c0 = row.get(0).trim();
        if ("SessionId".equalsIgnoreCase(c0) || "Timestamp".equalsIgnoreCase(c0)) return null;
        if (row.size() >= 8) {
            return new ParsedSession(
                    c0,
                    row.get(1).trim(),
                    row.get(2).trim(),
                    parseDoubleSafe(row.get(5)),
                    (int) Math.round(parseDoubleSafe(row.get(6))),
                    row.get(7).trim()
            );
        }
        if (row.size() >= 6) {
            String ts = c0.length() > 19 ? c0.substring(0, 19).replace('T', ' ') : c0;
            return new ParsedSession(
                    ts,
                    ts,
                    row.get(1).trim(),
                    parseDoubleSafe(row.get(3)),
                    (int) Math.round(parseDoubleSafe(row.get(4))),
                    ""
            );
        }
        return null;
    }

    private static double parseDoubleSafe(String s) {
        try { return Double.parseDouble(s.trim()); }
        catch (Exception e) { return 0.0; }
    }

    public synchronized Map<String, Object> clearTelemetryLogs(AuthSession actor) {
        if (actor == null || actor.role() != Role.ADMIN) {
            return Map.of("ok", false, "error", "Admin privileges required.");
        }
        try {
            Files.deleteIfExists(dataDir.resolve("sessions.csv"));
            Files.deleteIfExists(dataDir.resolve("trials.csv"));
            logAudit(actor.username(), "DB_PURGE", "Cleared sessions.csv and trials.csv");
            return Map.of("ok", true);
        } catch (IOException e) {
            return Map.of("ok", false, "error", e.getMessage());
        }
    }

    private void registerInternal(String username, String password, Role role, String provider) {
        byte[] salt = new byte[16];
        rng.nextBytes(salt);
        String saltHex = toHex(salt);
        String hashHex = hashPbkdf2(password, saltHex);
        String now = Instant.now().toString();
        UserRecord rec = new UserRecord(username, role.name(), provider, saltHex, hashHex, now);
        users.put(username.toLowerCase(Locale.ROOT), rec);
        saveUsers();
        Thread.startVirtualThread(() -> supabase.upsertUser(rec));
    }

    private void saveUsers() {
        try {
            StringBuilder sb = new StringBuilder("username,role,provider,salt_hex,hash_hex,created_at\n");
            for (UserRecord u : users.values()) {
                sb.append(sanitizeCsvField(u.username())).append(',')
                  .append(u.role()).append(',')
                  .append(u.provider()).append(',')
                  .append(u.saltHex()).append(',')
                  .append(u.hashHex()).append(',')
                  .append(u.createdAt()).append('\n');
            }
            Files.writeString(usersFile, sb.toString(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            System.err.println("Failed to save users.csv: " + e.getMessage());
        }
    }

    private void saveTrialConfig() {
        try {
            Files.writeString(configFile, String.join("\n", trialUnlockedStages) + "\n", StandardCharsets.UTF_8);
        } catch (IOException e) {
            System.err.println("Failed to save trial_config.txt: " + e.getMessage());
        }
    }

    public void logAudit(String actor, String action, String detail) {
        try {
            String line = Instant.now() + " | " + sanitizeCsvField(actor) + " | " + action + " | " + sanitizeCsvField(detail) + "\n";
            Files.writeString(auditFile, line, StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        } catch (IOException ignored) {}
        supabase.logAudit(actor, action, detail);
    }

    private static boolean verifyPassword(String password, String saltHex, String storedHash) {
        String computed = storedHash.startsWith("pbkdf2:")
                ? hashPbkdf2(password, saltHex)
                : hashLegacySha256(password, saltHex);
        return MessageDigest.isEqual(
                computed.getBytes(StandardCharsets.UTF_8),
                storedHash.getBytes(StandardCharsets.UTF_8));
    }

    private static String hashPbkdf2(String password, String saltHex) {
        try {
            PBEKeySpec spec = new PBEKeySpec(
                    password.toCharArray(),
                    saltHex.getBytes(StandardCharsets.UTF_8),
                    PBKDF2_ITERATIONS,
                    PBKDF2_KEY_BITS);
            SecretKeyFactory skf = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256");
            return "pbkdf2:" + toHex(skf.generateSecret(spec).getEncoded());
        } catch (NoSuchAlgorithmException | InvalidKeySpecException e) {
            throw new IllegalStateException(e);
        }
    }

    private static String hashLegacySha256(String password, String saltHex) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            md.update(saltHex.getBytes(StandardCharsets.UTF_8));
            return toHex(md.digest(password.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    private static String sanitizeUsername(String u) {
        if (u == null) return "";
        return u.trim().replaceAll("[^a-zA-Z0-9_.-]", "");
    }

    private static String sanitizeCsvField(String s) {
        if (s == null) return "";
        String clean = s.replaceAll("[\\r\\n,]", " ").trim();
        if (!clean.isEmpty() && "=+-@".indexOf(clean.charAt(0)) >= 0) {
            clean = "'" + clean;
        }
        return clean;
    }

    private String generateToken() {
        byte[] bytes = new byte[32];
        rng.nextBytes(bytes);
        return toHex(bytes);
    }

    private static String toHex(byte[] bytes) {
        StringBuilder sb = new StringBuilder(bytes.length * 2);
        for (byte b : bytes) sb.append(String.format("%02x", b));
        return sb.toString();
    }

    private static List<List<String>> readCsvRows(Path file, int maxRows) {
        List<List<String>> rows = new ArrayList<>();
        if (!Files.exists(file)) return rows;
        try {
            List<String> lines = Files.readAllLines(file, StandardCharsets.UTF_8);
            int limit = Math.min(lines.size(), maxRows + 1);
            for (int i = 0; i < limit; i++) {
                String line = lines.get(i).trim();
                if (!line.isEmpty()) rows.add(Arrays.asList(line.split(",", -1)));
            }
        } catch (IOException ignored) {}
        return rows;
    }

    private static int countLines(Path file) {
        if (!Files.exists(file)) return 0;
        try { return Files.readAllLines(file, StandardCharsets.UTF_8).size(); }
        catch (IOException e) { return 0; }
    }

    private static List<String> readTailLines(Path file, int maxLines) {
        if (!Files.exists(file)) return List.of();
        try {
            List<String> all = Files.readAllLines(file, StandardCharsets.UTF_8);
            int start = Math.max(0, all.size() - maxLines);
            return all.subList(start, all.size());
        } catch (IOException e) { return List.of(); }
    }
}
