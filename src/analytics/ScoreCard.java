package analytics;

import core.Domain;
import core.ParadigmId;
import core.ParadigmResult;
import core.SessionSummary;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

/**
 * Aggregated psychometric scorecard and evaluation summary.
 * Compiles domain ratings, 5-axis radar dimensions, percentile classifications,
 * and clinical text report outputs.
 */
public record ScoreCard(
        String candidateName,
        String registerNo,
        String department,
        Map<Domain, Double> domainScores,
        double compositeCq,
        int percentile,
        Map<String, Double> radarAxes,
        Map<ParadigmId, ParadigmResult> paradigmResults
) {
    public static ScoreCard fromResults(String candidateName, String regNo, String dept,
                                       Map<ParadigmId, ParadigmResult> results) {
        Map<Domain, List<Double>> domainBuckets = new EnumMap<>(Domain.class);
        for (Domain d : Domain.values()) domainBuckets.put(d, new ArrayList<>());

        for (ParadigmResult pr : results.values()) {
            domainBuckets.get(pr.id().domain()).add(pr.score0to100());
        }

        Map<Domain, Double> domainScores = new EnumMap<>(Domain.class);
        for (Map.Entry<Domain, List<Double>> entry : domainBuckets.entrySet()) {
            if (!entry.getValue().isEmpty()) {
                double avg = entry.getValue().stream().mapToDouble(v -> v).average().orElse(0.0);
                domainScores.put(entry.getKey(), avg);
            }
        }

        double cq = Psychometrics.compositeCq(domainScores);
        int percentile = Psychometrics.normScore(cq);

        // 5 Radar Axes mapping
        Map<String, Double> radar = new LinkedHashMap<>();
        // 1. WM Capacity (Spatial Matrix / O-Span)
        double wmCap = getMeanScore(results, ParadigmId.SPATIAL_MATRIX, ParadigmId.OSPAN);
        radar.put("WM Capacity", wmCap);

        // 2. Updating (Dual N-Back)
        double updating = getScore(results, ParadigmId.DUAL_NBACK, wmCap);
        radar.put("Updating", updating);

        // 3. Inhibition (Stroop / Flanker Go/No-Go)
        double inhib = getMeanScore(results, ParadigmId.STROOP, ParadigmId.FLANKER_GNG);
        radar.put("Inhibition", inhib);

        // 4. Flexibility (Task Switch)
        double flex = getScore(results, ParadigmId.TASK_SWITCH, inhib);
        radar.put("Flexibility", flex);

        // 5. Verbal Recall (Anagram / Delayed Recall)
        double verbal = getMeanScore(results, ParadigmId.ANAGRAM, ParadigmId.DELAYED_RECALL);
        radar.put("Verbal Recall", verbal);

        return new ScoreCard(candidateName, regNo, dept, domainScores, cq, percentile, radar, results);
    }

    private static double getScore(Map<ParadigmId, ParadigmResult> map, ParadigmId id, double fallback) {
        ParadigmResult r = map.get(id);
        return r != null ? r.score0to100() : fallback;
    }

    private static double getMeanScore(Map<ParadigmId, ParadigmResult> map, ParadigmId id1, ParadigmId id2) {
        ParadigmResult r1 = map.get(id1);
        ParadigmResult r2 = map.get(id2);
        if (r1 != null && r2 != null) return (r1.score0to100() + r2.score0to100()) / 2.0;
        if (r1 != null) return r1.score0to100();
        if (r2 != null) return r2.score0to100();
        return 70.0;
    }

    public SessionSummary toSessionSummary(long startNanos, long endNanos) {
        return new SessionSummary(candidateName, registerNo, department, startNanos, endNanos, paradigmResults, compositeCq, percentile);
    }

    public String tierLabel() {
        if (compositeCq >= 90.0) return "Superior / Top-Decile Software Aptitude (Rank 90+)";
        if (compositeCq >= 80.0) return "High Average / Strong Analytical Problem Solver (Rank 80-89)";
        if (compositeCq >= 70.0) return "Standard Average / Competent Cognitive Baseline (Rank 70-79)";
        if (compositeCq >= 60.0) return "Low Average / Context-Switching Conditioning Recommended (Rank 60-69)";
        return "High Interference Susceptibility (Below 60)";
    }

    public String toText() {
        StringBuilder sb = new StringBuilder();
        String ts = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));

        sb.append("================================================================================\n");
        sb.append("      CATCH THE CHALLENGE: PSYCHOMETRIC EVALUATION & CLINICAL REPORT           \n");
        sb.append("      Course: CSA0921 Programming in Java | Capstone Review Evaluation         \n");
        sb.append("================================================================================\n\n");

        sb.append(String.format("Candidate Name      : %s\n", candidateName));
        sb.append(String.format("Register Number     : %s\n", registerNo));
        sb.append(String.format("Department          : %s\n", department));
        sb.append(String.format("Assessment Timestamp: %s\n\n", ts));

        sb.append("--------------------------------------------------------------------------------\n");
        sb.append("1. COMPOSITE COGNITIVE QUOTIENT (CQ)\n");
        sb.append("--------------------------------------------------------------------------------\n");
        sb.append(String.format(Locale.US, "Composite CQ Score  : %5.1f / 100\n", compositeCq));
        sb.append(String.format("Normative Percentile: %dth Percentile (Gaussian benchmark mean=70, sd=12)\n", percentile));
        sb.append(String.format("Classification      : %s\n\n", tierLabel()));

        sb.append("--------------------------------------------------------------------------------\n");
        sb.append("2. DOMAIN-SPECIFIC RATINGS\n");
        sb.append("--------------------------------------------------------------------------------\n");
        for (Domain d : Domain.values()) {
            Double score = domainScores.get(d);
            double val = score != null ? score : 0.0;
            sb.append(String.format(Locale.US, "  - %-22s: %5.1f / 100  (Norm Percentile: %2d%% | Weight: %.0f%%)\n",
                    d.label(), val, Psychometrics.normScore(val), d.weight() * 100.0));
        }
        sb.append("\n");

        sb.append("--------------------------------------------------------------------------------\n");
        sb.append("3. FIVE-AXIS RADAR DIMENSIONS\n");
        sb.append("--------------------------------------------------------------------------------\n");
        for (Map.Entry<String, Double> entry : radarAxes.entrySet()) {
            sb.append(String.format(Locale.US, "  * %-20s: %5.1f / 100\n", entry.getKey(), entry.getValue()));
        }
        sb.append("\n");

        sb.append("--------------------------------------------------------------------------------\n");
        sb.append("4. GRANULAR PARADIGM PERFORMANCE METRICS\n");
        sb.append("--------------------------------------------------------------------------------\n");
        for (ParadigmResult pr : paradigmResults.values()) {
            sb.append(String.format(Locale.US, "▶ %s (%s) — Score: %.1f / 100\n",
                    pr.id().label(), pr.id().domain().label(), pr.score0to100()));
            for (Map.Entry<String, Object> m : pr.metrics().entrySet()) {
                sb.append(String.format("    - %-32s: %s\n", m.getKey(), m.getValue()));
            }
            sb.append("\n");
        }

        sb.append("================================================================================\n");
        sb.append("                 END OF PSYCHOMETRIC COGNITIVE REPORT                           \n");
        sb.append("================================================================================\n");

        return sb.toString();
    }
}
