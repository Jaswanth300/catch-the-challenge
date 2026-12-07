package analytics;

import ui.Theme;

import javax.swing.*;
import java.awt.*;
import java.util.*;
import java.util.List;

/**
 * Psychometrics Marina 3D Tukey Box-and-Whisker Plot for latency condition comparisons.
 * Displays Q1-Q3 interquartile boxes, median horizontal bars, mean diamonds,
 * whiskers extending to 1.5*IQR fences, individual outlier circles, and sample count tags.
 * Overrides paintComponent without super.paintComponent() for tiling WM compatibility.
 */
@SuppressWarnings({"serial", "this-escape"})
public class BoxWhiskerChart extends JComponent {

    private static final long serialVersionUID = 1L;

    private static final Color BG_COLOR       = Theme.SURFACE_WELL;
    private static final Color BOX_FILL       = new Color(16, 28, 54);
    private static final Color BOX_BORDER     = Theme.CYAN_BRIGHT;
    private static final Color MEDIAN_COLOR   = Theme.CYAN_CORE;
    private static final Color MEAN_COLOR     = Theme.SUCCESS;
    private static final Color WHISKER_COLOR  = Theme.BORDER_STRONG;
    private static final Color OUTLIER_COLOR  = Theme.DANGER;
    private static final Color TEXT_COLOR     = Theme.TEXT_IVORY;
    private static final Color GRID_COLOR     = new Color(20, 36, 70);

    private final Map<String, List<Long>> latencyGroups = new LinkedHashMap<>();

    public BoxWhiskerChart() {
        setPreferredSize(new Dimension(500, 320));
    }

