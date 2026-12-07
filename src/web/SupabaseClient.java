package web;

import core.ParadigmResult;
import core.SessionSummary;
import core.TrialRecord;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.*;

/**
 * Zero-dependency Java 21 HttpClient bridge for Supabase PostgreSQL (PostgREST API).
 * Automatically activates when SUPABASE_URL and SUPABASE_KEY environment variables are set,
 * giving permanent cloud persistence across Render container restarts.
 */
public final class SupabaseClient {

    private final String baseUrl;
    private final String apiKey;
    private final HttpClient http;

    public SupabaseClient() {
        String url = System.getenv("SUPABASE_URL");
        String key = System.getenv("SUPABASE_KEY");
        this.baseUrl = (url != null && !url.isBlank()) ? url.trim().replaceAll("/+$", "") : "";
        this.apiKey = (key != null && !key.isBlank()) ? key.trim() : "";
        this.http = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(6))
                .build();
    }

    public boolean isEnabled() {
        return !baseUrl.isEmpty() && !apiKey.isEmpty();
    }

    public void upsertUser(AuthManager.UserRecord u) {
        if (!isEnabled()) return;
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("username", u.username());
        row.put("role", u.role());
        row.put("provider", u.provider());
        row.put("salt_hex", u.saltHex());
        row.put("hash_hex", u.hashHex());
        row.put("created_at", u.createdAt());
        postJson("/rest/v1/ctc_users?on_conflict=username", row, "resolution=merge-duplicates,return=minimal");
    }

    public List<AuthManager.UserRecord> fetchAllUsers() {
        List<AuthManager.UserRecord> out = new ArrayList<>();
        if (!isEnabled()) return out;
        String body = getJson("/rest/v1/ctc_users?select=username,role,provider,salt_hex,hash_hex,created_at&order=created_at.asc");
        if (body == null || !body.startsWith("[")) return out;
        // Parse array of objects
        Object parsed = parseJsonArray(body);
        if (parsed instanceof List<?> list) {
            for (Object o : list) {
                if (o instanceof Map<?, ?> m) {
                    out.add(new AuthManager.UserRecord(
                            str(m.get("username")),
                            str(m.get("role")),
                            str(m.get("provider")),
                            str(m.get("salt_hex")),
                            str(m.get("hash_hex")),
                            str(m.get("created_at"))
                    ));
                }
            }
        }
        return out;
    }

    public void saveSessionAndTrials(SessionSummary summary) {
        if (!isEnabled() || summary == null) return;
        Thread.startVirtualThread(() -> {
            String sid = UUID.randomUUID().toString();
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("session_id", sid);
            row.put("candidate_name", summary.candidateName());
            row.put("register_no", summary.registerNo());
            row.put("composite_cq", Math.round(summary.compositeCq() * 100.0) / 100.0);
            row.put("percentile", summary.percentile());
            row.put("duration_ms", Math.max(0L, (summary.completedAtNanos() - summary.startedAtNanos()) / 1_000_000L));
            row.put("created_at", Instant.now().toString());
            postJson("/rest/v1/ctc_sessions", row, "return=minimal");

            List<Map<String, Object>> trialRows = new ArrayList<>();
            for (ParadigmResult pr : summary.results().values()) {
                for (TrialRecord tr : pr.records()) {
                    Map<String, Object> tRow = new LinkedHashMap<>();
                    tRow.put("session_id", sid);
                    tRow.put("paradigm", tr.trial().paradigm().name());
                    tRow.put("condition", tr.trial().condition());
                    tRow.put("correct", tr.correct());
                    tRow.put("rt_ms", Math.round(tr.rtMillis() * 100.0) / 100.0);
                    tRow.put("timed_out", tr.response().timedOut());
                    trialRows.add(tRow);
                }
            }
            if (!trialRows.isEmpty()) {
                postJson("/rest/v1/ctc_trials", trialRows, "return=minimal");
            }
        });
    }

    public List<List<String>> fetchRecentSessions(int limit) {
        List<List<String>> rows = new ArrayList<>();
        if (!isEnabled()) return rows;
        String body = getJson("/rest/v1/ctc_sessions?select=created_at,candidate_name,register_no,composite_cq,percentile,duration_ms&order=created_at.desc&limit=" + limit);
        if (body == null || !body.startsWith("[")) return rows;
        Object parsed = parseJsonArray(body);
        if (parsed instanceof List<?> list && !list.isEmpty()) {
            rows.add(List.of("Timestamp", "User", "Role", "CQ Score", "Percentile", "Duration (ms)"));
            for (Object o : list) {
                if (o instanceof Map<?, ?> m) {
                    rows.add(List.of(
                            str(m.get("created_at")),
                            str(m.get("candidate_name")),
                            str(m.get("register_no")),
                            str(m.get("composite_cq")),
                            str(m.get("percentile")),
                            str(m.get("duration_ms"))
                    ));
                }
            }
        }
        return rows;
    }

    public void logAudit(String actor, String action, String detail) {
        if (!isEnabled()) return;
        Thread.startVirtualThread(() -> {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("actor", actor);
            row.put("action", action);
            row.put("detail", detail);
            row.put("created_at", Instant.now().toString());
            postJson("/rest/v1/ctc_audit_logs", row, "return=minimal");
        });
    }

    private void postJson(String path, Object payload, String prefer) {
        try {
            String json = JsonUtil.stringify(payload);
            HttpRequest.Builder b = HttpRequest.newBuilder()
                    .uri(URI.create(baseUrl + path))
                    .timeout(Duration.ofSeconds(8))
                    .header("apikey", apiKey)
                    .header("Authorization", "Bearer " + apiKey)
                    .header("Content-Type", "application/json");
            if (prefer != null && !prefer.isEmpty()) {
                b.header("Prefer", prefer);
            }
            HttpRequest req = b.POST(HttpRequest.BodyPublishers.ofString(json, StandardCharsets.UTF_8)).build();
            HttpResponse<String> res = http.send(req, HttpResponse.BodyHandlers.ofString());
            if (res.statusCode() >= 400) {
                System.err.println("Supabase POST " + path + " -> " + res.statusCode() + ": " + res.body());
            }
        } catch (Exception e) {
            System.err.println("Supabase POST error (" + path + "): " + e.getMessage());
        }
    }

    private String getJson(String path) {
        try {
            HttpRequest req = HttpRequest.newBuilder()
                    .uri(URI.create(baseUrl + path))
                    .timeout(Duration.ofSeconds(8))
                    .header("apikey", apiKey)
                    .header("Authorization", "Bearer " + apiKey)
                    .GET()
                    .build();
            HttpResponse<String> res = http.send(req, HttpResponse.BodyHandlers.ofString());
            if (res.statusCode() >= 200 && res.statusCode() < 300) {
                return res.body();
            }
            System.err.println("Supabase GET " + path + " -> " + res.statusCode());
        } catch (Exception e) {
            System.err.println("Supabase GET error (" + path + "): " + e.getMessage());
        }
        return null;
    }

    private static Object parseJsonArray(String jsonArray) {
        Map<String, Object> wrapped = JsonUtil.parseObject("{\"items\":" + jsonArray + "}");
        return wrapped.get("items");
    }

    private static String str(Object o) {
        return o == null ? "" : String.valueOf(o);
    }
}
