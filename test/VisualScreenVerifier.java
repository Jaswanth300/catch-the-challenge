package test;

import core.*;
import ui.MainFrame;
import ui.GamePanel;

import javax.imageio.ImageIO;
import javax.swing.*;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Random;

/**
 * Visual verification harness for all 8 3D games.
 */
public class VisualScreenVerifier {

    private static final String ARTIFACT_DIR = "/home/jaswanth/.gemini/antigravity-cli/brain/25be3be4-8b02-494e-98a6-6161ad7bdd44";

    public static void main(String[] args) throws Exception {
        System.setProperty("awt.useSystemAAFontSettings", "on");
        System.setProperty("swing.aatext", "true");

        MainFrame frame = new MainFrame();
        frame.setSize(960, 820);
        frame.setVisible(true);
        Thread.sleep(600);

        Field gameField = MainFrame.class.getDeclaredField("gamePanel");
        gameField.setAccessible(true);
        GamePanel gamePanel = (GamePanel) gameField.get(frame);

        Method beginMethod = GamePanel.class.getDeclaredMethod("beginTrialLoop");
        beginMethod.setAccessible(true);
        Method submitMethod = GamePanel.class.getDeclaredMethod("submitCurrentAnswer", String.class);
        submitMethod.setAccessible(true);

        // 1. Capture Spatial Matrix 3D Voxel Tensor
        Paradigm spatial = ui.ParadigmRegistry.create(ParadigmId.SPATIAL_MATRIX, 1.0, new Random(42));
        SwingUtilities.invokeAndWait(() -> {
            gamePanel.start(spatial);
            frame.showCard(MainFrame.CARD_GAME);
            try { beginMethod.invoke(gamePanel); } catch (Exception ignored) {}
        });
        Thread.sleep(500);
        captureFrame(frame, ARTIFACT_DIR + "/Verify_3D_SpatialMatrix.png");
        System.out.println("✓ Saved Verify_3D_SpatialMatrix.png");

        // 2. Capture Dual N-Back 3D Audio-Spatial Tensor (Active trial)
        Paradigm dualNBack = ui.ParadigmRegistry.create(ParadigmId.DUAL_NBACK, 1.0, new Random(42));
        SwingUtilities.invokeAndWait(() -> {
            gamePanel.start(dualNBack);
            try {
                beginMethod.invoke(gamePanel);
            } catch (Exception ignored) {}
        });
        Thread.sleep(600);
        SwingUtilities.invokeAndWait(() -> {
            try {
                submitMethod.invoke(gamePanel, "CONTINUE");
            } catch (Exception ignored) {}
        });
        Thread.sleep(600);
        captureFrame(frame, ARTIFACT_DIR + "/Verify_3D_DualNBack.png");
        System.out.println("✓ Saved Verify_3D_DualNBack.png");

        // 3. Capture Flanker 3D Chevrons
        Paradigm flanker = ui.ParadigmRegistry.create(ParadigmId.FLANKER_GNG, 1.0, new Random(42));
        SwingUtilities.invokeAndWait(() -> {
            gamePanel.start(flanker);
            try { beginMethod.invoke(gamePanel); } catch (Exception ignored) {}
        });
        Thread.sleep(500);
        captureFrame(frame, ARTIFACT_DIR + "/Verify_3D_Flanker.png");
        System.out.println("✓ Saved Verify_3D_Flanker.png");

        // 4. Capture Stroop 3D Monolith
        Paradigm stroop = ui.ParadigmRegistry.create(ParadigmId.STROOP, 1.0, new Random(42));
        SwingUtilities.invokeAndWait(() -> {
            gamePanel.start(stroop);
            try { beginMethod.invoke(gamePanel); } catch (Exception ignored) {}
        });
        Thread.sleep(500);
        captureFrame(frame, ARTIFACT_DIR + "/Verify_3D_Stroop.png");
        System.out.println("✓ Saved Verify_3D_Stroop.png");

        // 5. Capture Task Switch 3D Platform (Active trial)
        Paradigm taskSwitch = ui.ParadigmRegistry.create(ParadigmId.TASK_SWITCH, 1.0, new Random(42));
        SwingUtilities.invokeAndWait(() -> {
            gamePanel.start(taskSwitch);
            try {
                beginMethod.invoke(gamePanel);
            } catch (Exception ignored) {}
        });
        Thread.sleep(600);
        SwingUtilities.invokeAndWait(() -> {
            try {
                submitMethod.invoke(gamePanel, "CONTINUE");
            } catch (Exception ignored) {}
        });
        Thread.sleep(600);
        captureFrame(frame, ARTIFACT_DIR + "/Verify_3D_TaskSwitch.png");
        System.out.println("✓ Saved Verify_3D_TaskSwitch.png");

        // 6. Capture O-Span 3D Terminal
        Paradigm ospan = ui.ParadigmRegistry.create(ParadigmId.OSPAN, 1.0, new Random(42));
        SwingUtilities.invokeAndWait(() -> {
            gamePanel.start(ospan);
            try { beginMethod.invoke(gamePanel); } catch (Exception ignored) {}
        });
        Thread.sleep(500);
        captureFrame(frame, ARTIFACT_DIR + "/Verify_3D_Ospan.png");
        System.out.println("✓ Saved Verify_3D_Ospan.png");

        // 7. Capture Anagram 3D Voxel Tiles
        Paradigm anagram = ui.ParadigmRegistry.create(ParadigmId.ANAGRAM, 1.0, new Random(42));
        SwingUtilities.invokeAndWait(() -> {
            gamePanel.start(anagram);
            try { beginMethod.invoke(gamePanel); } catch (Exception ignored) {}
        });
        Thread.sleep(500);
        captureFrame(frame, ARTIFACT_DIR + "/Verify_3D_Anagram.png");
        System.out.println("✓ Saved Verify_3D_Anagram.png");

        // 8. Capture Delayed Recall 3D Vault
        Paradigm delayedRecall = ui.ParadigmRegistry.create(ParadigmId.DELAYED_RECALL, 1.0, new Random(42));
        SwingUtilities.invokeAndWait(() -> {
            gamePanel.start(delayedRecall);
            try { beginMethod.invoke(gamePanel); } catch (Exception ignored) {}
        });
        Thread.sleep(500);
        captureFrame(frame, ARTIFACT_DIR + "/Verify_3D_DelayedRecall.png");
        System.out.println("✓ Saved Verify_3D_DelayedRecall.png");

        frame.dispose();
        System.out.println("\nAll 3D game verification screenshots successfully captured!");
        System.exit(0);
    }

    private static void captureFrame(JFrame frame, String outPath) throws Exception {
        int w = frame.getContentPane().getWidth();
        int h = frame.getContentPane().getHeight();
        if (w <= 0 || h <= 0) {
            w = frame.getWidth();
            h = frame.getHeight();
        }
        BufferedImage image = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        Graphics2D g2 = image.createGraphics();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        frame.getContentPane().paintAll(g2);
        g2.dispose();
        ImageIO.write(image, "png", new File(outPath));
    }
}
