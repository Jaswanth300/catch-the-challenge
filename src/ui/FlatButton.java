package ui;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

/**
 * Psychometrics Marina 3D interactive console button.
 * Renders antialiased rounded geometry, top specular bevel,
 * high-contrast cyan glow or deep naval styling with ivory typography.
 */
@SuppressWarnings({"serial", "this-escape"})
public class FlatButton extends JButton {

    private static final long serialVersionUID = 1L;

    private Color normalBg;
    private Color hoverBg;
    private Color pressedBg;
    private Color normalFg;
    private Color borderColor;
    private boolean isHovered = false;
    private boolean isPressed = false;
    private int cornerRadius = 7;

    public FlatButton(String text, Color background, Color foreground) {
        super(text);
        this.normalBg = background;
        this.normalFg = foreground;
        this.hoverBg = calculateLighter(background, 20);
        this.pressedBg = calculateDarker(background, 20);
        this.borderColor = Theme.BORDER_STRONG;

        setFont(Theme.FONT_BODY_BOLD);
        setForeground(foreground);
        setFocusPainted(false);
        setContentAreaFilled(false);
        setBorderPainted(false);
        setOpaque(false);
        setCursor(new Cursor(Cursor.HAND_CURSOR));
        setBorder(new EmptyBorder(7, 14, 7, 14));

        addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                if (isEnabled()) {
                    isHovered = true;
                    repaint();
                }
            }

            @Override
            public void mouseExited(MouseEvent e) {
                isHovered = false;
                repaint();
            }

            @Override
            public void mousePressed(MouseEvent e) {
                if (isEnabled()) {
                    isPressed = true;
                    repaint();
                }
            }

            @Override
            public void mouseReleased(MouseEvent e) {
                isPressed = false;
                repaint();
            }
        });
    }

    public static FlatButton primary(String text) {
        FlatButton b = new FlatButton(text, Theme.CYAN_CORE, Theme.BG_VOID);
        b.hoverBg = Theme.CYAN_BRIGHT;
        b.pressedBg = Theme.CYAN_SHADOW;
        b.borderColor = Theme.CYAN_BRIGHT;
        return b;
    }

    public static FlatButton secondary(String text) {
        FlatButton b = new FlatButton(text, Theme.SURFACE, Theme.TEXT_MAIN);
        b.hoverBg = Theme.SURFACE_HOVER;
        b.pressedBg = Theme.SURFACE_WELL;
        b.borderColor = Theme.BORDER_STRONG;
        return b;
    }

    public static FlatButton cyanOutline(String text) {
        FlatButton b = new FlatButton(text, Theme.SURFACE_WELL, Theme.CYAN_BRIGHT);
        b.hoverBg = Theme.SURFACE;
        b.pressedBg = Theme.BG_VOID;
        b.borderColor = Theme.CYAN_CORE;
        return b;
    }

    public static FlatButton success(String text) {
        FlatButton b = new FlatButton(text, new Color(16, 185, 129), Theme.BG_VOID);
        b.hoverBg = new Color(52, 211, 153);
        b.pressedBg = new Color(5, 150, 105);
        b.borderColor = new Color(52, 211, 153);
        return b;
    }

    public static FlatButton danger(String text) {
        FlatButton b = new FlatButton(text, new Color(38, 14, 20), Theme.DANGER);
        b.hoverBg = new Color(56, 18, 28);
        b.pressedBg = new Color(28, 10, 14);
        b.borderColor = new Color(120, 28, 38);
        return b;
    }

    public void setCornerRadius(int radius) {
        this.cornerRadius = radius;
        repaint();
    }

    public void setButtonColors(Color background, Color foreground) {
        this.normalBg = background;
        this.normalFg = foreground;
        this.hoverBg = calculateLighter(background, 20);
        this.pressedBg = calculateDarker(background, 20);
        this.borderColor = Theme.BORDER_STRONG;
        setForeground(foreground);
        repaint();
    }

    private Color calculateLighter(Color c, int amount) {
        return new Color(
                Math.min(255, c.getRed() + amount),
                Math.min(255, c.getGreen() + amount),
                Math.min(255, c.getBlue() + amount)
        );
    }

    private Color calculateDarker(Color c, int amount) {
        return new Color(
                Math.max(0, c.getRed() - amount),
                Math.max(0, c.getGreen() - amount),
                Math.max(0, c.getBlue() - amount)
        );
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        int w = getWidth();
        int h = getHeight();

        Color bg;
        Color fg;
        Color border;

        if (!isEnabled()) {
            bg = new Color(16, 24, 44);
            fg = Theme.TEXT_SUBTLE;
            border = Theme.BORDER;
        } else if (isPressed) {
            bg = pressedBg;
            fg = normalFg;
            border = borderColor;
        } else if (isHovered) {
            bg = hoverBg;
            fg = normalFg;
            border = borderColor.brighter();
        } else {
            bg = normalBg;
            fg = normalFg;
            border = borderColor;
        }

        // 1. Fill button shape
        g2.setColor(bg);
        g2.fillRoundRect(0, 0, w - 1, h - 1, cornerRadius, cornerRadius);

        // 2. Subtle top specular bevel line
        g2.setColor(new Color(255, 255, 255, 22));
        g2.drawLine(cornerRadius / 2, 1, w - cornerRadius / 2, 1);

        // 3. Border
        g2.setColor(border);
        g2.setStroke(new BasicStroke(1.0f));
        g2.drawRoundRect(0, 0, w - 1, h - 1, cornerRadius, cornerRadius);

        // 4. Text
        g2.setColor(fg);
        FontMetrics fm = g2.getFontMetrics();
        int textX = (w - fm.stringWidth(getText())) / 2;
        int textY = (h + fm.getAscent() - fm.getDescent()) / 2;
        g2.drawString(getText(), textX, textY);

        g2.dispose();
    }
}
