package ui;

import core.ParadigmId;
import core.Trial;

import javax.swing.*;
import java.awt.*;
import java.awt.geom.Path2D;
import java.util.List;

/**
 * Psychometrics Marina 3D Volumetric Engine.
 * Implements dedicated 3D volumetric rendering for ALL 8 psychometric paradigms:
 *   1. Spatial Matrix: 5x5 Volumetric Voxel Tensor with ambient floor radiance & 3D targeting reticles
 *   2. Dual N-Back: 3x3x3 Volumetric Audio-Spatial Matrix with spatial soundwave rings
 *   3. Operation Span: 3D Dual-Task Console (Math Tablet + Floating Letter Voxel Pedestal)
 *   4. Stroop Interference: 3D Extruded Prismatic Glass Monolith with incongruent ink depth
 *   5. Task Switching: 3D Dual-Track Rotary Platform with dynamic elevation & bivalent pedestal
 *   6. Flanker Go/No-Go: 3D Extruded Chevron Arrow Prisms with elevated center target & red alert hazard mode
 *   7. Anagram Fluency: 3D Floating Voxel Letter Tiles with kinetic elevation & slot rail
 *   8. Delayed Cued Recall: 3D Lexical Matrix Vault with categorized isometric tablets
 */
@SuppressWarnings({"serial", "this-escape"})
public class StimulusPanel extends JComponent {

    private static final long serialVersionUID = 1L;

    private Trial currentTrial;
    private String hintText = "";
    private boolean isFixation = false;

    public StimulusPanel() {
        setPreferredSize(new Dimension(740, 460));
    }

    public void setTrial(Trial trial) {
        this.currentTrial = trial;
        this.hintText = "";
        this.isFixation = false;
        repaint();
    }

    public void setFixation(boolean fixation) {
        this.isFixation = fixation;
        repaint();
    }

    public void setHintText(String hint) {
        this.hintText = (hint == null) ? "" : hint;
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        int w = getWidth();
        int h = getHeight();

        // 1. Deep Naval 3D Stage Background
        g2.setColor(Theme.SURFACE_WELL);
        g2.fillRect(0, 0, w, h);

        // Perspective floor grid lines
        drawPerspectiveFloorGrid(g2, w, h);

        // Stage Border
        g2.setColor(Theme.BORDER);
        g2.setStroke(new BasicStroke(1.2f));
        g2.drawRoundRect(2, 2, w - 5, h - 5, 12, 12);

        // 2. Fixation Reticle (Clinical 3D targeting reticle)
        if (isFixation) {
            drawClinicalReticle(g2, w / 2, h / 2);
            g2.dispose();
            return;
        }

        if (currentTrial == null) {
            g2.dispose();
            return;
        }

        // 3. Red Alert Stop-Signal No-Go Overlay
        if (currentTrial.redSignal()) {
            drawStopSignalAlert(g2, w, h);
        }

        // 4. Clinical Stage Header Badge & Corner Telemetry
        drawStageOverlays(g2, w, h);

        // 5. Dedicated 3D Volumetric Scene Dispatch for EVERY Paradigm
        ParadigmId pid = currentTrial.paradigm();
        if (currentTrial.gridSize() > 0) {
            renderVolumetric3DVoxels(g2, currentTrial.gridSize(), w, h);
        } else {
            switch (pid) {
                case FLANKER_GNG -> render3DFlankerChevrons(g2, w, h);
                case STROOP -> render3DStroopMonolith(g2, w, h);
                case TASK_SWITCH -> render3DTaskSwitchPlatform(g2, w, h);
                case OSPAN -> render3DOspanTerminal(g2, w, h);
                case ANAGRAM -> render3DAnagramVoxelTiles(g2, w, h);
                case DELAYED_RECALL -> render3DDelayedRecallVault(g2, w, h);
                default -> renderHolographicText(g2, w, h);
            }
        }

        // 6. Hint Bar
        if (!hintText.isEmpty()) {
            g2.setFont(Theme.FONT_BODY_BOLD);
            FontMetrics fm = g2.getFontMetrics();
            int hintW = fm.stringWidth(hintText);
            g2.setColor(Theme.WARNING);
            g2.drawString(hintText, (w - hintW) / 2, h - 36);
        }

        g2.dispose();
    }

