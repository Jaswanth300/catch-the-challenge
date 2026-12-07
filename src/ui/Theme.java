package ui;

import java.awt.*;

/**
 * Psychometrics Marina 3D Clinical Design System.
 * Faithfully implements the Google Stitch reference design:
 *   - Deep naval volumetric surfaces (#070B14, #0B132B, #0E1934)
 *   - High-contrast 3D cyan voxels (#00F2FE, #00C2FF, #007B9E)
 *   - Crisp ivory clinical typography (#F0F6FC, #8B949E)
 *   - ISO-latency telemetry and microsecond hardware synchronization
 */
public final class Theme {

    private Theme() {}

    // Deep Naval Void & Console Surfaces
    public static final Color BG_VOID        = new Color(7, 11, 20);     // #070B14 Deepest Void
    public static final Color BG_APP         = BG_VOID;
    public static final Color BG_PANEL       = new Color(11, 19, 43);    // #0B132B Main Console
    public static final Color SURFACE        = new Color(14, 25, 52);    // #0E1934 Naval Card
    public static final Color SURFACE_HOVER  = new Color(20, 36, 74);    // #14244A Elevated Card
    public static final Color SURFACE_WELL   = new Color(8, 14, 28);     // #080E1C Sunken Well
    public static final Color BORDER         = new Color(26, 48, 90);    // #1A305A Sci-Fi Border
    public static final Color BORDER_STRONG  = new Color(42, 75, 138);   // #2A4B8A Active Border
    public static final Color BORDER_CYAN    = new Color(0, 229, 255);   // Glowing Cyan

    // 3D Voxel Cyan Color Spectrum
    public static final Color CYAN_BRIGHT    = new Color(0, 242, 254);   // #00F2FE Top Face Specular
    public static final Color CYAN_CORE      = new Color(0, 194, 255);   // #00C2FF Voxel Body
    public static final Color CYAN_SHADOW    = new Color(0, 123, 158);   // #007B9E 3D Depth Extrusion
    public static final Color CYAN_DEEP      = new Color(0, 65, 95);     // #00415F Occlusion Shadow
    public static final Color CYAN_GLOW      = new Color(0, 242, 254, 45); // Holographic Aura

    // Inactive 3D Voxel Spectrum
    public static final Color VOXEL_TOP_OFF  = new Color(24, 38, 68);    // Inactive Top
    public static final Color VOXEL_LEFT_OFF = new Color(16, 26, 48);    // Inactive 3D Extrusion
    public static final Color VOXEL_SHADOW   = new Color(5, 8, 16, 180); // Drop Shadow

    // Distractor Violet 3D Voxel Spectrum
    public static final Color VIOLET_TOP     = new Color(139, 92, 246);  // Purple Distractor
    public static final Color VIOLET_SIDE    = new Color(91, 33, 182);

    // Primary Brand & Component Mappings
    public static final Color PRIMARY        = CYAN_CORE;                // #00C2FF
    public static final Color PRIMARY_HOVER  = CYAN_BRIGHT;
    public static final Color PRIMARY_LIGHT  = new Color(0, 242, 254, 25);

    // Functional Semantic Telemetry Indicators
    public static final Color SUCCESS        = new Color(16, 185, 129);  // #10B981 Stereo Lock OK
    public static final Color SUCCESS_LIGHT  = new Color(16, 185, 129, 30);
    public static final Color DANGER         = new Color(239, 68, 68);   // #EF4444 Stop Signal No-Go
    public static final Color DANGER_LIGHT   = new Color(239, 68, 68, 35);
    public static final Color WARNING        = new Color(245, 158, 11);  // #F59E0B 3D Recall Probe
    public static final Color WARNING_LIGHT  = new Color(245, 158, 11, 35);

    public static final Color CYAN           = CYAN_CORE;
    public static final Color CYAN_LIGHT     = new Color(0, 229, 255, 30);
    public static final Color PURPLE         = VIOLET_TOP;
    public static final Color PURPLE_LIGHT   = new Color(139, 92, 246, 30);

    // Clinical Ivory & Muted Typography
    public static final Color TEXT_MAIN      = new Color(240, 246, 252); // #F0F6FC Clinical Ivory
    public static final Color TEXT_IVORY     = TEXT_MAIN;
    public static final Color TEXT_MUTED     = new Color(139, 148, 158); // #8B949E Telemetry Labels
    public static final Color TEXT_SUBTLE    = new Color(85, 102, 125);  // #55667D Dim Grid Coordinates
    public static final Color TEXT_CYAN      = new Color(0, 229, 255);   // Active Metric Readout

    // Typography
    public static final Font FONT_LOGO       = new Font("SansSerif", Font.BOLD, 15);
    public static final Font FONT_HERO       = new Font("SansSerif", Font.BOLD, 20);
    public static final Font FONT_TITLE      = new Font("SansSerif", Font.BOLD, 17);
    public static final Font FONT_HEADER     = new Font("SansSerif", Font.BOLD, 13);
    public static final Font FONT_BODY       = new Font("SansSerif", Font.PLAIN, 12);
    public static final Font FONT_BODY_BOLD  = new Font("SansSerif", Font.BOLD, 12);
    public static final Font FONT_SMALL      = new Font("SansSerif", Font.PLAIN, 10);
    public static final Font FONT_SMALL_BOLD = new Font("SansSerif", Font.BOLD, 10);
    public static final Font FONT_MONO_LG    = new Font("Monospaced", Font.BOLD, 36);
    public static final Font FONT_MONO_MD    = new Font("Monospaced", Font.BOLD, 18);
    public static final Font FONT_MONO_SM    = new Font("Monospaced", Font.BOLD, 11);
    public static final Font FONT_MONO_XS    = new Font("Monospaced", Font.PLAIN, 9);
}
