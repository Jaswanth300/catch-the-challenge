package ui;

import analytics.BoxWhiskerChart;
import analytics.RadarChart;
import analytics.ScoreCard;
import core.Domain;
import core.ParadigmId;
import core.ParadigmResult;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.util.Locale;

/**
 * Psychometrics Marina 3D Clinical Results & Evaluation Console.
 * Deep naval surfaces, luminous cyan typography, 3D holographic radar profile,
 * and high-resolution reaction latency Tukey distributions.
 */
@SuppressWarnings({"serial", "this-escape"})
public class ResultsPanel extends Surface {

    private static final long serialVersionUID = 1L;

    private final Runnable onBackToHome;
    private ScoreCard activeScoreCard;

    // Telemetry Score Labels
    private final JLabel lblCq = new JLabel("0.0", SwingConstants.CENTER);
    private final JLabel lblPercentile = new JLabel("50th Percentile", SwingConstants.CENTER);
    private final JLabel lblTier = new JLabel("Normal Cognitive Baseline", SwingConstants.CENTER);

    private final JLabel lblWm = new JLabel("0.0", SwingConstants.CENTER);
    private final JLabel lblEf = new JLabel("0.0", SwingConstants.CENTER);
    private final JLabel lblVr = new JLabel("0.0", SwingConstants.CENTER);

    // Visual Charts
    private final RadarChart radarChart = new RadarChart();
    private final BoxWhiskerChart boxChart = new BoxWhiskerChart();
    private final JComboBox<String> cmbParadigmSelector = new JComboBox<>();

    // Clinical Report
    private final JTextArea txtReport = new JTextArea();

    public ResultsPanel(Runnable onBackToHome) {
        super(new BorderLayout(0, 10));
        this.onBackToHome = onBackToHome;

        setBorder(new EmptyBorder(10, 16, 12, 16));
        initUI();
    }