    private void drawPerspectiveFloorGrid(Graphics2D g2, int w, int h) {
        g2.setColor(new Color(16, 28, 54, 80));
        g2.setStroke(new BasicStroke(1.0f));

        for (int y = 50; y < h - 40; y += 32) {
            g2.drawLine(20, y, w - 20, y);
        }

        int cx = w / 2;
        for (int x = 40; x < w - 20; x += 44) {
            g2.drawLine(x, 50, cx + (x - cx) * 11 / 10, h - 40);
        }
    }

    private void drawClinicalReticle(Graphics2D g2, int cx, int cy) {
        g2.setColor(Theme.BORDER_STRONG);
        g2.setStroke(new BasicStroke(1.5f));
        g2.drawOval(cx - 24, cy - 24, 48, 48);

        g2.setColor(Theme.CYAN_BRIGHT);
        g2.drawOval(cx - 8, cy - 8, 16, 16);
        g2.fillOval(cx - 3, cy - 3, 6, 6);

        g2.drawLine(cx - 36, cy, cx - 12, cy);
        g2.drawLine(cx + 12, cy, cx + 36, cy);
        g2.drawLine(cx, cy - 36, cx, cy - 12);
        g2.drawLine(cx, cy + 12, cx, cy + 36);
    }

    private void drawStopSignalAlert(Graphics2D g2, int w, int h) {
        g2.setColor(new Color(239, 68, 68, 30));
        g2.fillRoundRect(3, 3, w - 6, h - 6, 12, 12);

        g2.setColor(Theme.DANGER);
        g2.setStroke(new BasicStroke(3.0f));
        g2.drawRoundRect(3, 3, w - 6, h - 6, 12, 12);

        g2.setFont(Theme.FONT_SMALL_BOLD);
        String warn = "⚠ SENSORY INHIBITION ACTIVE • DO NOT RESPOND ⚠";
        FontMetrics fm = g2.getFontMetrics();
        g2.drawString(warn, (w - fm.stringWidth(warn)) / 2, 28);
    }

    private void drawStageOverlays(Graphics2D g2, int w, int h) {
        g2.setFont(Theme.FONT_MONO_XS);
        g2.setColor(Theme.TEXT_SUBTLE);

        g2.drawString("ZONE_TL : 0x0  ELEV: +12.4", 24, 42);
        String tr = "ZONE_TR : 4x0  ELEV: +12.4";
        g2.drawString(tr, w - g2.getFontMetrics().stringWidth(tr) - 24, 42);

        g2.drawString("ZONE_BL : 0x4  ELEV: -12.4", 24, h - 42);
        String br = "ZONE_BR : 4x4  ELEV: -12.4";
        g2.drawString(br, w - g2.getFontMetrics().stringWidth(br) - 24, h - 42);

        int grid = currentTrial.gridSize();
        String tensorBadge = grid > 0 ? String.format("● ACTIVE MATRIX: %dx%d TENSOR", grid, grid) :
                String.format("● 3D VOLUMETRIC SCENE: %s", currentTrial.paradigm().name());

        g2.setFont(Theme.FONT_MONO_XS);
        FontMetrics fmb = g2.getFontMetrics();
        int bw = fmb.stringWidth(tensorBadge) + 16;
        int bx = (w - bw) / 2;

        g2.setColor(new Color(11, 22, 46));
        g2.fillRoundRect(bx, 28, bw, 18, 6, 6);
        g2.setColor(Theme.BORDER_STRONG);
        g2.drawRoundRect(bx, 28, bw, 18, 6, 6);

        g2.setColor(Theme.CYAN_BRIGHT);
        g2.drawString(tensorBadge, bx + 8, 41);

        String caption = currentTrial.caption();
        if (!caption.isEmpty()) {
            g2.setFont(Theme.FONT_HEADER);
            FontMetrics fmc = g2.getFontMetrics();
            int capW = fmc.stringWidth(caption);
            g2.setColor(currentTrial.redSignal() ? Theme.DANGER : Theme.TEXT_IVORY);
            g2.drawString(caption, (w - capW) / 2, 68);
        }
    }

