package analytics;

import core.Domain;

import java.util.Map;

/**
 * Psychometric and mathematical functions for cognitive testing.
 * Implements Cowan's K, Signal Detection Theory (SDT), Wagenmakers' EZ-Diffusion Model,
 * Acklam's probit algorithm, and Abramowitz-Stegun error function approximation.
 */
public final class Psychometrics {

    private static final double SQRT_2 = Math.sqrt(2.0);

    private Psychometrics() {}

    /**
     * Cowan's K working memory capacity formula:
     * K = SetSize * (HitRate - FalseAlarmRate)
     */
    public static double cowanK(int setSize, double hitRate, double falseAlarmRate) {
        return Math.max(0.0, setSize * (hitRate - falseAlarmRate));
    }

    /**
     * Abramowitz-Stegun formula 7.1.26 approximation of erf(z).
     * Maximum absolute error < 1.5e-7.
     */
    public static double erf(double z) {
        if (z == 0.0) return 0.0;
        double sign = z < 0.0 ? -1.0 : 1.0;
        double absZ = Math.abs(z);

        double p = 0.3275911;
        double a1 = 0.254829592;
        double a2 = -0.284496736;
        double a3 = 1.421413741;
        double a4 = -1.453152027;
        double a5 = 1.061405429;

        double t = 1.0 / (1.0 + p * absZ);
        double poly = ((((a5 * t + a4) * t + a3) * t + a2) * t + a1) * t;
        double y = 1.0 - poly * Math.exp(-absZ * absZ);

        return sign * y;
    }

    /**
     * Cumulative distribution function of the standard normal distribution N(0, 1).
     * Φ(z) = 0.5 * (1 + erf(z / sqrt(2)))
     */
    public static double normalCdf(double z) {
        return 0.5 * (1.0 + erf(z / SQRT_2));
    }

    /**
     * Peter John Acklam algorithm for inverse normal CDF (probit).
     * Precision: relative error < 1.15e-9 across full (0, 1) domain.
     */
    public static double probit(double p) {
        if (p <= 0.0) return -8.0;
        if (p >= 1.0) return 8.0;

        // Coefficients in rational approximations
        final double a1 = -3.969683028665376e+01;
        final double a2 =  2.209460984245205e+02;
        final double a3 = -2.759285104469687e+02;
        final double a4 =  1.383577518672690e+02;
        final double a5 = -3.066479806614716e+01;
        final double a6 =  2.506628277459239e+00;

        final double b1 = -5.447609879822406e+01;
        final double b2 =  1.615858368580409e+02;
        final double b3 = -1.556989798598866e+02;
        final double b4 =  6.680131188771972e+01;
        final double b5 = -1.328068155288572e+01;

        final double c1 = -7.784894002430293e-03;
        final double c2 = -3.223964580411365e-01;
        final double c3 = -2.400758277161838e+00;
        final double c4 = -2.549732539343734e+00;
        final double c5 =  4.374664141464968e+00;
        final double c6 =  2.938163982698783e+00;

        final double d1 =  7.784695709041462e-03;
        final double d2 =  3.224671290700398e-01;
        final double d3 =  2.445134137142996e+00;
        final double d4 =  3.754408661907416e+00;

        final double pLow = 0.02425;
        final double pHigh = 1.0 - pLow;

        double q, r;
        if (p < pLow) {
            // Rational approximation for lower region
            q = Math.sqrt(-2.0 * Math.log(p));
            return (((((c1 * q + c2) * q + c3) * q + c4) * q + c5) * q + c6) /
                    ((((d1 * q + d2) * q + d3) * q + d4) * q + 1.0);
        } else if (p <= pHigh) {
            // Rational approximation for central region
            q = p - 0.5;
            r = q * q;
            return (((((a1 * r + a2) * r + a3) * r + a4) * r + a5) * r + a6) * q /
                    (((((b1 * r + b2) * r + b3) * r + b4) * r + b5) * r + 1.0);
        } else {
            // Rational approximation for upper region
            q = Math.sqrt(-2.0 * Math.log(1.0 - p));
            return -(((((c1 * q + c2) * q + c3) * q + c4) * q + c5) * q + c6) /
                    ((((d1 * q + d2) * q + d3) * q + d4) * q + 1.0);
        }
    }

