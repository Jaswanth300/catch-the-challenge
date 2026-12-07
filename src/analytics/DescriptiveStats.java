package analytics;

import java.util.*;

/**
 * Robust descriptive and order statistics engine.
 * Computes sample moments, Type-7 quantiles (R default), and Tukey 1.5*IQR box statistics.
 */
public final class DescriptiveStats {

    private DescriptiveStats() {}

    public record BoxStats(
            double min,
            double q1,
            double median,
            double q3,
            double max,
            double mean,
            double iqr,
            double lowerWhisker,
            double upperWhisker,
            List<Double> outliers,
            int count
    ) {}

    public static double mean(List<? extends Number> values) {
        if (values == null || values.isEmpty()) return 0.0;
        double sum = 0.0;
        for (Number n : values) sum += n.doubleValue();
        return sum / values.size();
    }

    public static double variance(List<? extends Number> values) {
        if (values == null || values.size() < 2) return 0.0;
        double m = mean(values);
        double sumSq = 0.0;
        for (Number n : values) {
            double diff = n.doubleValue() - m;
            sumSq += diff * diff;
        }
        return sumSq / (values.size() - 1);
    }

    public static double sd(List<? extends Number> values) {
        return Math.sqrt(variance(values));
    }

    /**
     * Computes continuous Type-7 quantile (standard in R, NumPy, Excel).
     *
     * @param sortedValues Ascending-sorted numbers list.
     * @param q Probability between 0.0 and 1.0.
     */
    public static double quantile(List<Double> sortedValues, double q) {
        if (sortedValues == null || sortedValues.isEmpty()) return 0.0;
        int n = sortedValues.size();
        if (n == 1) return sortedValues.get(0);
        if (q <= 0.0) return sortedValues.get(0);
        if (q >= 1.0) return sortedValues.get(n - 1);

        double index = (n - 1) * q;
        int lo = (int) Math.floor(index);
        int hi = (int) Math.ceil(index);
        double fraction = index - lo;

        double vLo = sortedValues.get(lo);
        double vHi = sortedValues.get(hi);
        return vLo + fraction * (vHi - vLo);
    }

    /**
     * Generates five-number summary and Tukey box-plot statistics.
     */
    public static BoxStats boxStats(List<? extends Number> values) {
        if (values == null || values.isEmpty()) {
            return new BoxStats(0, 0, 0, 0, 0, 0, 0, 0, 0, Collections.emptyList(), 0);
        }

        List<Double> sorted = new ArrayList<>(values.size());
        for (Number n : values) sorted.add(n.doubleValue());
        Collections.sort(sorted);

        int n = sorted.size();
        double min = sorted.get(0);
        double max = sorted.get(n - 1);
        double m = mean(sorted);
        double q1 = quantile(sorted, 0.25);
        double median = quantile(sorted, 0.50);
        double q3 = quantile(sorted, 0.75);
        double iqr = q3 - q1;

        double lowerFence = q1 - 1.5 * iqr;
        double upperFence = q3 + 1.5 * iqr;

        double lowerWhisker = min;
        double upperWhisker = max;
        List<Double> outliers = new ArrayList<>();

        for (double v : sorted) {
            if (v < lowerFence || v > upperFence) {
                outliers.add(v);
            }
        }

        // Whiskers extend to most extreme data points within the 1.5*IQR fences
        for (double v : sorted) {
            if (v >= lowerFence) {
                lowerWhisker = v;
                break;
            }
        }
        for (int i = n - 1; i >= 0; i--) {
            double v = sorted.get(i);
            if (v <= upperFence) {
                upperWhisker = v;
                break;
            }
        }

        return new BoxStats(min, q1, median, q3, max, m, iqr, lowerWhisker, upperWhisker, outliers, n);
    }
}