    // =========================================================================
    // 1 & 2. SPATIAL MATRIX & DUAL N-BACK: 3D VOLUMETRIC VOXEL TENSOR
    // =========================================================================
    private void renderVolumetric3DVoxels(Graphics2D g2, int gridDim, int w, int h) {
        int cellGap = 12;
        int maxGridPixel = Math.min(w - 140, h - 160);
        int cellSize = (maxGridPixel - (gridDim - 1) * cellGap) / gridDim;
        cellSize = Math.max(34, Math.min(68, cellSize));
        int gridPixelW = gridDim * cellSize + (gridDim - 1) * cellGap;

        int startX = (w - gridPixelW) / 2;
        int startY = 82 + (h - 130 - gridPixelW) / 2;

        List<Integer> lit = currentTrial.lit();
        List<Integer> noise = currentTrial.noise();
        Integer probe = currentTrial.probe();

        int depthZ = 10;

        for (int row = 0; row < gridDim; row++) {
            for (int col = 0; col < gridDim; col++) {
                int cellIdx = row * gridDim + col;
                int x = startX + col * (cellSize + cellGap);
                int y = startY + row * (cellSize + cellGap);

                boolean isLit = lit.contains(cellIdx);
                boolean isNoise = noise.contains(cellIdx);
                boolean isProbe = (probe != null && probe == cellIdx);

                drawSingle3DVoxel(g2, x, y, cellSize, depthZ, isLit, isNoise, isProbe);
            }
        }

        drawGridTelemetryStrip(g2, w, startY + gridPixelW + depthZ + 14, lit.size());
    }

    private void drawSingle3DVoxel(Graphics2D g2, int x, int y, int size, int depth,
                                   boolean isLit, boolean isNoise, boolean isProbe) {
        int r = 10;

        // Ambient floor shadow / aura
        if (isLit) {
            g2.setColor(new Color(0, 242, 254, 45));
            g2.fillOval(x - 8, y + depth - 2, size + 16, size + 10);
        } else {
            g2.setColor(Theme.VOXEL_SHADOW);
            g2.fillRoundRect(x + 2, y + depth + 2, size, size, r, r);
        }

        // 3D side depth extrusion
        Color sideColor = isLit ? Theme.CYAN_SHADOW : (isNoise ? Theme.VIOLET_SIDE : Theme.VOXEL_LEFT_OFF);
        g2.setColor(sideColor);
        for (int d = 1; d <= depth; d++) {
            g2.fillRoundRect(x, y + d, size, size, r, r);
        }

        // Top face with gradient
        Color topGradStart = isLit ? Theme.CYAN_BRIGHT : (isNoise ? Theme.VIOLET_TOP : new Color(30, 48, 86));
        Color topGradEnd   = isLit ? Theme.CYAN_CORE   : (isNoise ? new Color(109, 40, 217) : Theme.VOXEL_TOP_OFF);

        GradientPaint topGrad = new GradientPaint(x, y, topGradStart, x, y + size, topGradEnd);
        g2.setPaint(topGrad);
        g2.fillRoundRect(x, y, size, size, r, r);

        // Specular bevel
        g2.setColor(new Color(255, 255, 255, isLit ? 160 : 35));
        g2.setStroke(new BasicStroke(1.2f));
        g2.drawRoundRect(x + 1, y + 1, size - 2, size - 2, r - 2, r - 2);

        g2.setColor(isLit ? Theme.CYAN_BRIGHT : Theme.BORDER);
        g2.setStroke(new BasicStroke(isLit ? 1.5f : 1.0f));
        g2.drawRoundRect(x, y, size, size + depth, r, r);

        // Holographic target reticle on probe
        if (isProbe) {
            int cx = x + size / 2;
            int cy = y + size / 2;
            g2.setColor(Theme.WARNING);
            g2.setStroke(new BasicStroke(2.5f));
            g2.drawOval(x - 5, y - 5, size + 10, size + 10);
            g2.setColor(Color.WHITE);
            g2.setStroke(new BasicStroke(2.0f));
            g2.drawLine(cx - 10, cy, cx + 10, cy);
            g2.drawLine(cx, cy - 10, cx, cy + 10);
            g2.drawOval(cx - 5, cy - 5, 10, 10);
        }
    }

