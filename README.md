# CATCH THE CHALLENGE: A Java-Based Cognitive Skills and Brain Training Game

**Course Code:** CSA0921 — Programming in Java  
**Academic Session:** September / December 2026  
**Institution:** SIMATS School of Engineering  
**Faculty Guide:** N. Vijayaragavan (Slot C)  
**Capstone Team:** 5  

---

## 👥 Team Allocations & Attributions

| Register No. | Student Name | Module Title | Package | Key Cognitive Paradigms & Mathematical Focus |
|:---|:---|:---|:---|:---|
| **192472045** | **A. Reddy Prasad** | **Working Memory Engine** | `workingmemory` | Spatial Matrix Retention, Cowan's $K$ Capacity, Distractor Filtering, Dual-Task Operation Span (O-Span), Dual N-Back Updating |
| **192424300** | **Naga Jaswanth B** | **Executive Function Engine** | `executivefunction` | Stroop Color-Word Interference ($\Delta RT$), Alternating-Runs Task-Switching (Switch Cost & Mixing Cost), Eriksen Flanker & Go/No-Go Motor Impulse Inhibition |
| **192425205** | **B Yeswanth Obul Reddy** | **Verbal Recall Engine** | `verbalrecall` | 26-ary Prefix Tree (Trie) Lexical Indexing, Timed Combinatorial Anagram Fluency (WPM), Delayed Cued Recall with Retroactive Math Interference & Semantic Lure Intrusion Modeling |

---

## 🏛️ System Architecture

```
                                  +-------------------------------------------------------------+
                                  |                           ui.App                            |
                                  |  - Non-Reparenting WM Relaunch Guard (_JAVA_AWT_WM_...)      |
                                  |  - High-DPI & Text Antialiasing Enforcer                    |
                                  |  - Cross-Platform Metal Look-and-Feel Setup                 |
                                  +------------------------------+------------------------------+
                                                                 |
                                                          ui.MainFrame
                                           (CardLayout: HOME <---> GAME <---> RESULTS)
                                                                 |
                                     +---------------------------+---------------------------+
                                     |                                                       |
                             ui.HomePanel                                            ui.GamePanel
                    - Candidate Registration                               - High-Precision MVC Loop
                    - Quick-Mode Checkbox (50% scale)                      - Stimulus Onset Stamping via paintImmediately
                    - Module Cards & Battery Launcher                      - AtomicReference<Trial> Stale Timer Guard
                                     |                                                       |
                      ui.ParadigmRegistry.create()                          core.PrecisionClock.scheduleAt()
                                     |                                (Hybrid: ScheduledExecutor + EWMA Spin)
        +----------------------------+----------------------------+                          |
        |                                                         |                          |
        v                                                         v                          v
+-----------------------+                         +-----------------------+   +------------------------------+
| workingmemory (Mod 1) |                         | executivefunction (2) |   |    core.EventBus (Async)     |
| (A. Reddy Prasad)     |                         | (Naga Jaswanth B)     |   | Single Virtual Thread Runner |
+-----------------------+                         +-----------------------+   +--------------+---------------+
| - SpatialMatrix       |                         | - StroopStimulusFact. |                  |
| - OperationSpan       |                         | - StroopParadigm      |                  v
| - DualNBack           |                         | - TaskSwitchParadigm  |      core.DaoFactory (DAO)
+-----------------------+                         | - FlankerGoNoGo       |  - CsvSessionDao (sessions/trials)
        |                                         +-----------------------+  - JdbcSessionDao (SQLite/H2)
        +----------------------------+----------------------------+
                                     |
                                     v
                          +-----------------------+
                          |  verbalrecall (Mod 3) |
                          | (B Yeswanth Obul R.)  |
                          +-----------------------+
                          | - Trie (26-ary tree)  |
                          | - WordBank (350+ lex) |
                          | - AnagramFluency      |
                          | - DelayedRecall       |
                          +-----------+-----------+
                                      |
                                      v
                          +-----------------------+
                          |  analytics.ScoreCard  |
                          | - Psychometrics Math  |
                          | - DescriptiveStats    |
                          | - RadarChart (5-Axis) |
                          | - BoxWhiskerChart     |
                          +-----------------------+
```

---

## 🔬 Cognitive Paradigms & Mathematical Formulations

### Module 1: Working Memory Engine (`workingmemory`) — A. Reddy Prasad (192472045)
1. **Spatial Memory Matrix (`SpatialMatrixParadigm`):**
   - $5 \times 5$ grid array with adaptive 1-Up/2-Down staircase ($S \in [2, 8]$).
   - Interleaves sensory distractor noise cells and auditory tones (220 Hz).
   - Computes **Cowan's $K$ Formula**:
     $$K = S \times (H - F)$$
     *(Where $S$ is target set size, $H$ is hit rate, and $F$ is false alarm rate).*
