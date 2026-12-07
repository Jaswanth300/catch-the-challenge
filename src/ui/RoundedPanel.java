package ui;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

/**
 * Psychometrics Marina 3D rounded console panel.
 * Features deep naval surfaces, antialiased vector borders, and subtle top specular bevel.
 */
@SuppressWarnings({"serial", "this-escape"})
public class RoundedPanel extends JPanel {

    private static final long serialVersionUID = 1L;

    private int cornerRadius = 10;
    private Color bg = Theme.SURFACE;
    private Color border = Theme.BORDER;
    private boolean drawShadow = false;
    private boolean glowBorder = false;

    public RoundedPanel() {
        this(new BorderLayout());
    }

    public RoundedPanel(LayoutManager layout) {
        super(layout);
        setOpaque(false);
        setBorder(new EmptyBorder(12, 14, 12, 14));
    }

    public void setCornerRadius(int radius) {
        this.cornerRadius = radius;
        repaint();
    }

    public void setCardColors(Color background, Color border) {
        this.bg = background;
        this.border = border;
        repaint();
    }

    public void setDrawShadow(boolean drawShadow) {
        this.drawShadow = drawShadow;
        repaint();
    }

    public void setGlowBorder(boolean glow) {
        this.glowBorder = glow;
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        int w = getWidth();
        int h = getHeight();

        // 1. Drop shadow / Ambient depth
        if (drawShadow) {
            g2.setColor(new Color(0, 0, 0, 120));
            g2.fillRoundRect(1, 2, w - 2, h - 2, cornerRadius + 2, cornerRadius + 2);
        }

        // 2. Deep naval fill
        g2.setColor(bg);
        g2.fillRoundRect(0, 0, w - 1, h - 1, cornerRadius, cornerRadius);

        // 3. Top specular bevel highlight
        g2.setColor(new Color(255, 255, 255, 18));
        g2.drawLine(cornerRadius / 2, 1, w - cornerRadius / 2, 1);

        // 4. Border outline
        if (glowBorder) {
            g2.setColor(new Color(0, 242, 254, 80));
            g2.setStroke(new BasicStroke(2.0f));
            g2.drawRoundRect(0, 0, w - 1, h - 1, cornerRadius, cornerRadius);
        } else {
            g2.setColor(border);
            g2.setStroke(new BasicStroke(1.0f));
            g2.drawRoundRect(0, 0, w - 1, h - 1, cornerRadius, cornerRadius);
        }

        g2.dispose();
    }
}
