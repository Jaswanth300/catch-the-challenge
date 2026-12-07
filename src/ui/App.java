package ui;

import javax.swing.*;
import java.io.File;
import java.util.ArrayList;
import java.util.List;

/**
 * Application Entry Point.
 * Implements automated Wayland/tiling window manager relaunch logic on Linux,
 * configures antialiased font rasterization, enforces cross-platform Metal look-and-feel,
 * and launches the psychometric assessment suite on the Swing EDT.
 */
public final class App {

    private App() {}

    public static void main(String[] args) {
        // 1. Linux non-reparenting tiling compositor relaunch guard
        String os = System.getProperty("os.name", "").toLowerCase();
        boolean isLinux = os.contains("linux") || os.contains("nix");
        boolean alreadyRelaunched = "true".equalsIgnoreCase(System.getProperty("catch.relaunched"));
        String envVal = System.getenv("_JAVA_AWT_WM_NONREPARENTING");

        if (isLinux && !alreadyRelaunched && !"1".equals(envVal)) {
            try {
                List<String> cmd = new ArrayList<>();
                String javaBin = System.getProperty("java.home") + File.separator + "bin" + File.separator + "java";
                cmd.add(javaBin);
                cmd.add("-Dcatch.relaunched=true");
                cmd.add("-cp");
                cmd.add(System.getProperty("java.class.path"));
                cmd.add("ui.App");
                for (String arg : args) cmd.add(arg);

                ProcessBuilder pb = new ProcessBuilder(cmd);
                pb.environment().put("_JAVA_AWT_WM_NONREPARENTING", "1");
                pb.inheritIO();
                Process p = pb.start();
                System.exit(p.waitFor());
                return;
            } catch (Exception e) {
                System.err.println("Notice: Auto-relaunch with non-reparenting variable skipped: " + e.getMessage());
            }
        }

        // 2. High-DPI & Text Antialiasing System Properties
        System.setProperty("awt.useSystemAAFontSettings", "on");
        System.setProperty("swing.aatext", "true");
        System.setProperty("sun.awt.noerasebackground", "true");

        // 3. Enforce Cross-Platform Metal Look-and-Feel (Never GTK)
        try {
            UIManager.setLookAndFeel(UIManager.getCrossPlatformLookAndFeelClassName());
        } catch (Exception ignored) {}

        // 4. Launch on Swing Event Dispatch Thread (EDT)
        SwingUtilities.invokeLater(() -> {
            MainFrame frame = new MainFrame();
            frame.setVisible(true);
        });
    }
}