2. **Operation Span Dual-Task (`OperationSpanParadigm`):**
   - Central executive arithmetic verification ($a \pm b = c$, 5.5 s budget) interleaved with 900 ms phonological letter encoding.
   - Evaluates Serial Recall Accuracy, Partial Load, and enforces an 85% math accuracy threshold factor:
     $$\text{Score} = \text{RawScore} \times \min\left(1.0, \frac{\text{MathAcc}}{0.85}\right)$$
3. **Dual N-Back Adaptive Updating (`DualNBackParadigm`):**
   - Concurrent spatial $3 \times 3$ grid positions and pitch-coded phonetic consonants (2-Back and 3-Back blocks).
   - Computes Signal Detection Theory sensitivity $d'$ and bias $c$:
     $$d' = Z(\text{HitRate}) - Z(\text{FalseAlarmRate})$$
     $$c = -0.5 \times \left(Z(\text{HitRate}) + Z(\text{FalseAlarmRate})\right)$$

### Module 2: Executive Function Engine (`executivefunction`) — Naga Jaswanth B (192424300)
1. **Stroop Color-Word Interference (`StroopParadigm`):**
   - Sub-millisecond reaction timer evaluating selective attention and prepotent response inhibition:
     $$\Delta RT = \overline{RT}_{\text{incongruent}} - \overline{RT}_{\text{congruent}}$$
   - Deconstructs latency using the **Wagenmakers EZ-Diffusion Model** into drift rate $v$, boundary separation $a$, and non-decision time $T_{er}$.
2. **Alternating-Runs Task-Switching (`TaskSwitchParadigm`):**
   - Rogers & Monsell (1995) paradigm with bivalent letter+digit stimuli across single-task baseline, repeat, and switch trials.
   - Decomposes latency costs:
     $$\text{Switch Cost} = \overline{RT}_{\text{switch}} - \overline{RT}_{\text{repeat}}$$
     $$\text{Mixing Cost} = \overline{RT}_{\text{repeat}} - \overline{RT}_{\text{singleBaseline}}$$
     $$\text{Error Cost} = \text{Accuracy}_{\text{repeat}} - \text{Accuracy}_{\text{switch}}$$
3. **Eriksen Flanker & Go/No-Go Motor Restraint (`FlankerGoNoGoParadigm`):**
   - Flanker arrows (`>>>>>` vs `>><>>`) testing response competition, combined with a 20% probabilistic Red No-Go stop signal ($1200\text{ ms}$ window).
   - Quantifies Commission Errors (impulse failures) and Omission Errors (attention lapses).

### Module 3: Verbal Recall Engine (`verbalrecall`) — B Yeswanth Obul Reddy (192425205)
1. **26-ary Prefix Tree Index (`Trie`):**
   - Pure Java $O(L)$ lexical search, prefix matching, and recursive combinatorial backtracking (`subAnagrams`) with prefix pruning.
2. **Timed Anagram Combinatorial Fluency (`AnagramFluencyParadigm`):**
   - Multi-tier scrambled puzzles (5 to 8 letters) with logarithmic time-decay scoring and hint penalties:
     $$\text{Decay}(t) = \max\left(0.15, 1.0 - \frac{\ln(1 + t)}{\ln(1 + T)}\right)$$
     $$\text{Points} = 10 \times (\text{Length} - 3) \times \text{Decay}(t) \times (1.0 - 0.25 \times \text{Hints})$$
   - Concludes with a 45-second combinatorial sprint measuring Words Per Minute (WPM).
3. **Delayed Cued Recall Protocol (`DelayedRecallParadigm`):**
   - RAVLT-style protocol: 15 s encoding of 12 categorized words $\rightarrow$ 15 s mental arithmetic interference $\rightarrow$ 60 s free recall $\rightarrow$ category-cued retrieval.
   - Automated semantic lure intrusion detection:
     $$\text{Score} = 100 \times \text{clamp}\left(\frac{\text{UnionRecalled}}{12} - 0.06 \times \text{SemanticLures} - 0.03 \times \text{Extraneous}\right)$$

---

## ⏱️ High-Precision Sub-Millisecond Timing Engine

