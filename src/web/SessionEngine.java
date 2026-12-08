package web;

import analytics.ScoreCard;
import core.*;
import ui.ParadigmRegistry;

import java.nio.file.Path;
import java.util.*;
import java.util.random.RandomGenerator;

/**
 * Thread-safe session controller bridging the Java SE 21 psychometric engine
 * with the Spatial Daylight 3D Web UI.
 */
public final class SessionEngine {

    private final Path dataDir;
    private final SupabaseClient supabase = new SupabaseClient();

    public SessionEngine(Path dataDir) {
        this.dataDir = dataDir;
    }

    private String candidateName = "Player";
    private String registerNo = "GUEST";
    private String department = "Cognitive Training";

    private final List<ParadigmId> queue = new ArrayList<>();
    private int queueIndex = 0;
    private double currentScale = 0.5;
    private long batteryStartNanos = System.nanoTime();

    private Paradigm activeParadigm;
    private Trial activeTrial;
    private long trialStartNanos;
    private int hintsForActiveTrial = 0;

    private final Map<ParadigmId, ParadigmResult> completedResults = new LinkedHashMap<>();
    private ScoreCard lastScoreCard;

    private static volatile List<Map<String, Object>> cachedCatalog;

    private static List<Map<String, Object>> getStaticCatalog() {
        if (cachedCatalog != null) return cachedCatalog;
        List<Map<String, Object>> items = new ArrayList<>();
        RandomGenerator rng = new java.util.Random();
        for (ParadigmId id : ParadigmId.values()) {
            String instructions = id.label();
            try {
                Paradigm sample = ParadigmRegistry.create(id, 0.5, rng);
                instructions = sample.instructions();
            } catch (Throwable t) {
                System.err.println("Catalog init warning for " + id + ": " + t.getMessage());
            }
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", id.name());
            m.put("label", id.label());
            m.put("domain", id.domain().name());
            m.put("domainTitle", domainTitle(id.domain()));
            m.put("instructions", instructions);
            items.add(m);
        }
        cachedCatalog = List.copyOf(items);
        return cachedCatalog;
    }

    public synchronized Map<String, Object> getCatalog(AuthManager auth, AuthManager.AuthSession session) {
        Map<String, Object> insights = auth.getPlayerSessionInsights(session);
        @SuppressWarnings("unchecked")
        List<String> recList = (List<String>) insights.getOrDefault("recommendedIds", List.of());
        Set<String> recSet = new HashSet<>(recList);
        @SuppressWarnings("unchecked")
        Map<String, Integer> playedCounts = (Map<String, Integer>) insights.getOrDefault("playedCounts", Map.of());

        List<Map<String, Object>> baseList = getStaticCatalog();
        List<Map<String, Object>> items = new ArrayList<>(baseList.size());
        for (Map<String, Object> base : baseList) {
            Map<String, Object> m = new LinkedHashMap<>(base);
            String id = String.valueOf(base.get("id"));
            m.put("unlocked", auth.isStageAllowed(session, id));
            m.put("recommended", recSet.contains(id));
            m.put("playCount", playedCounts.getOrDefault(id, 0));
            items.add(m);
        }
        Map<String, Object> res = new LinkedHashMap<>();
        res.put("username", session.username());
        res.put("role", session.role().name());
        res.put("paradigms", items);
        res.put("playerInsights", insights);
        return res;
    }

