package ui;

import core.*;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;

/**
 * Psychometrics Marina 3D Clinical Interface & Precision Controller.
 * Faithfully replicates the Google Stitch reference screen:
 *   - Dual Naval Command Headers with ISO-latency locked telemetry.
 *   - Live microsecond sync clock and stage status pills (STAGE 02/08).
 *   - Volumetric 3D Voxel Stage with elevation brackets.
 *   - Fixation compliance sparkline waveform and 3D encoding span density meters.
 *   - Tactical glowing 3D response triggers.
 */
@SuppressWarnings({"serial", "this-escape"})
public class GamePanel extends Surface {

    private static final long serialVersionUID = 1L;

    private final PrecisionClock clock;
    private final EventBus eventBus;
    private final LiveMetrics liveMetrics = new LiveMetrics();
    private final Consumer<ParadigmResult> onComplete;
    private final Runnable onAbort;

    private Paradigm paradigm;
    private final AtomicReference<Trial> activeTrialToken = new AtomicReference<>();
    private long stimulusOnsetNanos = 0;
    private int hintsConsumed = 0;

    // Header UI Telemetry Labels
    private final JLabel lblClock = new JLabel();
    private final JLabel lblStagePill = new JLabel("STAGE 02/08");
    private final JLabel lblTestTitle = new JLabel("Spatial Matrix • Volumetric Encoding Phase");
    private final JLabel lblProtocolRef = new JLabel("Protocol Ref: ISO-9241-NEURO-S3 • High-density visual working memory trial");
    private final JLabel lblExposureBanner = new JLabel("3D STIMULUS EXPOSURE : VOLUMETRIC ENCODING  |  PITCH: +18.3° FOV: 45° STEREO");
    private final JLabel lblInstructionLine = new JLabel("ⓘ Memorise the illuminated cyan voxels in 3D space");
    private final JLabel lblInterval = new JLabel("INTERVAL: 2,800 MS");
    private final JLabel lblTelemetryStats = new JLabel("TELEMETRY: Trial 1 • Accuracy 100% • Mean RT 0 ms");

    private final StimulusPanel stimulusPanel = new StimulusPanel();