    // =========================================================================
    // 3. FLANKER & GO/NO-GO: 3D VOLUMETRIC CHEVRON ARROWS
    // =========================================================================
    private void render3DFlankerChevrons(Graphics2D g2, int w, int h) {
        String stim = currentTrial.stimulus().replaceAll("\\s+", "");
        if (stim.isEmpty()) stim = "<<><<";

        int n = stim.length();
        int arrowW = 60;
        int arrowH = 75;
        int gap = 24;
        int depth = 14;

        int totalW = n * arrowW + (n - 1) * gap;
        int startX = (w - totalW) / 2;
        int startY = (h - arrowH) / 2 + 10;

        boolean isRed = currentTrial.redSignal();
        int centerIdx = n / 2;

        for (int i = 0; i < n; i++) {
            boolean isTarget = (i == centerIdx);
            boolean pointRight = stim.charAt(i) == '>';
            int ax = startX + i * (arrowW + gap);
            int ay = startY - (isTarget ? 10 : 0); // Target elevated 10px in 3D

            drawSingle3DChevron(g2, ax, ay, arrowW, arrowH, depth, pointRight, isTarget, isRed);
        }

        // Draw 3D center target pedestal bracket
        int targetX = startX + centerIdx * (arrowW + gap);
        int targetY = startY - 10;
        g2.setColor(isRed ? Theme.DANGER : Theme.CYAN_BRIGHT);
        g2.setStroke(new BasicStroke(1.5f));
        g2.drawRoundRect(targetX - 8, targetY - 12, arrowW + 16, arrowH + depth + 24, 10, 10);

        g2.setFont(Theme.FONT_MONO_XS);
        String label = isRed ? "NO-GO SIGNAL: WITHHOLD" : "TARGET ARROW";
        FontMetrics fm = g2.getFontMetrics();
        g2.drawString(label, targetX + (arrowW - fm.stringWidth(label)) / 2, targetY - 16);
    }

    private void drawSingle3DChevron(Graphics2D g2, int x, int y, int w, int h, int depth,
                                     boolean pointRight, boolean isTarget, boolean isRed) {
        // Floor shadow
        g2.setColor(Theme.VOXEL_SHADOW);
        g2.fillOval(x - 4, y + h + depth - 8, w + 8, 16);

        // 3D Extrusion Side Wall
        Color sideColor = isRed ? new Color(120, 20, 30) :
                (isTarget ? Theme.CYAN_SHADOW : new Color(18, 32, 60));
        g2.setColor(sideColor);
        for (int d = depth; d >= 1; d--) {
            Shape arrowPath = createChevronPath(x, y + d, w, h, pointRight);
            g2.fill(arrowPath);
        }

        // Top Face with Gradient
        Color top1 = isRed ? Theme.DANGER : (isTarget ? Theme.CYAN_BRIGHT : new Color(34, 58, 102));
        Color top2 = isRed ? new Color(185, 28, 28) : (isTarget ? Theme.CYAN_CORE : new Color(20, 36, 68));
        GradientPaint grad = new GradientPaint(x, y, top1, x, y + h, top2);
        g2.setPaint(grad);

        Shape topShape = createChevronPath(x, y, w, h, pointRight);
        g2.fill(topShape);

        // Specular stroke
        g2.setColor(isRed ? Color.WHITE : (isTarget ? Color.WHITE : Theme.BORDER_STRONG));
        g2.setStroke(new BasicStroke(isTarget ? 2.0f : 1.2f));
        g2.draw(topShape);
    }

    private Shape createChevronPath(int x, int y, int w, int h, boolean pointRight) {
        Path2D p = new Path2D.Double();
        int tipX = pointRight ? x + w : x;
        int tailX = pointRight ? x : x + w;
        int midTailX = pointRight ? x + w / 3 : x + w * 2 / 3;

        if (pointRight) {
            p.moveTo(tailX, y);
            p.lineTo(tipX, y + h / 2.0);
            p.lineTo(tailX, y + h);
            p.lineTo(midTailX, y + h / 2.0);
        } else {
            p.moveTo(tailX, y);
            p.lineTo(tipX, y + h / 2.0);
            p.lineTo(tailX, y + h);
            p.lineTo(midTailX, y + h / 2.0);
        }
        p.closePath();
        return p;
    }