Traditional Java Swing timers (`javax.swing.Timer`) and `Thread.sleep()` suffer from 10–25 ms operating system scheduler jitter and garbage collection pauses. To guarantee psychometric validity:
1. **Hardware Clock:** Built exclusively on `System.nanoTime()`, calibrated at startup to measure CPU call overhead.
2. **Hybrid Delay-Spin Pipeline (`PrecisionClock`):**
   - Schedules coarse wake-up on a max-priority daemon `ScheduledExecutorService` thread early by:
     $$\text{Lead} = \text{SPIN\_BUFFER} + \text{EWMA}(\text{WakeLateness})$$
   - Once awakened in the pre-wake window, executes a high-frequency spin-wait utilizing `Thread.onSpinWait()` until the exact target nanosecond is reached.
3. **Hardware-Level Stimulus Onset Stamping:**
   - In `ui.GamePanel`, stimulus timestamps are recorded immediately following `paintImmediately()`, eliminating queue latency on the Swing Event Dispatch Thread (EDT).
4. **Stale Timer Elimination:**
   - Active trials are tagged with an `AtomicReference<Trial>`. Timeout callbacks verify identity via `compareAndSet(expectedTrial, null)`, rendering delayed OS timers completely harmless.

---

## 🖥️ Linux Wayland & Tiling Compositor Compatibility

On Linux tiling window managers and Wayland compositors (such as **Niri**, **Sway**, **Hyprland**, **bspwm**, and **i3**), Java AWT expects an X11 "reparenting" window manager. Without proper configuration, AWT halts event loops waiting for a `ReparentNotify` event, causing empty white or grey panels.

### Architectural Mitigations Implemented:
1. **Automated Relaunch Guard (`ui.App`):** Checks for `_JAVA_AWT_WM_NONREPARENTING=1` upon startup on Linux. If absent, `App` automatically spawns a child process with this environment variable set before initializing any AWT peers.
2. **Launcher Script (`run.sh`):** Exports `_JAVA_AWT_WM_NONREPARENTING=1`, `AWT_TOOLKIT=XToolkit`, and forwards `$DISPLAY` and `$WAYLAND_DISPLAY`.
3. **Flicker-Free Vector Components:** All custom components (`Surface`, `RoundedPanel`, `FlatButton`, `StimulusPanel`, `RadarChart`, `BoxWhiskerChart`) explicitly fill their backgrounds and do **not** invoke `super.paintComponent()`.
4. **Enforced Metal Look-and-Feel:** Disables buggy Linux GTK theme engines in favor of Java's cross-platform Metal look-and-feel.

---

## 🛠️ Build and Execution Instructions

### Prerequisites
- **Java 21 LTS** or later (`java` and `javac`).

### Automated Build & Test Execution
Run the master build script to compile with `-Xlint:all` (zero warnings), build the executable JAR, and execute the 52-assertion test suite:
```bash
./build.sh
```

### Launching the Interactive GUI Platform
* **Linux / macOS:**
  ```bash
  ./run.sh
  ```
* **Windows:**
  Double-click `run.bat` or run:
  ```cmd
  run.bat
  ```
* **Standalone JAR (Any Platform):**
  ```bash
  java -jar CatchTheChallenge.jar
  ```

### Running Headless Tests Standalone
To execute the autonomous psychometric regression suite without requiring a GUI:
```bash
java -Djava.awt.headless=true -cp bin test.HeadlessSmokeTest
```

---

## 📊 Session Persistence & Data Schema

Session data is automatically persisted off the EDT via `core.EventBus`:
- **`data/sessions.csv`:** Stores session IDs, candidate metadata, Composite CQ scores, percentile ranks, and administered paradigm lists.
- **`data/trials.csv`:** Detailed trial-by-trial psychometric log containing condition names, stimuli, participant answers, target keys, correctness flags, reaction times in milliseconds, timeout indicators, and nanosecond epoch timestamps.
- **Embedded SQL (`JdbcSessionDao`):** Dynamically detects SQLite or H2 drivers on the classpath and synchronizes session logs in an ACID transaction with batched inserts.

---

## 📌 Assumptions & Known Limitations
1. **Auditory Synthesis:** Pure sine wave audio cues are synthesized in memory via `javax.sound.sampled` on Java 21 virtual threads. On headless servers lacking sound devices, audio playback fails silently without interrupting visual testing.
2. **Keyboard Ergonomics:** All paradigms support full keyboard control: numeric keys `1`–`9` select multiple-choice options, Left/Right arrows handle binary choices, and `Enter` submits text entries.
3. **Screen Resolution:** The interface is optimized for displays with resolutions of $1080 \times 720$ and higher. On tiling window managers, windows dynamically resize across all components.