    private void initUI() {
        // 1. Top Summary Console Banner
        JPanel topBanner = new JPanel(new BorderLayout(10, 10));
        topBanner.setOpaque(false);

        RoundedPanel summaryCard = new RoundedPanel(new GridLayout(1, 4, 12, 0));
        summaryCard.setPreferredSize(new Dimension(800, 78));
        summaryCard.setCardColors(Theme.SURFACE, Theme.BORDER_STRONG);
        summaryCard.setDrawShadow(true);
        summaryCard.setGlowBorder(true);
        summaryCard.setBorder(new EmptyBorder(10, 14, 10, 14));

        // Tile 1: CQ & Percentile
        summaryCard.add(createTile("COMPOSITE COGNITIVE QUOTIENT", lblCq, Theme.CYAN_BRIGHT, lblPercentile));
        // Tile 2: WM
        summaryCard.add(createTile("WORKING MEMORY (35%)", lblWm, Theme.CYAN_CORE, new JLabel("Cowan K, O-Span, N-Back", SwingConstants.CENTER)));
        // Tile 3: EF
        summaryCard.add(createTile("EXECUTIVE FUNCTION (40%)", lblEf, Theme.PURPLE, new JLabel("Stroop, Switch, Flanker", SwingConstants.CENTER)));
        // Tile 4: VR
        summaryCard.add(createTile("VERBAL RECALL (25%)", lblVr, Theme.WARNING, new JLabel("Anagram WPM, Delayed", SwingConstants.CENTER)));

        topBanner.add(summaryCard, BorderLayout.CENTER);
        add(topBanner, BorderLayout.NORTH);

        // 2. Center: Segmented Switcher + Views
        JPanel chartsTab = new JPanel(new GridLayout(1, 2, 12, 0));
        chartsTab.setOpaque(false);

        // Radar Container
        RoundedPanel radarContainer = new RoundedPanel(new BorderLayout(8, 8));
        radarContainer.setCardColors(Theme.SURFACE, Theme.BORDER);
        radarContainer.setDrawShadow(true);

        JLabel lblRadarTitle = new JLabel("5-Axis Holographic Psychometric Profile", SwingConstants.CENTER);
        lblRadarTitle.setFont(Theme.FONT_HEADER);
        lblRadarTitle.setForeground(Theme.CYAN_BRIGHT);
        radarContainer.add(lblRadarTitle, BorderLayout.NORTH);
        radarContainer.add(radarChart, BorderLayout.CENTER);
        chartsTab.add(radarContainer);

        // Box-Whisker Container with Paradigm Selector
        RoundedPanel boxContainer = new RoundedPanel(new BorderLayout(8, 8));
        boxContainer.setCardColors(Theme.SURFACE, Theme.BORDER);
        boxContainer.setDrawShadow(true);

        JPanel boxHeader = new JPanel(new BorderLayout(12, 0));
        boxHeader.setOpaque(false);

        JLabel lblBoxTitle = new JLabel("Reaction Latencies (Tukey Boxplot):");
        lblBoxTitle.setFont(Theme.FONT_HEADER);
        lblBoxTitle.setForeground(Theme.TEXT_IVORY);
        boxHeader.add(lblBoxTitle, BorderLayout.WEST);

        cmbParadigmSelector.setFont(Theme.FONT_MONO_XS);
        cmbParadigmSelector.setBackground(Theme.SURFACE_WELL);
        cmbParadigmSelector.setForeground(Theme.CYAN_BRIGHT);
        cmbParadigmSelector.addActionListener(e -> updateBoxPlotForSelectedParadigm());
        boxHeader.add(cmbParadigmSelector, BorderLayout.CENTER);

        boxContainer.add(boxHeader, BorderLayout.NORTH);
        boxContainer.add(boxChart, BorderLayout.CENTER);
        chartsTab.add(boxContainer);

        // Full Clinical Report Container
        RoundedPanel reportContainer = new RoundedPanel(new BorderLayout(8, 8));
        reportContainer.setCardColors(Theme.SURFACE, Theme.BORDER);
        reportContainer.setDrawShadow(true);
        reportContainer.setBorder(new EmptyBorder(10, 14, 10, 14));

        txtReport.setFont(Theme.FONT_MONO_SM);
        txtReport.setForeground(Theme.CYAN_BRIGHT);
        txtReport.setBackground(Theme.SURFACE_WELL);
        txtReport.setEditable(false);
        txtReport.setBorder(new EmptyBorder(10, 10, 10, 10));

        JScrollPane scrollReport = new JScrollPane(txtReport);
        scrollReport.setBorder(BorderFactory.createLineBorder(Theme.BORDER, 1));
        scrollReport.getViewport().setBackground(Theme.SURFACE_WELL);
        reportContainer.add(scrollReport, BorderLayout.CENTER);

        // Segmented Switcher Controls
        JPanel switcherBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        switcherBar.setOpaque(false);

        FlatButton btnTabCharts = FlatButton.primary("🗠  3D HOLOGRAPHIC ANALYTICS");
        FlatButton btnTabReport = FlatButton.secondary("📋  CLINICAL TELEMETRY REPORT");
        btnTabCharts.setPreferredSize(new Dimension(220, 30));
        btnTabReport.setPreferredSize(new Dimension(230, 30));
        btnTabCharts.setFont(Theme.FONT_MONO_XS);
        btnTabReport.setFont(Theme.FONT_MONO_XS);
        switcherBar.add(btnTabCharts);
        switcherBar.add(btnTabReport);

        CardLayout contentCardLayout = new CardLayout();
        JPanel centerContentPanel = new JPanel(contentCardLayout);
        centerContentPanel.setOpaque(false);
        centerContentPanel.add(chartsTab, "CHARTS");
        centerContentPanel.add(reportContainer, "REPORT");

        btnTabCharts.addActionListener(e -> {
            contentCardLayout.show(centerContentPanel, "CHARTS");
            btnTabCharts.setButtonColors(Theme.CYAN_CORE, Theme.BG_VOID);
            btnTabReport.setButtonColors(Theme.SURFACE, Theme.TEXT_MAIN);
        });

        btnTabReport.addActionListener(e -> {
            contentCardLayout.show(centerContentPanel, "REPORT");
            btnTabReport.setButtonColors(Theme.CYAN_CORE, Theme.BG_VOID);
            btnTabCharts.setButtonColors(Theme.SURFACE, Theme.TEXT_MAIN);
        });

        JPanel centerWrapper = new JPanel(new BorderLayout(0, 8));
        centerWrapper.setOpaque(false);
        centerWrapper.add(switcherBar, BorderLayout.NORTH);
        centerWrapper.add(centerContentPanel, BorderLayout.CENTER);

        add(centerWrapper, BorderLayout.CENTER);

        // 3. Bottom Action Bar
        RoundedPanel bottomBar = new RoundedPanel(new BorderLayout(14, 0));
        bottomBar.setPreferredSize(new Dimension(800, 46));
        bottomBar.setCardColors(Theme.SURFACE_WELL, Theme.BORDER);
        bottomBar.setBorder(new EmptyBorder(6, 14, 6, 14));

        lblTier.setFont(Theme.FONT_BODY_BOLD);
        lblTier.setForeground(Theme.TEXT_IVORY);
        bottomBar.add(lblTier, BorderLayout.WEST);

        FlatButton btnBack = FlatButton.primary("← RETURN TO COMMAND DECK");
        btnBack.setPreferredSize(new Dimension(220, 32));
        btnBack.setFont(Theme.FONT_SMALL_BOLD);
        btnBack.addActionListener(e -> onBackToHome.run());
        bottomBar.add(btnBack, BorderLayout.EAST);

        add(bottomBar, BorderLayout.SOUTH);
    }

