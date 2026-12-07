package ui;

import javax.swing.*;
import java.awt.*;

/**
 * Base root container surface.
 * Fills background with Theme.BG_VOID (#070B14) without calling super.paintComponent.
 * Eliminates background erase flicker on Linux tiling compositors (Wayland/Niri/X11).
 */
@SuppressWarnings({"serial", "this-escape"})
public class Surface extends JPanel {

    private static final long serialVersionUID = 1L;

    private Color fillColor = Theme.BG_VOID;

    public Surface() {
        super();
        setOpaque(false);
    }

    public Surface(LayoutManager layout) {
        super(layout);
        setOpaque(false);
    }

    public void setFillColor(Color color) {
        this.fillColor = color;
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setColor(fillColor);
        g2.fillRect(0, 0, getWidth(), getHeight());
        g2.dispose();
    }
}
