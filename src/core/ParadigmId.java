package core;

/**
 * Unique identifiers for all eight validated psychometric paradigms.
 * Maps each paradigm to its cognitive domain and student module attribution.
 */
public enum ParadigmId {
    SPATIAL_MATRIX(Domain.WM, "Spatial Memory Matrix", "A. Reddy Prasad (192472045)"),
    OSPAN(Domain.WM, "Operation Span (O-Span)", "A. Reddy Prasad (192472045)"),
    DUAL_NBACK(Domain.WM, "Dual N-Back Adaptive", "A. Reddy Prasad (192472045)"),
    STROOP(Domain.EF, "Stroop Color-Word Interference", "Naga Jaswanth B (192424300)"),
    TASK_SWITCH(Domain.EF, "Task-Switching Alternating-Runs", "Naga Jaswanth B (192424300)"),
    FLANKER_GNG(Domain.EF, "Eriksen Flanker & Go/No-Go", "Naga Jaswanth B (192424300)"),
    ANAGRAM(Domain.VR, "Timed Anagram Lexical Fluency", "B Yeswanth Obul Reddy (192425205)"),
    DELAYED_RECALL(Domain.VR, "Delayed Cued Verbal Recall", "B Yeswanth Obul Reddy (192425205)"),
    DEDUCTIVE_GRID(Domain.EF, "Deductive 4x4 Symbol Grid (Accenture/Capgemini)", "Team 5 MNC Suite"),
    PATH_PLANNER(Domain.EF, "Shortest Path Obstacle Grid (McKinsey/Capgemini)", "Team 5 MNC Suite"),
    PATTERN_MATRIX(Domain.WM, "Raven's 3x3 Pattern Matrix (SHL/Google/GS)", "Team 5 MNC Suite"),
    NUMBER_SERIES(Domain.WM, "Quant Number Series Induction (Amazon/GS)", "Team 5 MNC Suite"),
    BALLOON_RISK(Domain.EF, "Balloon Risk Calibration (BCG/PwC Pymetrics)", "Team 5 MNC Suite"),
    SYMBOL_CODING(Domain.VR, "Digit-Symbol Speed Coding (Deloitte/Pymetrics)", "Team 5 MNC Suite");

    private final Domain domain;
    private final String label;
    private final String attribution;

    ParadigmId(Domain domain, String label, String attribution) {
        this.domain = domain;
        this.label = label;
        this.attribution = attribution;
    }

    public Domain domain() {
        return domain;
    }

    public String label() {
        return label;
    }

    public String attribution() {
        return attribution;
    }
}