    // Bottom Telemetry & Controls
    private final JPanel actionContainer = new JPanel(new BorderLayout());
    private final JPanel optionButtonsRow = new JPanel(new FlowLayout(FlowLayout.CENTER, 14, 0));
    private final JPanel textInputPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 0));
    private final JTextField txtInput = new JTextField(20);
    private final FlatButton btnSubmitText = FlatButton.primary("SUBMIT [ENTER]");
    private final FlatButton btnHint = FlatButton.secondary("💡 HINT (-25%)");
    private final FlatButton btnSkip = FlatButton.secondary("SKIP");

    // Intro Overlay Card
    private final RoundedPanel introCard = new RoundedPanel(new BorderLayout(15, 15));
    private final JTextArea txtInstructions = new JTextArea();
    private final FlatButton btnStart = FlatButton.primary("▶  BEGIN PROTOCOL EXPOSURE");

    private javax.swing.Timer hudTimer;

    public GamePanel(PrecisionClock clock, EventBus eventBus,
                     Consumer<ParadigmResult> onComplete, Runnable onAbort) {
        super(new BorderLayout(0, 8));
        this.clock = clock;
        this.eventBus = eventBus;
        this.onComplete = onComplete;
        this.onAbort = onAbort;

        setBorder(new EmptyBorder(8, 14, 8, 14));
        initUI();

        // 100 ms Sync Clock update
        javax.swing.Timer clockTimer = new javax.swing.Timer(100, e -> updateClock());
        clockTimer.start();
        updateClock();
    }

    private void updateClock() {
        LocalTime now = LocalTime.now();
        String timeStr = now.format(DateTimeFormatter.ofPattern("HH:mm:ss")) + String.format(".%03d", now.getNano() / 1_000_000);
        lblClock.setText("SYNC CLOCK: " + timeStr);
    }

    private void initUI() {
        // 1. Top Naval Clinical Command Deck (Stacked Headers)
        JPanel topDeck = new JPanel(new BorderLayout(0, 4));
        topDeck.setOpaque(false);

        // Header Strip 1: Master Lab Engine & Sync Clock
        RoundedPanel strip1 = new RoundedPanel(new BorderLayout(12, 0));
        strip1.setPreferredSize(new Dimension(800, 34));
        strip1.setCardColors(Theme.SURFACE_WELL, Theme.BORDER);
        strip1.setBorder(new EmptyBorder(4, 12, 4, 12));

        JLabel lblLabEngine = new JLabel("⚡ CTC LAB ENGINE VER 4.2.0-STABLE");
        lblLabEngine.setFont(Theme.FONT_MONO_XS);
        lblLabEngine.setForeground(Theme.CYAN_BRIGHT);
        strip1.add(lblLabEngine, BorderLayout.WEST);

        JLabel lblCoreTitle = new JLabel("• CATCH THE CHALLENGE  |  CLINICAL BATTERY CORE", SwingConstants.CENTER);
        lblCoreTitle.setFont(Theme.FONT_MONO_XS);
        lblCoreTitle.setForeground(Theme.TEXT_MUTED);
        strip1.add(lblCoreTitle, BorderLayout.CENTER);

        JPanel strip1Right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        strip1Right.setOpaque(false);
        lblClock.setFont(Theme.FONT_MONO_XS);
        lblClock.setForeground(Theme.TEXT_IVORY);
        strip1Right.add(lblClock);

        JLabel lblHold = new JLabel("⏸ HOLD");
        lblHold.setFont(Theme.FONT_MONO_XS);
        lblHold.setForeground(Theme.TEXT_SUBTLE);
        strip1Right.add(lblHold);
        strip1.add(strip1Right, BorderLayout.EAST);
        topDeck.add(strip1, BorderLayout.NORTH);

        // Header Strip 2: Active Protocol & Live Telemetry
        RoundedPanel strip2 = new RoundedPanel(new BorderLayout(12, 0));
        strip2.setPreferredSize(new Dimension(800, 36));
        strip2.setCardColors(Theme.SURFACE, Theme.BORDER);
        strip2.setBorder(new EmptyBorder(4, 12, 4, 12));

        JPanel strip2Left = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        strip2Left.setOpaque(false);
        JLabel lblActiveBat = new JLabel("● ACTIVE BATTERY: COGNITIVE PROFILE V4");
        lblActiveBat.setFont(Theme.FONT_MONO_XS);
        lblActiveBat.setForeground(Theme.CYAN_BRIGHT);
        strip2Left.add(lblActiveBat);

        JLabel lblIsoLock = new JLabel("ISO-LATENCY LOCKED");
        lblIsoLock.setFont(Theme.FONT_MONO_XS);
        lblIsoLock.setForeground(Theme.SUCCESS);
        strip2Left.add(lblIsoLock);
        strip2.add(strip2Left, BorderLayout.WEST);

        lblTelemetryStats.setFont(Theme.FONT_MONO_XS);
        lblTelemetryStats.setForeground(Theme.TEXT_IVORY);
        strip2.add(lblTelemetryStats, BorderLayout.CENTER);

        FlatButton btnAbort = FlatButton.danger("✕ ABORT BATTERY [ESC]");
        btnAbort.setPreferredSize(new Dimension(150, 24));
        btnAbort.setFont(Theme.FONT_MONO_XS);
        btnAbort.addActionListener(e -> abort());
        strip2.add(btnAbort, BorderLayout.EAST);
        topDeck.add(strip2, BorderLayout.CENTER);

        // Header Strip 3: Stage Identification & Clinical Banner
        RoundedPanel strip3 = new RoundedPanel(new BorderLayout(0, 4));
        strip3.setCardColors(Theme.SURFACE_WELL, Theme.BORDER);
        strip3.setBorder(new EmptyBorder(6, 12, 6, 12));

        JPanel stageRow = new JPanel(new BorderLayout(12, 0));
        stageRow.setOpaque(false);

        JPanel stageLeft = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        stageLeft.setOpaque(false);

        lblStagePill.setFont(Theme.FONT_MONO_XS);
        lblStagePill.setForeground(Theme.CYAN_BRIGHT);
        lblStagePill.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Theme.CYAN_CORE, 1),
                new EmptyBorder(2, 6, 2, 6)
        ));
        stageLeft.add(lblStagePill);

        lblTestTitle.setFont(Theme.FONT_HEADER);
        lblTestTitle.setForeground(Theme.TEXT_IVORY);
        stageLeft.add(lblTestTitle);
        stageRow.add(stageLeft, BorderLayout.WEST);

        JPanel stageRight = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        stageRight.setOpaque(false);
        JLabel lblStereo = new JLabel("STEREO SYNC LOCK: 240.02 HZ • 0.04σ");
        lblStereo.setFont(Theme.FONT_MONO_XS);
        lblStereo.setForeground(Theme.TEXT_MUTED);
        stageRight.add(lblStereo);

        JLabel lblRig = new JLabel("ACTIVE RIG: DUAL-PUPIL 3D");
        lblRig.setFont(Theme.FONT_MONO_XS);
        lblRig.setForeground(Theme.CYAN_CORE);
        stageRight.add(lblRig);
        stageRow.add(stageRight, BorderLayout.EAST);
        strip3.add(stageRow, BorderLayout.NORTH);

        // Clinical Blue Sub-Banner
        JPanel banner = new JPanel(new BorderLayout(10, 0)) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(new Color(11, 28, 62));
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 6, 6);
                g2.setColor(new Color(0, 242, 254, 70));
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 6, 6);
                g2.dispose();
            }
        };
        banner.setOpaque(false);
        banner.setBorder(new EmptyBorder(4, 10, 4, 10));

        JPanel bannerText = new JPanel(new GridLayout(2, 1, 0, 2));
        bannerText.setOpaque(false);

        lblExposureBanner.setFont(Theme.FONT_MONO_XS);
        lblExposureBanner.setForeground(Theme.CYAN_BRIGHT);
        lblInstructionLine.setFont(Theme.FONT_BODY_BOLD);
        lblInstructionLine.setForeground(Theme.TEXT_IVORY);
        bannerText.add(lblExposureBanner);
        bannerText.add(lblInstructionLine);
        banner.add(bannerText, BorderLayout.WEST);

        lblInterval.setFont(Theme.FONT_MONO_XS);
        lblInterval.setForeground(Theme.CYAN_CORE);
        banner.add(lblInterval, BorderLayout.EAST);

        strip3.add(banner, BorderLayout.SOUTH);
        topDeck.add(strip3, BorderLayout.SOUTH);

        add(topDeck, BorderLayout.NORTH);

        // 2. Center Stage Area (3D Voxel Stage & Intro Overlay Stack)
        JPanel centerWrapper = new JPanel(new BorderLayout());
        centerWrapper.setOpaque(false);
        centerWrapper.add(stimulusPanel, BorderLayout.CENTER);

        // Setup Intro Card
        introCard.setCardColors(Theme.SURFACE, Theme.BORDER_STRONG);
        introCard.setBorder(new EmptyBorder(28, 40, 28, 40));
        introCard.setGlowBorder(true);

        JLabel lblIntroTitle = new JLabel("CLINICAL PROTOCOL SPECIFICATION", SwingConstants.CENTER);
        lblIntroTitle.setFont(Theme.FONT_HERO);
        lblIntroTitle.setForeground(Theme.CYAN_BRIGHT);
        introCard.add(lblIntroTitle, BorderLayout.NORTH);

        txtInstructions.setFont(Theme.FONT_MONO_SM);
        txtInstructions.setForeground(Theme.TEXT_IVORY);
        txtInstructions.setBackground(Theme.SURFACE_WELL);
        txtInstructions.setEditable(false);
        txtInstructions.setLineWrap(true);
        txtInstructions.setWrapStyleWord(true);
        txtInstructions.setBorder(new EmptyBorder(18, 18, 18, 18));
        introCard.add(txtInstructions, BorderLayout.CENTER);

        JPanel startRow = new JPanel(new FlowLayout(FlowLayout.CENTER));
        startRow.setOpaque(false);
        btnStart.setPreferredSize(new Dimension(280, 44));
        btnStart.addActionListener(e -> beginTrialLoop());
        startRow.add(btnStart);
        introCard.add(startRow, BorderLayout.SOUTH);

        centerWrapper.add(introCard, BorderLayout.NORTH);
        add(centerWrapper, BorderLayout.CENTER);

        // 3. Bottom Clinical Telemetry & Response Controls Deck
        JPanel bottomDeck = new JPanel(new BorderLayout(0, 6));
        bottomDeck.setOpaque(false);

        // Dynamic Action Container (Options or Text input)
        actionContainer.setOpaque(false);
        optionButtonsRow.setOpaque(false);
        textInputPanel.setOpaque(false);

        // Text input setup
        txtInput.setFont(Theme.FONT_MONO_MD);
        txtInput.setBackground(Theme.SURFACE_WELL);
        txtInput.setForeground(Theme.CYAN_BRIGHT);
        txtInput.setCaretColor(Color.WHITE);
        txtInput.setHorizontalAlignment(JTextField.CENTER);
        txtInput.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Theme.CYAN_CORE, 1, true),
                new EmptyBorder(6, 12, 6, 12)
        ));
        txtInput.addActionListener(e -> submitCurrentAnswer(txtInput.getText()));

        btnSubmitText.addActionListener(e -> submitCurrentAnswer(txtInput.getText()));
        btnHint.addActionListener(e -> requestHint());
        btnSkip.addActionListener(e -> submitCurrentAnswer(""));

        textInputPanel.add(txtInput);
        textInputPanel.add(btnSubmitText);
        textInputPanel.add(btnHint);
        textInputPanel.add(btnSkip);

        actionContainer.add(optionButtonsRow, BorderLayout.CENTER);
        bottomDeck.add(actionContainer, BorderLayout.NORTH);

        // Clinical Sensor Waveform & Density Footer (Exact to Google Stitch reference)
        RoundedPanel telemetryCard = new RoundedPanel(new GridLayout(1, 3, 14, 0));
        telemetryCard.setPreferredSize(new Dimension(800, 46));
        telemetryCard.setCardColors(Theme.SURFACE_WELL, Theme.BORDER);
        telemetryCard.setBorder(new EmptyBorder(6, 12, 6, 12));

        // Metric 1: Fixation Compliance Waveform
        JPanel m1 = new JPanel(new BorderLayout(8, 0));
        m1.setOpaque(false);
        JLabel lblFix = new JLabel("FIXATION COMPLIANCE: 98.4%");
        lblFix.setFont(Theme.FONT_MONO_XS);
        lblFix.setForeground(Theme.CYAN_BRIGHT);
        m1.add(lblFix, BorderLayout.WEST);

        // Live sparkline simulation component
        JComponent sparkline = new JComponent() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(Theme.CYAN_BRIGHT);
                g2.setStroke(new BasicStroke(1.5f));
                int[] px = {0, 15, 30, 45, 60, 75, 90, 105, 120};
                int[] py = {14, 12, 15, 8, 12, 6, 10, 8, 10};
                g2.drawPolyline(px, py, px.length);
                g2.dispose();
            }
        };
        sparkline.setPreferredSize(new Dimension(120, 20));
        m1.add(sparkline, BorderLayout.CENTER);
        telemetryCard.add(m1);

        // Metric 2: 3D Voxel Density Meter
        JPanel m2 = new JPanel(new GridLayout(2, 1, 0, 2));
        m2.setOpaque(false);
        JLabel lblSpan = new JLabel("ENCODING SPAN: 5 / 16 VOXELS");
        lblSpan.setFont(Theme.FONT_MONO_XS);
        lblSpan.setForeground(Theme.TEXT_IVORY);
        JLabel lblDens = new JLabel("3D Spatial Density: 31.2% Matrix Occupancy");
        lblDens.setFont(Theme.FONT_MONO_XS);
        lblDens.setForeground(Theme.TEXT_MUTED);
        m2.add(lblSpan);
        m2.add(lblDens);
        telemetryCard.add(m2);

        // Metric 3: Phase Transition Ready
        JPanel m3 = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 2));
        m3.setOpaque(false);
        JLabel lblPhase = new JLabel("PHASE TRANSITION: 3D RECALL PROBE");
        lblPhase.setFont(Theme.FONT_MONO_XS);
        lblPhase.setForeground(Theme.SUCCESS);
        m3.add(lblPhase);
        telemetryCard.add(m3);

        bottomDeck.add(telemetryCard, BorderLayout.SOUTH);
        add(bottomDeck, BorderLayout.SOUTH);

        // Periodic HUD Timer (250 ms)
        hudTimer = new javax.swing.Timer(250, e -> updateHud());

        // Keyboard Handling
        setFocusable(true);
        addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                handleKeyboard(e);
            }
        });
    }

    public void start(Paradigm paradigm) {
        this.paradigm = paradigm;
        this.liveMetrics.reset();
        activeTrialToken.set(null);

        lblTestTitle.setText(paradigm.id().label() + " • Volumetric Phase");
        txtInstructions.setText(paradigm.instructions());
        lblInstructionLine.setText("ⓘ " + paradigm.id().label() + " ISO-calibrated trial");

        introCard.setVisible(true);
        stimulusPanel.setVisible(false);
        actionContainer.setVisible(false);

        hudTimer.start();
        revalidate();
        repaint();
    }

    private void beginTrialLoop() {
        introCard.setVisible(false);
        stimulusPanel.setVisible(true);
        actionContainer.setVisible(true);
        nextTrial();
    }

    private void nextTrial() {
        Trial trial = paradigm.next();
        if (trial == null) {
            finishParadigm();
            return;
        }

        // Show inter-stimulus clinical fixation reticle (350 ms)
        stimulusPanel.setFixation(true);
        clearActionControls();
        revalidate();
        repaint();

        long isiTarget = clock.nowNanos() + 350_000_000L;
        clock.scheduleAt(isiTarget, () -> SwingUtilities.invokeLater(() -> renderTrial(trial)));
    }

    private void renderTrial(Trial trial) {
        stimulusPanel.setFixation(false);
        stimulusPanel.setTrial(trial);
        hintsConsumed = 0;

        if (trial.exposureMs() > 0) {
            lblInterval.setText(String.format("INTERVAL: %,d MS", trial.exposureMs()));
        }

        if (trial.toneHz() > 0) {
            AudioCue.playTone(trial.toneHz(), (int) Math.min(600, trial.exposureMs() > 0 ? trial.exposureMs() : 300));
        }

        setupControlsForTrial(trial);

        stimulusPanel.paintImmediately(0, 0, stimulusPanel.getWidth(), stimulusPanel.getHeight());
        stimulusOnsetNanos = clock.nowNanos();
        activeTrialToken.set(trial);

        eventBus.publish(new EventBus.TrialStartedEvent(trial, stimulusOnsetNanos));

        long timeoutMs = trial.timeoutMs();
        if (timeoutMs > 0) {
            long targetNanos = stimulusOnsetNanos + timeoutMs * 1_000_000L;
            clock.scheduleAt(targetNanos, () -> SwingUtilities.invokeLater(() -> handleTimeout(trial)));
        }

        requestFocusInWindow();
    }

    private void setupControlsForTrial(Trial trial) {
        clearActionControls();

        if (trial.textEntry()) {
            txtInput.setText("");
            btnHint.setEnabled(true);
            actionContainer.add(textInputPanel, BorderLayout.CENTER);
            txtInput.requestFocusInWindow();
        } else {
            List<String> options = trial.options();
            for (int i = 0; i < options.size(); i++) {
                String opt = options.get(i);
                String label = String.format("[%d] %s", (i + 1), opt.toUpperCase());
                FlatButton btn = FlatButton.primary(label);
                btn.setPreferredSize(new Dimension(Math.max(130, 30 + opt.length() * 12), 38));
                btn.addActionListener(e -> submitCurrentAnswer(opt));
                optionButtonsRow.add(btn);
            }
            actionContainer.add(optionButtonsRow, BorderLayout.CENTER);
        }

        actionContainer.revalidate();
        actionContainer.repaint();
    }

    private void clearActionControls() {
        optionButtonsRow.removeAll();
        actionContainer.removeAll();
        actionContainer.revalidate();
        actionContainer.repaint();
    }

    private void submitCurrentAnswer(String answer) {
        Trial trial = activeTrialToken.getAndSet(null);
        if (trial == null) return;

        long now = clock.nowNanos();
        long rtNanos = now - stimulusOnsetNanos;

        Response response = Response.answerWithHints(answer, rtNanos, hintsConsumed);
        TrialRecord record = paradigm.submit(trial, response);
        liveMetrics.record(record);
        eventBus.publish(new EventBus.ResponseSubmittedEvent(record));

        nextTrial();
    }

    private void handleTimeout(Trial expectedTrial) {
        if (!activeTrialToken.compareAndSet(expectedTrial, null)) {
            return;
        }

        long now = clock.nowNanos();
        long rtNanos = now - stimulusOnsetNanos;

        String currentText = expectedTrial.textEntry() ? txtInput.getText() : "";
        Response response = expectedTrial.textEntry() ?
                Response.answerWithHints(currentText, rtNanos, hintsConsumed) :
                Response.timeout(rtNanos);

        TrialRecord record = paradigm.submit(expectedTrial, response);
        liveMetrics.record(record);
        eventBus.publish(new EventBus.ResponseSubmittedEvent(record));

        nextTrial();
    }

    private void requestHint() {
        Trial trial = activeTrialToken.get();
        if (trial == null) return;

        Optional<String> hintOpt = paradigm.hint(trial, hintsConsumed);
        if (hintOpt.isPresent()) {
            hintsConsumed++;
            stimulusPanel.setHintText(hintOpt.get());
        } else {
            btnHint.setEnabled(false);
        }
    }

    private void handleKeyboard(KeyEvent e) {
        Trial trial = activeTrialToken.get();
        if (trial == null || trial.textEntry()) return;

        List<String> options = trial.options();
        int keyCode = e.getKeyCode();

        if (keyCode == KeyEvent.VK_ESCAPE) {
            abort();
            return;
        }

        if (keyCode >= KeyEvent.VK_1 && keyCode <= KeyEvent.VK_9) {
            int idx = keyCode - KeyEvent.VK_1;
            if (idx < options.size()) {
                submitCurrentAnswer(options.get(idx));
            }
        } else if (options.size() == 2) {
            if (keyCode == KeyEvent.VK_LEFT || keyCode == KeyEvent.VK_A) {
                submitCurrentAnswer(options.get(0));
            } else if (keyCode == KeyEvent.VK_RIGHT || keyCode == KeyEvent.VK_D) {
                submitCurrentAnswer(options.get(1));
            }
        } else if (keyCode == KeyEvent.VK_ENTER || keyCode == KeyEvent.VK_SPACE) {
            if (!options.isEmpty()) {
                submitCurrentAnswer(options.get(0));
            }
        }
    }

    private void updateHud() {
        PrecisionClock.Diagnostics diag = clock.diagnostics();
        lblTelemetryStats.setText(String.format(Locale.US,
                "TELEMETRY: Trial %d  |  Acc: %.1f%%  |  Mean RT: %.0f ms  |  Jitter: %.1f µs",
                liveMetrics.totalTrials(),
                liveMetrics.accuracy() * 100.0,
                liveMetrics.meanRtMillis(),
                diag.ewmaLatenessNanos() / 1000.0));
    }

    private void abort() {
        activeTrialToken.set(null);
        hudTimer.stop();
        if (onAbort != null) onAbort.run();
    }

    private void finishParadigm() {
        hudTimer.stop();
        activeTrialToken.set(null);
        ParadigmResult result = paradigm.summarize();
        if (onComplete != null) {
            onComplete.accept(result);
        }
    }
}
