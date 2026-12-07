package mnc;

import core.AbstractParadigm;
import core.ParadigmId;
import core.ParadigmResult;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;

/**
 * Shared psychometric base class for MNC Interview & Aptitude paradigms.
 * Eliminates duplication across scoring, mean RT, and Inverse Efficiency Score (IES) calculations.
 */
public abstract class MncAptitudeParadigm extends AbstractParadigm {

    private final String primaryMetricLabel;

    protected MncAptitudeParadigm(ParadigmId id, String primaryMetricLabel) {
        super(id);
        this.primaryMetricLabel = primaryMetricLabel;
    }

    protected double meanRtMs() {
        List<Long> rts = correctTrialRtsNanos();
        if (rts.isEmpty()) return 0.0;
        long sum = 0L;
        for (long rt : rts) sum += rt;
        return (sum / (double) rts.size()) / 1_000_000.0;
    }

    @Override
    protected double scoreOf() {
        double acc = accuracy();
        double meanMs = meanRtMs();
        double speedBonus = (meanMs > 0) ? Math.max(0.0, Math.min(15.0, (5000.0 - meanMs) / 300.0)) : 0.0;
        return Math.max(0.0, Math.min(100.0, acc * 85.0 + speedBonus));
    }

    @Override
    public ParadigmResult summarize() {
        double acc = accuracy();
        double accPct = acc * 100.0;
        double meanMs = meanRtMs();
        double ies = meanMs / Math.max(0.1, acc);
        double score = scoreOf();

        LinkedHashMap<String, Object> metrics = new LinkedHashMap<>();
        metrics.put("Accuracy (%)", String.format(Locale.US, "%.1f%%", accPct));
        metrics.put("Mean RT (ms)", String.format(Locale.US, "%.0f", meanMs));
        metrics.put("IES (ms)", String.format(Locale.US, "%.0f", ies));
        metrics.put(primaryMetricLabel, String.format(Locale.US, "%.1f", score));
        return new ParadigmResult(id, score, metrics, groupLatenciesByCondition(), records());
    }
}
