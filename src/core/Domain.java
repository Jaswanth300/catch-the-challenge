package core;

/**
 * High-level cognitive domains assessed by the platform.
 * Contains psychometric weighting factors for composite Cognitive Quotient (CQ).
 */
public enum Domain {
    WM(0.35, "Working Memory"),
    EF(0.40, "Executive Function"),
    VR(0.25, "Verbal Recall");

    private final double weight;
    private final String label;

    Domain(double weight, String label) {
        this.weight = weight;
        this.label = label;
    }

    public double weight() {
        return weight;
    }

    public String label() {
        return label;
    }
}