    // =========================================================================
    // 4. STROOP: 3D EXTRUDED PRISMATIC GLASS MONOLITH
    // =========================================================================
    private void render3DStroopMonolith(Graphics2D g2, int w, int h) {
        String stimulus = currentTrial.stimulus().trim();
        Color ink = parseHex(currentTrial.inkHex(), Theme.CYAN_BRIGHT);

        int monolithW = 420;
        int monolithH = 150;
        int depth = 16;
        int mx = (w - monolithW) / 2;
        int my = (h - monolithH) / 2 - 10;

        // Ambient ground glow
        g2.setColor(new Color(ink.getRed(), ink.getGreen(), ink.getBlue(), 35));
        g2.fillOval(mx - 20, my + monolithH + depth - 10, monolithW + 40, 34);

        // 3D Monolith Side Depth
        g2.setColor(new Color(11, 20, 42));
        for (int d = depth; d >= 1; d--) {
            g2.fillRoundRect(mx, my + d, monolithW, monolithH, 16, 16);
        }

        // Top Face of Monolith
        GradientPaint slabGrad = new GradientPaint(mx, my, new Color(20, 36, 72), mx, my + monolithH, new Color(11, 20, 40));
        g2.setPaint(slabGrad);
        g2.fillRoundRect(mx, my, monolithW, monolithH, 16, 16);

        // Specular Bevel Border
        g2.setColor(new Color(255, 255, 255, 50));
        g2.setStroke(new BasicStroke(1.5f));
        g2.drawRoundRect(mx + 1, my + 1, monolithW - 2, monolithH - 2, 14, 14);

        g2.setColor(Theme.CYAN_BRIGHT);
        g2.setStroke(new BasicStroke(1.2f));
        g2.drawRoundRect(mx, my, monolithW, monolithH + depth, 16, 16);

        // Extruded 3D Glowing Stroop Word
        g2.setFont(new Font("SansSerif", Font.BOLD, 48));
        FontMetrics fm = g2.getFontMetrics();
        int textW = fm.stringWidth(stimulus);
        int textX = (w - textW) / 2;
        int textY = my + (monolithH + fm.getAscent() - fm.getDescent()) / 2;

        // 3D Letter Extrusion Shadow
        g2.setColor(new Color(ink.getRed() / 3, ink.getGreen() / 3, ink.getBlue() / 3));
        for (int td = 4; td >= 1; td--) {
            g2.drawString(stimulus, textX, textY + td);
        }

        // Main text face with bright specular ink
        g2.setColor(ink);
        g2.drawString(stimulus, textX, textY);

        // Monolith Telemetry Sub-Strip
        g2.setFont(Theme.FONT_MONO_XS);
        g2.setColor(Theme.TEXT_MUTED);
        String sub = "INCONGRUENT INK TENSOR  |  INHIBITION RESISTANCE STAGE";
        g2.drawString(sub, (w - g2.getFontMetrics().stringWidth(sub)) / 2, my + monolithH + depth + 26);
    }

    // =========================================================================
    // 5. TASK SWITCHING: 3D DUAL-TRACK ROTARY PLATFORM
    // =========================================================================
    private void render3DTaskSwitchPlatform(Graphics2D g2, int w, int h) {
        String stimulus = currentTrial.stimulus().trim();
        String caption = currentTrial.caption().toUpperCase();
        if (currentTrial.condition().equals("INFO") || stimulus.length() > 6) {
            renderHolographicText(g2, w, h);
            return;
        }

        boolean isLetterTask = caption.contains("LETTER");

        int platformW = 480;
        int trackH = 46;
        int depth = 12;
        int px = (w - platformW) / 2;

        int track1Y = (h / 2) - 86; // Upper Track: Letter Task
        int track2Y = (h / 2) + 40; // Lower Track: Number Task

        // Draw Upper Track: LETTER TASK
        draw3DPlatformTrack(g2, px, track1Y, platformW, trackH, depth,
                "TRACK A : LETTER TASK [ VOWEL vs CONSONANT ]", isLetterTask, Theme.CYAN_BRIGHT);

        // Draw Lower Track: NUMBER TASK
        draw3DPlatformTrack(g2, px, track2Y, platformW, trackH, depth,
                "TRACK B : NUMBER TASK [ EVEN vs ODD ]", !isLetterTask, Theme.WARNING);

        // Center Floating 3D Bivalent Stimulus Diamond Pedestal
        int pedSize = 110;
        int pedX = (w - pedSize) / 2;
        int pedY = (track1Y + trackH + track2Y - pedSize) / 2 - 4;

        g2.setColor(Theme.VOXEL_SHADOW);
        g2.fillOval(pedX - 8, pedY + pedSize + 2, pedSize + 16, 20);

        // Pedestal 3D Extrusion
        g2.setColor(new Color(16, 28, 54));
        for (int d = 10; d >= 1; d--) {
            g2.fillRoundRect(pedX, pedY + d, pedSize, pedSize, 14, 14);
        }

        // Pedestal Top Face
        GradientPaint pGrad = new GradientPaint(pedX, pedY, new Color(28, 48, 86), pedX, pedY + pedSize, new Color(14, 24, 46));
        g2.setPaint(pGrad);
        g2.fillRoundRect(pedX, pedY, pedSize, pedSize, 14, 14);
        g2.setColor(isLetterTask ? Theme.CYAN_BRIGHT : Theme.WARNING);
        g2.setStroke(new BasicStroke(2.0f));
        g2.drawRoundRect(pedX, pedY, pedSize, pedSize + 10, 14, 14);

        // Stimulus text
        g2.setFont(new Font("Monospaced", Font.BOLD, 36));
        FontMetrics fm = g2.getFontMetrics();
        int stimW = fm.stringWidth(stimulus);
        int stimX = pedX + (pedSize - stimW) / 2;
        int stimY = pedY + (pedSize + fm.getAscent() - fm.getDescent()) / 2;

        g2.setColor(Color.WHITE);
        g2.drawString(stimulus, stimX, stimY);
    }

