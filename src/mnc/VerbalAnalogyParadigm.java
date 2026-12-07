package mnc;

import core.*;
import java.util.*;
import java.util.random.RandomGenerator;

/**
 * Stage 18: Semantic Verbal Analogy Reasoning (A : B :: C : ?).
 * Evaluates relational semantic reasoning and vocabulary mapping.
 */
public class VerbalAnalogyParadigm extends MncAptitudeParadigm {

    private static final String[][] ANALOGIES = {
            {"Algorithm : Code  ::  Blueprint : ?", "Building", "Building,Paint,Hammer,Bridge"},
            {"Neuron : Brain  ::  Transistor : ?", "Processor", "Processor,Cable,Battery,Screen"},
            {"Clock : Time  ::  Thermometer : ?", "Temperature", "Temperature,Weather,Mercury,Heat"},
            {"Compiler : Error  ::  Shield : ?", "Attack", "Attack,Sword,Armor,Castle"},
            {"Index : Book  ::  Directory : ?", "Files", "Files,Paper,Ink,Library"},
            {"Encryption : Privacy  ::  Firewall : ?", "Security", "Security,Flame,Router,Speed"},
            {"Hypothesis : Experiment  ::  Theory : ?", "Proof", "Proof,Guess,Book,Lab"},
            {"Compass : Direction  ::  Radar : ?", "Location", "Location,Ocean,Cloud,Signal"}
    };
    private final int totalTrials;
    private final RandomGenerator rng;

    public VerbalAnalogyParadigm(double scale, RandomGenerator rng) {
        super(ParadigmId.VERBAL_ANALOGY, "Verbal Reasoning");
        this.totalTrials = Math.max(4, (int) Math.round(8 * scale));
        this.rng = rng;
    }

    @Override
    public String instructions() {
        return "Complete the verbal analogy by selecting the option that matches the relationship.";
    }

    @Override
    protected void refill(int block) {
        if (block > 1) return;
        List<Integer> order = new ArrayList<>();
        for (int i = 0; i < ANALOGIES.length; i++) order.add(i);
        Collections.shuffle(order, new Random(rng.nextLong()));

        for (int t = 0; t < Math.min(totalTrials, order.size()); t++) {
            String[] item = ANALOGIES[order.get(t)];
            List<String> opts = new ArrayList<>(Arrays.asList(item[2].split(",")));
            Collections.shuffle(opts, new Random(rng.nextLong()));
            pendingTrials.add(new Trial.Builder(id)
                    .condition("SEMANTIC_RELATION")
                    .caption("Complete the Analogy")
                    .stimulus(item[0])
                    .options(opts)
                    .correct(item[1])
                    .timeoutMs(12000)
                    .build());
        }
    }
}