    private JPanel createTile(String title, JLabel valLabel, Color accent, JLabel subLabel) {
        JPanel p = new JPanel(new GridLayout(3, 1, 2, 2));
        p.setOpaque(false);

        JLabel t = new JLabel(title, SwingConstants.CENTER);
        t.setFont(Theme.FONT_MONO_XS);
        t.setForeground(Theme.TEXT_MUTED);

        valLabel.setFont(Theme.FONT_HEADER);
        valLabel.setForeground(accent);

        subLabel.setFont(Theme.FONT_MONO_XS);
        subLabel.setForeground(Theme.TEXT_SUBTLE);

        p.add(t);
        p.add(valLabel);
        p.add(subLabel);
        return p;
    }

    public void displayScoreCard(ScoreCard scoreCard) {
        this.activeScoreCard = scoreCard;

        lblCq.setText(String.format(Locale.US, "%.1f / 100", scoreCard.compositeCq()));
        lblPercentile.setText(String.format("%dth Normative Percentile", scoreCard.percentile()));
        lblTier.setText(scoreCard.tierLabel());

        Double wm = scoreCard.domainScores().get(Domain.WM);
        Double ef = scoreCard.domainScores().get(Domain.EF);
        Double vr = scoreCard.domainScores().get(Domain.VR);

        lblWm.setText(String.format(Locale.US, "%.1f / 100", wm != null ? wm : 0.0));
        lblEf.setText(String.format(Locale.US, "%.1f / 100", ef != null ? ef : 0.0));
        lblVr.setText(String.format(Locale.US, "%.1f / 100", vr != null ? vr : 0.0));

        // Update Radar Chart
        radarChart.setData(scoreCard.radarAxes());

        // Update Clinical Report Text
        txtReport.setText(scoreCard.toText());
        txtReport.setCaretPosition(0);

        // Update Paradigm Combo Box
        cmbParadigmSelector.removeAllItems();
        for (ParadigmResult pr : scoreCard.paradigmResults().values()) {
            cmbParadigmSelector.addItem(pr.id().name());
        }

        updateBoxPlotForSelectedParadigm();
        revalidate();
        repaint();
    }

    private void updateBoxPlotForSelectedParadigm() {
        if (activeScoreCard == null || cmbParadigmSelector.getSelectedItem() == null) return;
        String selectedName = (String) cmbParadigmSelector.getSelectedItem();
        for (ParadigmResult pr : activeScoreCard.paradigmResults().values()) {
            if (pr.id().name().equals(selectedName)) {
                boxChart.setLatencyGroups(pr.latencyGroups());
                return;
            }
        }
    }
}
