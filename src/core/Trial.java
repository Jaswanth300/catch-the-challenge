package core;

import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Immutable trial descriptor passed to the psychometric presentation pipeline.
 * Fully thread-safe.
 */
public record Trial(
        ParadigmId paradigm,
        String condition,
        String caption,
        String stimulus,
        String inkHex,
        int gridSize,
        List<Integer> lit,
        List<Integer> noise,
        Integer probe,
        List<String> options,
        String correct,
        long exposureMs,
        long timeoutMs,
        boolean textEntry,
        boolean redSignal,
        int toneHz
) {
    public Trial {
        Objects.requireNonNull(paradigm, "paradigm cannot be null");
        condition = (condition == null) ? "DEFAULT" : condition;
        caption = (caption == null) ? "" : caption;
        stimulus = (stimulus == null) ? "" : stimulus;
        inkHex = (inkHex == null) ? "#ECEFF4" : inkHex;
        lit = (lit == null) ? List.of() : List.copyOf(lit);
        noise = (noise == null) ? List.of() : List.copyOf(noise);
        options = (options == null) ? List.of() : List.copyOf(options);
        correct = (correct == null) ? "" : correct;
    }

    public static Trial passive(ParadigmId paradigm, String caption, String message) {
        return new Builder(paradigm)
                .condition("INFO")
                .caption(caption)
                .stimulus(message)
                .timeoutMs(0) // 0 implies advance on user action (e.g. Enter / Click)
                .options(List.of("Continue"))
                .correct("Continue")
                .build();
    }

    public static class Builder {
        private final ParadigmId paradigm;
        private String condition = "DEFAULT";
        private String caption = "";
        private String stimulus = "";
        private String inkHex = "#ECEFF4";
        private int gridSize = 0;
        private List<Integer> lit = Collections.emptyList();
        private List<Integer> noise = Collections.emptyList();
        private Integer probe = null;
        private List<String> options = Collections.emptyList();
        private String correct = "";
        private long exposureMs = 0;
        private long timeoutMs = 0;
        private boolean textEntry = false;
        private boolean redSignal = false;
        private int toneHz = 0;

        public Builder(ParadigmId paradigm) {
            this.paradigm = Objects.requireNonNull(paradigm);
        }

        public Builder condition(String condition) {
            this.condition = condition;
            return this;
        }

        public Builder caption(String caption) {
            this.caption = caption;
            return this;
        }

        public Builder stimulus(String stimulus) {
            this.stimulus = stimulus;
            return this;
        }

        public Builder inkHex(String inkHex) {
            this.inkHex = inkHex;
            return this;
        }

        public Builder gridSize(int gridSize) {
            this.gridSize = gridSize;
            return this;
        }

        public Builder lit(List<Integer> lit) {
            this.lit = lit;
            return this;
        }

        public Builder noise(List<Integer> noise) {
            this.noise = noise;
            return this;
        }

        public Builder probe(Integer probe) {
            this.probe = probe;
            return this;
        }

        public Builder options(List<String> options) {
            this.options = options;
            return this;
        }

        public Builder correct(String correct) {
            this.correct = correct;
            return this;
        }

        public Builder exposureMs(long exposureMs) {
            this.exposureMs = exposureMs;
            return this;
        }

        public Builder timeoutMs(long timeoutMs) {
            this.timeoutMs = timeoutMs;
            return this;
        }

        public Builder textEntry(boolean textEntry) {
            this.textEntry = textEntry;
            return this;
        }

        public Builder redSignal(boolean redSignal) {
            this.redSignal = redSignal;
            return this;
        }

        public Builder toneHz(int toneHz) {
            this.toneHz = toneHz;
            return this;
        }

        public Trial build() {
            return new Trial(
                    paradigm, condition, caption, stimulus, inkHex,
                    gridSize, lit, noise, probe, options, correct,
                    exposureMs, timeoutMs, textEntry, redSignal, toneHz
            );
        }
    }
}