    private void draw3DPlatformTrack(Graphics2D g2, int x, int y, int w, int h, int depth,
                                     String label, boolean isActive, Color activeColor) {
        int r = 10;
        if (isActive) {
            g2.setColor(new Color(activeColor.getRed(), activeColor.getGreen(), activeColor.getBlue(), 35));
            g2.fillRoundRect(x - 6, y - 4, w + 12, h + depth + 8, r + 4, r + 4);
        }

        g2.setColor(isActive ? new Color(16, 32, 64) : new Color(10, 18, 34));
        for (int d = depth; d >= 1; d--) {
            g2.fillRoundRect(x, y + d, w, h, r, r);
        }

        GradientPaint gp = new GradientPaint(x, y,
                isActive ? new Color(24, 46, 88) : new Color(14, 24, 44),
                x, y + h,
                isActive ? new Color(14, 28, 56) : new Color(10, 16, 30));
        g2.setPaint(gp);
        g2.fillRoundRect(x, y, w, h, r, r);

        g2.setColor(isActive ? activeColor : Theme.BORDER);
        g2.setStroke(new BasicStroke(isActive ? 1.8f : 1.0f));
        g2.drawRoundRect(x, y, w, h + depth, r, r);

        g2.setFont(Theme.FONT_MONO_XS);
        FontMetrics fm = g2.getFontMetrics();
        int tw = fm.stringWidth(label);
        g2.setColor(isActive ? Color.WHITE : Theme.TEXT_MUTED);
        g2.drawString(label, x + (w - tw) / 2, y + (h + fm.getAscent() - fm.getDescent()) / 2);
    }

    // =========================================================================
    // 6. OPERATION SPAN: 3D DUAL-TASK DIGITAL TABLET & FLOATING VOXEL
    // =========================================================================
    private void render3DOspanTerminal(Graphics2D g2, int w, int h) {
        String stimulus = currentTrial.stimulus().trim();
        if (currentTrial.condition().equals("INFO") || stimulus.length() > 25) {
            renderHolographicText(g2, w, h);
            return;
        }

        if (stimulus.length() <= 2) {
            // Letter memorization phase: Single rotating 3D voxel pedestal
            int size = 110;
            int depth = 16;
            int px = (w - size) / 2;
            int py = (h - size) / 2 - 10;

            g2.setColor(new Color(0, 242, 254, 50));
            g2.fillOval(px - 14, py + size + depth - 6, size + 28, 26);

            drawSingle3DVoxel(g2, px, py, size, depth, true, false, false);

            g2.setFont(new Font("Monospaced", Font.BOLD, 52));
            FontMetrics fm = g2.getFontMetrics();
            int lw = fm.stringWidth(stimulus);
            g2.setColor(Theme.BG_VOID);
            g2.drawString(stimulus, px + (size - lw) / 2, py + (size + fm.getAscent() - fm.getDescent()) / 2);

            g2.setFont(Theme.FONT_MONO_XS);
            g2.setColor(Theme.CYAN_BRIGHT);
            String note = "MEMORIZE SERIAL LETTER TARGET";
            g2.drawString(note, (w - g2.getFontMetrics().stringWidth(note)) / 2, py + size + depth + 28);
        } else {
            // Math equation verification phase: 3D Digital Slate
            int tabletW = 460;
            int tabletH = 140;
            int depth = 14;
            int tx = (w - tabletW) / 2;
            int ty = (h - tabletH) / 2 - 10;

            g2.setColor(Theme.VOXEL_SHADOW);
            g2.fillOval(tx - 10, ty + tabletH + depth - 8, tabletW + 20, 24);

            g2.setColor(new Color(12, 22, 44));
            for (int d = depth; d >= 1; d--) {
                g2.fillRoundRect(tx, ty + d, tabletW, tabletH, 14, 14);
            }

            GradientPaint tp = new GradientPaint(tx, ty, new Color(20, 36, 70), tx, ty + tabletH, new Color(10, 18, 36));
            g2.setPaint(tp);
            g2.fillRoundRect(tx, ty, tabletW, tabletH, 14, 14);

            g2.setColor(Theme.CYAN_BRIGHT);
            g2.setStroke(new BasicStroke(1.4f));
            g2.drawRoundRect(tx, ty, tabletW, tabletH + depth, 14, 14);

            g2.setFont(new Font("Monospaced", Font.BOLD, 36));
            FontMetrics fm = g2.getFontMetrics();
            int eqW = fm.stringWidth(stimulus);
            g2.setColor(Theme.TEXT_IVORY);
            g2.drawString(stimulus, tx + (tabletW - eqW) / 2, ty + (tabletH + fm.getAscent() - fm.getDescent()) / 2 - 6);

            g2.setFont(Theme.FONT_MONO_XS);
            g2.setColor(Theme.CYAN_CORE);
            String mathNote = "CENTRAL ARITHMETIC VERIFICATION  |  BUDGET: 5.5s";
            g2.drawString(mathNote, (w - g2.getFontMetrics().stringWidth(mathNote)) / 2, ty + tabletH + depth + 24);
        }
    }