    public synchronized Map<String, Object> startSession(AuthManager auth, AuthManager.AuthSession session,
                                                         String mode, String paradigmIdStr, double scale) {
        this.candidateName = session.username();
        this.registerNo = session.role().name();
        this.department = "3D Cognitive Suite";

        this.currentScale = (scale > 0.1 && scale <= 2.0) ? scale : 0.5;
        this.queue.clear();
        this.completedResults.clear();
        this.lastScoreCard = null;
        this.queueIndex = 0;
        this.batteryStartNanos = System.nanoTime();

        if ("ADAPTIVE".equalsIgnoreCase(mode)) {
            Map<String, Object> insights = auth.getPlayerSessionInsights(session);
            Object recScaleObj = insights.get("recommendedScale");
            if (recScaleObj instanceof Number n) {
                this.currentScale = n.doubleValue();
            }
            @SuppressWarnings("unchecked")
            List<String> recIds = (List<String>) insights.getOrDefault("recommendedIds", List.of());
            for (String pid : recIds) {
                try {
                    ParadigmId id = ParadigmId.valueOf(pid);
                    if (auth.isStageAllowed(session, id.name())) {
                        this.queue.add(id);
                    }
                } catch (IllegalArgumentException ignored) {}
            }
            if (this.queue.isEmpty()) {
                for (ParadigmId id : ParadigmId.values()) {
                    if (auth.isStageAllowed(session, id.name())) {
                        this.queue.add(id);
                        if (this.queue.size() >= 3) break;
                    }
                }
            }
            if (this.queue.isEmpty()) {
                return Map.of("status", "LOCKED", "error", "No trial stages are currently enabled.");
            }
        } else if ("BATTERY".equalsIgnoreCase(mode)) {
            for (ParadigmId id : ParadigmId.values()) {
                if (auth.isStageAllowed(session, id.name())) {
                    this.queue.add(id);
                }
            }
            if (this.queue.isEmpty()) {
                return Map.of("status", "LOCKED", "error", "No trial stages are currently enabled.");
            }
        } else {
            ParadigmId id = ParadigmId.valueOf(paradigmIdStr);
            if (!auth.isStageAllowed(session, id.name())) {
                auth.logAudit(session.username(), "ACCESS_DENIED", "Locked stage requested: " + id.name());
                return Map.of("status", "LOCKED", "paradigmId", id.name(),
                        "error", "This 3D stage is locked in Trial Mode. Sign in or register for free to unlock all 8 stages.");
            }
            this.queue.add(id);
        }

        return beginNextParadigm();
    }

    private Map<String, Object> beginNextParadigm() {
        if (queueIndex >= queue.size()) {
            return finishBattery();
        }
        ParadigmId id = queue.get(queueIndex);
        this.activeParadigm = ParadigmRegistry.create(id, currentScale, new java.util.Random());
        this.activeTrial = null;
        this.hintsForActiveTrial = 0;

        Map<String, Object> res = new LinkedHashMap<>();
        res.put("status", "INTRO");
        res.put("queueIndex", queueIndex);
        res.put("queueTotal", queue.size());
        res.put("paradigmId", id.name());
        res.put("label", id.label());
        res.put("domain", id.domain().name());
        res.put("domainTitle", domainTitle(id.domain()));
        res.put("attribution", id.attribution());
        res.put("instructions", activeParadigm.instructions());
        return res;
    }

    public synchronized Map<String, Object> nextTrial() {
        if (activeParadigm == null) {
            return Map.of("status", "IDLE");
        }
        Trial t = activeParadigm.next();
        if (t == null) {
            ParadigmResult pr = activeParadigm.summarize();
            completedResults.put(pr.id(), pr);
            queueIndex++;
            if (queueIndex >= queue.size()) {
                return finishBattery();
            }
            Map<String, Object> nextIntro = beginNextParadigm();
            nextIntro.put("previousResult", serializeParadigmResult(pr));
            return nextIntro;
        }

        this.activeTrial = t;
        this.trialStartNanos = System.nanoTime();
        this.hintsForActiveTrial = 0;

        if (t.toneHz() > 0) {
            AudioCue.playTone(t.toneHz(), 220);
        }

        Map<String, Object> res = new LinkedHashMap<>();
        res.put("status", "TRIAL");
        res.put("queueIndex", queueIndex);
        res.put("queueTotal", queue.size());
        res.put("trial", serializeTrial(t));
        return res;
    }

    public synchronized Map<String, Object> submitResponse(String answer, double clientRtMs, boolean timedOut) {
        if (activeParadigm == null || activeTrial == null) {
            return Map.of("status", "IDLE");
        }
        long serverRtNanos = Math.max(1_000_000L, System.nanoTime() - trialStartNanos);
        long rtNanos = (clientRtMs > 0) ? (long) (clientRtMs * 1_000_000.0) : serverRtNanos;
        Response resp = timedOut
                ? Response.timeout(rtNanos)
                : Response.answerWithHints(answer == null ? "" : answer, rtNanos, hintsForActiveTrial);

        TrialRecord rec = activeParadigm.submit(activeTrial, resp);

        Map<String, Object> recMap = new LinkedHashMap<>();
        recMap.put("correct", rec.correct());
        recMap.put("expected", activeTrial.correct());
        recMap.put("rtMs", Math.round(rec.rtMillis() * 10.0) / 10.0);

        Map<String, Object> nextPayload = nextTrial();
        Map<String, Object> combined = new LinkedHashMap<>(nextPayload);
        combined.put("lastRecord", recMap);
        return combined;
    }