    public record SdtResult(double dPrime, double criterion, double beta) {}

    /**
     * Computes Signal Detection Theory indices with log-linear edge corrections.
     * d' = Z(H) - Z(FA)
     * c = -0.5 * (Z(H) + Z(FA))
     * beta = exp(c * d')
     */
    public static SdtResult sdt(int hits, int misses, int falseAlarms, int correctRejections) {
        // Log-linear correction (Hautus, 1995) to prevent infinite probit scores on ceiling/floor
        double hRate = (hits + 0.5) / (hits + misses + 1.0);
        double faRate = (falseAlarms + 0.5) / (falseAlarms + correctRejections + 1.0);

        double zH = probit(hRate);
        double zFa = probit(faRate);

        double dPrime = zH - zFa;
        double criterion = -0.5 * (zH + zFa);
        double beta = Math.exp(criterion * dPrime);

        return new SdtResult(dPrime, criterion, beta);
    }

    public record EzDiffusionResult(double driftV, double boundaryA, double nonDecisionTimeTer) {}

    /**
     * Wagenmakers (2007) EZ-Diffusion Model for decision latency deconstruction.
     *
     * @param pc Proportion of correct responses (accuracy).
     * @param vrt Variance of correct response times (in seconds squared).
     * @param mrt Mean of correct response times (in seconds).
     * @param s Diffusion scaling parameter (standard 0.1).
     */
    public static EzDiffusionResult ezDiffusion(double pc, double vrt, double mrt, double s) {
        // Edge corrections for Pc
        if (pc >= 1.0) pc = 0.99;
        if (pc <= 0.5) pc = 0.51;
        if (vrt <= 1e-6) vrt = 0.01;

        double logitPc = Math.log(pc / (1.0 - pc));
        double pcSq = pc * pc;
        double num = logitPc * (logitPc * pcSq - logitPc * pc + pc - 0.5);
        double x = num / vrt;
        if (x <= 0) x = 1e-4;

        double v = Math.signum(pc - 0.5) * s * Math.pow(x, 0.25);
        if (Math.abs(v) < 1e-6) v = 1e-6;

        double a = (s * s * logitPc) / v;
        if (a <= 0) a = 0.05;

        double y = (-v * a) / (s * s);
        double expY = Math.exp(y);
        double mdt;
        if (Math.abs(expY - 1.0) < 1e-6) {
            mdt = a * a / (2.0 * s * s);
        } else {
            mdt = (a / (2.0 * v)) * ((1.0 - expY) / (1.0 + expY));
        }

        double ter = Math.max(0.1, mrt - mdt);
        return new EzDiffusionResult(v, a, ter);
    }

    /**
     * Calculates norm-referenced percentile rank (1-99) against Gaussian mean=70.0, sd=12.0.
     */
    public static int normScore(double score) {
        double z = (score - 70.0) / 12.0;
        int p = (int) Math.round(100.0 * normalCdf(z));
        return Math.max(1, Math.min(99, p));
    }

    /**
     * Computes composite Cognitive Quotient (CQ), dynamically renormalizing weights
     * across administered domains.
     */
    public static double compositeCq(Map<Domain, Double> domainScores) {
        if (domainScores == null || domainScores.isEmpty()) return 0.0;

        double weightedSum = 0.0;
        double weightTotal = 0.0;

        for (Map.Entry<Domain, Double> entry : domainScores.entrySet()) {
            if (entry.getValue() != null && !Double.isNaN(entry.getValue())) {
                double w = entry.getKey().weight();
                weightedSum += w * entry.getValue();
                weightTotal += w;
            }
        }

        return weightTotal == 0.0 ? 0.0 : (weightedSum / weightTotal);
    }
}