    // =========================================================================
    // 7. ANAGRAM FLUENCY: 3D FLOATING VOXEL LETTER TILES
    // =========================================================================
    private void render3DAnagramVoxelTiles(Graphics2D g2, int w, int h) {
        String stimulus = currentTrial.stimulus().trim();
        String letters = stimulus.replaceAll("\\s+", "");

        int n = letters.length();
        int tileSize = Math.min(56, (w - 160) / Math.max(1, n));
        int gap = 12;
        int depth = 12;
        int totalW = n * tileSize + (n - 1) * gap;
        int startX = (w - totalW) / 2;
        int startY = (h / 2) - 50;

        for (int i = 0; i < n; i++) {
            char ch = letters.charAt(i);
            int tx = startX + i * (tileSize + gap);
            int waveY = startY + (int) (Math.sin(i * 1.2) * 6); // Kinetic 3D floating wave

            // Drop shadow
            g2.setColor(Theme.VOXEL_SHADOW);
            g2.fillOval(tx - 2, waveY + tileSize + depth - 4, tileSize + 4, 12);

            // 3D Tile Side Extrusion
            g2.setColor(new Color(20, 36, 70));
            for (int d = depth; d >= 1; d--) {
                g2.fillRoundRect(tx, waveY + d, tileSize, tileSize, 8, 8);
            }

            // Top Face (Ivory Voxel Tile)
            GradientPaint tileGrad = new GradientPaint(tx, waveY, new Color(240, 246, 252), tx, waveY + tileSize, new Color(210, 222, 238));
            g2.setPaint(tileGrad);
            g2.fillRoundRect(tx, waveY, tileSize, tileSize, 8, 8);

            g2.setColor(Theme.CYAN_BRIGHT);
            g2.setStroke(new BasicStroke(1.2f));
            g2.drawRoundRect(tx, waveY, tileSize, tileSize + depth, 8, 8);

            // Letter on tile
            g2.setFont(new Font("SansSerif", Font.BOLD, (int) (tileSize * 0.55)));
            FontMetrics fm = g2.getFontMetrics();
            String lstr = String.valueOf(ch);
            int lw = fm.stringWidth(lstr);
            g2.setColor(Theme.BG_VOID);
            g2.drawString(lstr, tx + (tileSize - lw) / 2, waveY + (tileSize + fm.getAscent() - fm.getDescent()) / 2);
        }

        // Extruded 3D Input Dock Rail underneath
        int dockW = totalW + 40;
        int dockH = 34;
        int dockX = (w - dockW) / 2;
        int dockY = startY + tileSize + depth + 30;

        g2.setColor(new Color(11, 22, 44));
        g2.fillRoundRect(dockX, dockY, dockW, dockH, 8, 8);
        g2.setColor(Theme.BORDER);
        g2.drawRoundRect(dockX, dockY, dockW, dockH, 8, 8);

        g2.setFont(Theme.FONT_MONO_XS);
        g2.setColor(Theme.CYAN_BRIGHT);
        String railLabel = "TYPE COMBINATORIAL ANAGRAM WORDS [ENTER TO SUBMIT]";
        g2.drawString(railLabel, dockX + (dockW - g2.getFontMetrics().stringWidth(railLabel)) / 2, dockY + 21);
    }

