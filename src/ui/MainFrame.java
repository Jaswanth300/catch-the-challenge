package ui;

import analytics.ScoreCard;
import core.*;

import javax.swing.*;
import java.awt.*;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.IOException;
import java.nio.file.Path;
import java.util.*;
import java.util.List;
import java.util.random.RandomGenerator;

/**
 * Master Application Frame and Screen Flow Coordinator.
 * Wires EventBus subscriptions, off-EDT persistence listeners,
 * and seamlessly transitions between Home, Game, and Results views.
 */
@SuppressWarnings({"serial", "this-escape"})
public class MainFrame extends JFrame {

    private static final long serialVersionUID = 1L;

    public static final String CARD_HOME = "HOME";
    public static final String CARD_GAME = "GAME";
    public static final String CARD_RESULTS = "RESULTS";

    private final PrecisionClock clock;
    private final EventBus eventBus;
    private final SessionDao sessionDao;
    private final RandomGenerator rng = new Random();

    private final CardLayout cardLayout = new CardLayout();
    private final JPanel rootContainer = new JPanel(cardLayout);

    private HomePanel homePanel;
    private GamePanel gamePanel;
    private ResultsPanel resultsPanel;

    // Battery Runner State
    private final List<ParadigmId> batteryQueue = new ArrayList<>();
    private final Map<ParadigmId, ParadigmResult> activeBatteryResults = new LinkedHashMap<>();
    private int batteryIndex = -1;
    private boolean isBatteryActive = false;
    private double activeScale = 1.0;
    private long batteryStartNanos = 0;

    public MainFrame() {
        super("CATCH THE CHALLENGE — Cognitive Skills & Brain Training Assessment Platform");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1240, 840);
        setMinimumSize(new Dimension(1080, 720));
        setLocationRelativeTo(null);
        getContentPane().setBackground(Theme.BG_APP);

        this.clock = new PrecisionClock();
        this.eventBus = new EventBus();
        this.sessionDao = DaoFactory.createCompositeDao(Path.of("data"));

        // Wire EventBus persistence listener off the EDT
        eventBus.subscribe(event -> {
            if (event instanceof EventBus.SessionCompletedEvent sce) {
                try {
                    sessionDao.saveSession(sce.summary());
                } catch (IOException e) {
                    System.err.println("Failed to persist session: " + e.getMessage());
                }
            }
        });

        initViews();

        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                clock.close();
                eventBus.close();
            }
        });
    }

    private void initViews() {
        rootContainer.setOpaque(false);

        homePanel = new HomePanel(this::launchSingleParadigm, this::startFullBattery);
        gamePanel = new GamePanel(clock, eventBus, this::handleParadigmCompletion, this::returnToHome);
        resultsPanel = new ResultsPanel(this::returnToHome);

        rootContainer.add(homePanel, CARD_HOME);
        rootContainer.add(gamePanel, CARD_GAME);
        rootContainer.add(resultsPanel, CARD_RESULTS);

        add(rootContainer);
        showCard(CARD_HOME);
    }

    public void showCard(String cardName) {
        cardLayout.show(rootContainer, cardName);
        revalidate();
        repaint();
    }

    private void launchSingleParadigm(ParadigmId id, boolean quickMode) {
        isBatteryActive = false;
        batteryQueue.clear();
        activeBatteryResults.clear();
        batteryStartNanos = clock.nowNanos();

        activeScale = quickMode ? 0.5 : 1.0;
        Paradigm p = ParadigmRegistry.create(id, activeScale, rng);

        showCard(CARD_GAME);
        gamePanel.start(p);
    }

    private void startFullBattery(boolean quickMode) {
        isBatteryActive = true;
        batteryQueue.clear();
        activeBatteryResults.clear();
        batteryStartNanos = clock.nowNanos();
        activeScale = quickMode ? 0.5 : 1.0;

        // Battery covers all 8 psychometric paradigms across all 3 team modules
        batteryQueue.addAll(Arrays.asList(ParadigmId.values()));
        batteryIndex = 0;

        advanceBattery();
    }

    private void advanceBattery() {
        if (batteryIndex < 0 || batteryIndex >= batteryQueue.size()) {
            finishSession();
            return;
        }

        ParadigmId nextId = batteryQueue.get(batteryIndex);
        Paradigm p = ParadigmRegistry.create(nextId, activeScale, rng);

        showCard(CARD_GAME);
        gamePanel.start(p);
    }

    private void handleParadigmCompletion(ParadigmResult result) {
        activeBatteryResults.put(result.id(), result);

        if (isBatteryActive) {
            batteryIndex++;
            advanceBattery();
        } else {
            finishSession();
        }
    }

    private void finishSession() {
        isBatteryActive = false;
        long endNanos = clock.nowNanos();

        String name = homePanel.candidateName();
        String regNo = homePanel.registerNo();
        String dept = homePanel.department();

        ScoreCard scoreCard = ScoreCard.fromResults(name, regNo, dept, activeBatteryResults);
        SessionSummary summary = scoreCard.toSessionSummary(batteryStartNanos, endNanos);

        // Notify persistence engine off the EDT
        eventBus.publish(new EventBus.SessionCompletedEvent(summary));

        // Display results dashboard
        resultsPanel.displayScoreCard(scoreCard);
        showCard(CARD_RESULTS);
    }

    private void returnToHome() {
        isBatteryActive = false;
        showCard(CARD_HOME);
    }
}