    public synchronized Map<String, Object> requestHint() {
        if (activeParadigm == null || activeTrial == null) {
            return Map.of("hint", "");
        }
        Optional<String> h = activeParadigm.hint(activeTrial, hintsForActiveTrial);
        if (h.isPresent()) {
            hintsForActiveTrial++;
            return Map.of("hint", h.get(), "hintsUsed", hintsForActiveTrial);
        }
        return Map.of("hint", "", "hintsUsed", hintsForActiveTrial);
    }

    private Map<String, Object> finishBattery() {
        long endNanos = System.nanoTime();
        ScoreCard card = ScoreCard.fromResults(candidateName, registerNo, department, completedResults);
        this.lastScoreCard = card;

        try {
            SessionSummary summary = card.toSessionSummary(batteryStartNanos, endNanos);
            SessionDao dao = DaoFactory.createCompositeDao(dataDir);
            dao.saveSession(summary);
            supabase.saveSessionAndTrials(summary);
        } catch (Exception e) {
            System.err.println("Session persistence notice: " + e.getMessage());
        }

        Map<String, Object> res = new LinkedHashMap<>();
        res.put("status", "RESULTS");
        res.put("scoreCard", serializeScoreCard(card));
        return res;
    }

    public synchronized Map<String, Object> getLastResults() {
        if (lastScoreCard == null) {
            return Map.of("available", false);
        }
        Map<String, Object> res = new LinkedHashMap<>();
        res.put("available", true);
        res.put("scoreCard", serializeScoreCard(lastScoreCard));
        return res;
    }

    private Map<String, Object> serializeTrial(Trial t) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("paradigm", t.paradigm().name());
        m.put("condition", t.condition());
        m.put("caption", t.caption());
        m.put("stimulus", t.stimulus());
        m.put("inkHex", t.inkHex());
        m.put("gridSize", t.gridSize());
        m.put("lit", t.lit());
        m.put("noise", t.noise());
        m.put("probe", t.probe());
        m.put("options", t.options());
        m.put("exposureMs", t.exposureMs());
        m.put("timeoutMs", t.timeoutMs());
        m.put("textEntry", t.textEntry());
        m.put("redSignal", t.redSignal());
        m.put("toneHz", t.toneHz());
        return m;
    }

    private Map<String, Object> serializeParadigmResult(ParadigmResult pr) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", pr.id().name());
        m.put("label", pr.id().label());
        m.put("domain", pr.id().domain().name());
        m.put("score", Math.round(pr.score0to100() * 10.0) / 10.0);
        m.put("metrics", pr.metrics());
        m.put("trialCount", pr.records().size());
        long correctCount = pr.records().stream().filter(TrialRecord::correct).count();
        m.put("accuracy", pr.records().isEmpty() ? 0.0 : Math.round((correctCount * 1000.0) / pr.records().size()) / 10.0);
        return m;
    }

    private Map<String, Object> serializeScoreCard(ScoreCard card) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("candidateName", card.candidateName());
        m.put("registerNo", card.registerNo());
        m.put("department", card.department());
        m.put("compositeCq", Math.round(card.compositeCq() * 10.0) / 10.0);
        m.put("percentile", card.percentile());
        m.put("tierLabel", card.tierLabel());

        Map<String, Double> domains = new LinkedHashMap<>();
        for (Map.Entry<Domain, Double> e : card.domainScores().entrySet()) {
            domains.put(domainTitle(e.getKey()), Math.round(e.getValue() * 10.0) / 10.0);
        }
        m.put("domainScores", domains);
        m.put("radarAxes", card.radarAxes());

        List<Map<String, Object>> results = new ArrayList<>();
        for (ParadigmResult pr : card.paradigmResults().values()) {
            results.add(serializeParadigmResult(pr));
        }
        m.put("paradigmResults", results);
        m.put("clinicalReport", card.toText());
        return m;
    }

    private static String domainTitle(Domain d) {
        return switch (d) {
            case WM -> "Working Memory";
            case EF -> "Executive Function";
            case VR -> "Verbal Recall";
        };
    }
}