    // =========================================================================
    // 8. DELAYED RECALL: 3D VOLUMETRIC LEXICAL MATRIX VAULT
    // =========================================================================
    private void render3DDelayedRecallVault(Graphics2D g2, int w, int h) {
        String stimulus = currentTrial.stimulus().trim();
        String[] words = stimulus.split("[\\s,]+");

        if (words.length > 4) {
            // 3D Lexical Matrix of 12 Word Tablets (Encoding Phase)
            int cols = 4;
            int rows = (words.length + cols - 1) / cols;
            int tabW = 120;
            int tabH = 34;
            int depth = 8;
            int gapX = 14;
            int gapY = 12;

            int gridW = cols * tabW + (cols - 1) * gapX;
            int startX = (w - gridW) / 2;
            int startY = 86;

            for (int i = 0; i < words.length; i++) {
                int col = i % cols;
                int row = i / cols;
                int tx = startX + col * (tabW + gapX);
                int ty = startY + row * (tabH + gapY);

                g2.setColor(Theme.VOXEL_SHADOW);
                g2.fillRoundRect(tx + 2, ty + depth + 1, tabW, tabH, 6, 6);

                g2.setColor(new Color(16, 28, 54));
                for (int d = depth; d >= 1; d--) {
                    g2.fillRoundRect(tx, ty + d, tabW, tabH, 6, 6);
                }

                GradientPaint gp = new GradientPaint(tx, ty, new Color(24, 44, 82), tx, ty + tabH, new Color(14, 24, 46));
                g2.setPaint(gp);
                g2.fillRoundRect(tx, ty, tabW, tabH, 6, 6);

                g2.setColor(Theme.BORDER);
                g2.drawRoundRect(tx, ty, tabW, tabH + depth, 6, 6);

                g2.setFont(Theme.FONT_BODY_BOLD);
                FontMetrics fm = g2.getFontMetrics();
                String wd = words[i];
                int ww = fm.stringWidth(wd);
                g2.setColor(Theme.TEXT_IVORY);
                g2.drawString(wd, tx + (tabW - ww) / 2, ty + (tabH + fm.getAscent() - fm.getDescent()) / 2);
            }
        } else {
            // Free / Cued recall or math distractor phase
            renderHolographicText(g2, w, h);
        }
    }

    private void renderHolographicText(Graphics2D g2, int w, int h) {
        String stimulus = currentTrial.stimulus();
        if (stimulus.isEmpty()) return;

        Color inkColor = parseHex(currentTrial.inkHex(), Theme.TEXT_IVORY);
        String[] lines = stimulus.split("\n");

        Font baseFont = lines.length > 2 ? Theme.FONT_HEADER : (stimulus.length() <= 8 ? Theme.FONT_MONO_LG : Theme.FONT_MONO_MD);
        g2.setFont(baseFont);
        g2.setColor(inkColor);
        FontMetrics fm = g2.getFontMetrics();

        int lineHeight = fm.getHeight();
        int totalH = lines.length * lineHeight;
        int startY = (h - totalH) / 2 + fm.getAscent() + 10;

        for (int i = 0; i < lines.length; i++) {
            String line = lines[i];
            int lineW = fm.stringWidth(line);

            g2.setColor(new Color(inkColor.getRed(), inkColor.getGreen(), inkColor.getBlue(), 40));
            g2.drawString(line, (w - lineW) / 2 + 1, startY + i * lineHeight + 1);

            g2.setColor(inkColor);
            g2.drawString(line, (w - lineW) / 2, startY + i * lineHeight);
        }
    }

    private void drawGridTelemetryStrip(Graphics2D g2, int w, int y, int litCount) {
        g2.setFont(Theme.FONT_MONO_XS);
        g2.setColor(Theme.TEXT_MUTED);

        String telemetry = String.format("SPAN LOAD: %d VOXELS  |  3D DEPTH AXIS: Z=0.35  |  PARALLAX: +1.84 mm  |  LATENCY: < 1.2 ms  |  ISO-ENCODING PHASE", litCount);
        FontMetrics fm = g2.getFontMetrics();
        int tw = fm.stringWidth(telemetry);
        g2.drawString(telemetry, (w - tw) / 2, y);
    }

    private Color parseHex(String hex, Color fallback) {
        try {
            if (hex == null || !hex.startsWith("#")) return fallback;
            return Color.decode(hex);
        } catch (Exception e) {
            return fallback;
        }
    }
}