    public void setLatencyGroups(Map<String, List<Long>> groups) {
        latencyGroups.clear();
        if (groups != null) {
            latencyGroups.putAll(groups);
        }
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        int w = getWidth();
        int h = getHeight();

        // 1. Explicit background fill
        g2.setColor(BG_COLOR);
        g2.fillRect(0, 0, w, h);

        if (latencyGroups.isEmpty()) {
            g2.setColor(TEXT_COLOR);
            g2.setFont(Theme.FONT_BODY);
            String msg = "SELECT A PROTOCOL TO VIEW REACTION TIME DISTRIBUTIONS";
            FontMetrics fm = g2.getFontMetrics();
            g2.drawString(msg, (w - fm.stringWidth(msg)) / 2, h / 2);
            g2.dispose();
            return;
        }

        int paddingLeft = 65;
        int paddingRight = 30;
        int paddingTop = 30;
        int paddingBottom = 45;

        int plotW = w - paddingLeft - paddingRight;
        int plotH = h - paddingTop - paddingBottom;
        if (plotW <= 20 || plotH <= 20) {
            g2.dispose();
            return;
        }

        // Calculate global min and max (in milliseconds)
        double globalMin = Double.MAX_VALUE;
        double globalMax = Double.MIN_VALUE;
        Map<String, DescriptiveStats.BoxStats> statsMap = new LinkedHashMap<>();

        for (Map.Entry<String, List<Long>> entry : latencyGroups.entrySet()) {
            List<Double> msList = new ArrayList<>();
            for (Long nanos : entry.getValue()) {
                msList.add(nanos / 1_000_000.0);
            }
            DescriptiveStats.BoxStats bs = DescriptiveStats.boxStats(msList);
            statsMap.put(entry.getKey(), bs);

            if (bs.count() > 0) {
                globalMin = Math.min(globalMin, bs.min());
                globalMax = Math.max(globalMax, bs.max());
            }
        }

        if (globalMin >= globalMax) {
            globalMin = Math.max(0, globalMin - 100);
            globalMax = globalMax + 200;
        }

        // Round bounds to neat intervals
        double yMin = Math.floor(globalMin / 100.0) * 100.0;
        double yMax = Math.ceil(globalMax / 100.0) * 100.0;
        if (yMax <= yMin) yMax = yMin + 500.0;

        // Draw Y axis grid and labels
        g2.setFont(Theme.FONT_MONO_XS);
        FontMetrics fm = g2.getFontMetrics();
        int yTicks = 5;
        for (int i = 0; i <= yTicks; i++) {
            double val = yMin + (yMax - yMin) * (i / (double) yTicks);
            int y = paddingTop + plotH - (int) (((val - yMin) / (yMax - yMin)) * plotH);

            g2.setColor(GRID_COLOR);
            g2.drawLine(paddingLeft, y, paddingLeft + plotW, y);

            g2.setColor(Theme.TEXT_MUTED);
            String label = String.format("%.0f ms", val);
            g2.drawString(label, paddingLeft - fm.stringWidth(label) - 8, y + 4);
        }

        // Draw Axis lines
        g2.setColor(Theme.BORDER);
        g2.drawLine(paddingLeft, paddingTop, paddingLeft, paddingTop + plotH);
        g2.drawLine(paddingLeft, paddingTop + plotH, paddingLeft + plotW, paddingTop + plotH);

        // Draw Box Plots for each group
        int numGroups = statsMap.size();
        int slotW = plotW / Math.max(1, numGroups);
        int boxW = Math.min(65, (int) (slotW * 0.55));
        int groupIdx = 0;

        for (Map.Entry<String, DescriptiveStats.BoxStats> entry : statsMap.entrySet()) {
            String name = entry.getKey();
            DescriptiveStats.BoxStats bs = entry.getValue();
            int centerX = paddingLeft + groupIdx * slotW + slotW / 2;

            if (bs.count() == 0) {
                groupIdx++;
                continue;
            }

            int yQ1 = yToPixel(bs.q1(), yMin, yMax, paddingTop, plotH);
            int yQ3 = yToPixel(bs.q3(), yMin, yMax, paddingTop, plotH);
            int yMedian = yToPixel(bs.median(), yMin, yMax, paddingTop, plotH);
            int yMean = yToPixel(bs.mean(), yMin, yMax, paddingTop, plotH);
            int yLowWhisker = yToPixel(bs.lowerWhisker(), yMin, yMax, paddingTop, plotH);
            int yHighWhisker = yToPixel(bs.upperWhisker(), yMin, yMax, paddingTop, plotH);

            // 1. Vertical Whisker Line
            g2.setStroke(new BasicStroke(1.2f));
            g2.setColor(WHISKER_COLOR);
            g2.drawLine(centerX, yHighWhisker, centerX, yQ3);
            g2.drawLine(centerX, yLowWhisker, centerX, yQ1);

            // Whisker end caps
            int capW = boxW / 3;
            g2.drawLine(centerX - capW, yHighWhisker, centerX + capW, yHighWhisker);
            g2.drawLine(centerX - capW, yLowWhisker, centerX + capW, yLowWhisker);

            // 2. Q1-Q3 Box Fill and Outline
            int boxX = centerX - boxW / 2;
            int boxTop = Math.min(yQ1, yQ3);
            int boxHeight = Math.max(2, Math.abs(yQ1 - yQ3));

            g2.setColor(BOX_FILL);
            g2.fillRoundRect(boxX, boxTop, boxW, boxHeight, 6, 6);
            g2.setColor(BOX_BORDER);
            g2.drawRoundRect(boxX, boxTop, boxW, boxHeight, 6, 6);

            // 3. Median Line
            g2.setStroke(new BasicStroke(2.0f));
            g2.setColor(MEDIAN_COLOR);
            g2.drawLine(boxX + 2, yMedian, boxX + boxW - 2, yMedian);

            // 4. Mean Diamond
            g2.setColor(MEAN_COLOR);
            int[] dx = {centerX, centerX + 4, centerX, centerX - 4};
            int[] dy = {yMean - 4, yMean, yMean + 4, yMean};
            g2.fillPolygon(dx, dy, 4);

            // 5. Outlier circles
            g2.setColor(OUTLIER_COLOR);
            for (double out : bs.outliers()) {
                int yOut = yToPixel(out, yMin, yMax, paddingTop, plotH);
                g2.drawOval(centerX - 3, yOut - 3, 6, 6);
            }

            // 6. X-axis group name and sample count label
            g2.setFont(Theme.FONT_MONO_XS);
            FontMetrics fmb = g2.getFontMetrics();
            int nameW = fmb.stringWidth(name);
            g2.setColor(TEXT_COLOR);
            g2.drawString(name, centerX - nameW / 2, paddingTop + plotH + 16);

            String subLabel = String.format("n=%d (med: %.0f)", bs.count(), bs.median());
            int subW = g2.getFontMetrics().stringWidth(subLabel);
            g2.setColor(Theme.TEXT_MUTED);
            g2.drawString(subLabel, centerX - subW / 2, paddingTop + plotH + 30);

            groupIdx++;
        }

        g2.dispose();
    }

    private int yToPixel(double val, double yMin, double yMax, int paddingTop, int plotH) {
        double ratio = (val - yMin) / (yMax - yMin);
        ratio = Math.max(0.0, Math.min(1.0, ratio));
        return paddingTop + plotH - (int) (ratio * plotH);
    }
}
