package analytics;

import ui.Theme;

import javax.swing.*;
import java.awt.*;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Psychometrics Marina 3D Holographic Radar Profile.
 * Features 10 concentric naval decile rings, dashed normative baseline at 70,
 * luminous cyan holographic polygon fill (#00F2FE), and antialiased vertex callouts.
 * Avoids calling super.paintComponent to eliminate Linux tiling WM flicker.
 */
@SuppressWarnings({"serial", "this-escape"})
public class RadarChart extends JComponent {

    private static final long serialVersionUID = 1L;

    private static final Color BG_COLOR       = Theme.SURFACE_WELL;
    private static final Color RING_COLOR     = new Color(26, 48, 90);        // #1A305A
    private static final Color SPOKE_COLOR    = new Color(36, 64, 118);       // #244076
    private static final Color REF_LINE_COLOR = new Color(245, 158, 11, 200); // Amber 500
    private static final Color POLY_FILL      = new Color(0, 242, 254, 40);   // Glowing Cyan Aura
    private static final Color POLY_STROKE    = Theme.CYAN_BRIGHT;            // #00F2FE
    private static final Color TEXT_COLOR     = Theme.TEXT_IVORY;             // #F0F6FC
    private static final Color MUTED_TEXT     = Theme.TEXT_MUTED;             // #8B949E

    private final Map<String, Double> data = new LinkedHashMap<>();

    public RadarChart() {
        setPreferredSize(new Dimension(380, 380));
    }

    public void setData(Map<String, Double> newScores) {
        data.clear();
        if (newScores != null) {
            data.putAll(newScores);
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
        g2.setColor(BG_COLOR);
        g2.fillRect(0, 0, w, h);

        if (data.isEmpty()) {
            g2.setColor(MUTED_TEXT);
            g2.setFont(Theme.FONT_BODY);
            String msg = "NO VOLUMETRIC TELEMETRY DATA";
            FontMetrics fm = g2.getFontMetrics();
            g2.drawString(msg, (w - fm.stringWidth(msg)) / 2, h / 2);
            g2.dispose();
            return;
        }

        int cx = w / 2;
        int cy = h / 2;
        int radius = Math.min(cx, cy) - 52;
        if (radius <= 10) {
            g2.dispose();
            return;
        }

        int n = data.size();
        double angleStep = (2.0 * Math.PI) / n;

        // 1. Draw 10 concentric decile rings (10% to 100%)
        g2.setStroke(new BasicStroke(1.0f));
        for (int r = 1; r <= 10; r++) {
            double fraction = r / 10.0;
            int ringRadius = (int) (radius * fraction);
            Polygon ring = new Polygon();
            for (int i = 0; i < n; i++) {
                double angle = i * angleStep - Math.PI / 2.0;
                int x = cx + (int) (ringRadius * Math.cos(angle));
                int y = cy + (int) (ringRadius * Math.sin(angle));
                ring.addPoint(x, y);
            }
            g2.setColor(RING_COLOR);
            g2.drawPolygon(ring);
        }

        // 2. Draw dashed reference baseline polygon at 70 (Standard Population Mean)
        float[] dashPattern = {4.0f, 4.0f};
        g2.setStroke(new BasicStroke(1.2f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10.0f, dashPattern, 0.0f));
        g2.setColor(REF_LINE_COLOR);
        Polygon baselinePoly = new Polygon();
        double baseFraction = 0.70;
        int baseRadius = (int) (radius * baseFraction);
        for (int i = 0; i < n; i++) {
            double angle = i * angleStep - Math.PI / 2.0;
            int x = cx + (int) (baseRadius * Math.cos(angle));
            int y = cy + (int) (baseRadius * Math.sin(angle));
            baselinePoly.addPoint(x, y);
        }
        g2.drawPolygon(baselinePoly);

        // 3. Draw radial spokes and axis labels
        g2.setStroke(new BasicStroke(1.0f));
        g2.setFont(Theme.FONT_MONO_XS);
        FontMetrics fm = g2.getFontMetrics();

        int axisIdx = 0;
        Polygon candidatePoly = new Polygon();
        int[] candX = new int[n];
        int[] candY = new int[n];
        double[] scores = new double[n];

        for (Map.Entry<String, Double> entry : data.entrySet()) {
            double angle = axisIdx * angleStep - Math.PI / 2.0;
            int ex = cx + (int) (radius * Math.cos(angle));
            int ey = cy + (int) (radius * Math.sin(angle));

            // Spoke
            g2.setColor(SPOKE_COLOR);
            g2.drawLine(cx, cy, ex, ey);

            // Label
            String label = entry.getKey().toUpperCase();
            int lx = cx + (int) ((radius + 24) * Math.cos(angle));
            int ly = cy + (int) ((radius + 24) * Math.sin(angle));
            int strW = fm.stringWidth(label);
            g2.setColor(TEXT_COLOR);
            g2.drawString(label, lx - (strW / 2), ly + (fm.getAscent() / 2) - 2);

            // Candidate point
            double score = Math.max(0.0, Math.min(100.0, entry.getValue()));
            scores[axisIdx] = score;
            double scoreFrac = score / 100.0;
            int px = cx + (int) (radius * scoreFrac * Math.cos(angle));
            int py = cy + (int) (radius * scoreFrac * Math.sin(angle));
            candX[axisIdx] = px;
            candY[axisIdx] = py;
            candidatePoly.addPoint(px, py);

            axisIdx++;
        }

        // 4. Fill candidate holographic radar polygon
        g2.setColor(POLY_FILL);
        g2.fillPolygon(candidatePoly);

        // 5. Draw candidate outline stroke
        g2.setStroke(new BasicStroke(2.2f));
        g2.setColor(POLY_STROKE);
        g2.drawPolygon(candidatePoly);

        // 6. Draw vertex points and value labels
        g2.setFont(Theme.FONT_MONO_XS);
        for (int i = 0; i < n; i++) {
            g2.setColor(Color.WHITE);
            g2.fillOval(candX[i] - 4, candY[i] - 4, 8, 8);
            g2.setColor(POLY_STROKE);
            g2.drawOval(candX[i] - 4, candY[i] - 4, 8, 8);

            // Score tag
            String valStr = String.format("%.0f", scores[i]);
            g2.setColor(POLY_STROKE);
            g2.drawString(valStr, candX[i] + 6, candY[i] - 4);
        }

        g2.dispose();
    }
}
