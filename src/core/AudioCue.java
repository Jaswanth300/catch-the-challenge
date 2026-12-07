package core;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.SourceDataLine;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Thread-safe auditory stimulus synthesizer.
 * Generates pure sine wave audio cues off the UI thread via Java 21 Virtual Threads.
 * Swallows audio device exceptions gracefully on headless or muted environments.
 */
public final class AudioCue {

    private static final ExecutorService AUDIO_EXECUTOR =
            Executors.newVirtualThreadPerTaskExecutor();

    private AudioCue() {}

    /**
     * Synthesizes and plays a pure sine tone asynchronously.
     *
     * @param freqHz Tone frequency in Hertz (e.g. 440Hz for A4, 880Hz for A5).
     * @param durationMs Duration in milliseconds.
     */
    public static void playTone(int freqHz, int durationMs) {
        if (freqHz <= 0 || durationMs <= 0) return;

        AUDIO_EXECUTOR.submit(() -> {
            try {
                float sampleRate = 44100f;
                byte[] buf = new byte[(int) (sampleRate * (durationMs / 1000.0))];
                for (int i = 0; i < buf.length; i++) {
                    double angle = 2.0 * Math.PI * i / (sampleRate / freqHz);
                    // Apply smooth 5ms attack/decay envelope to prevent speaker popping
                    double envelope = 1.0;
                    int rampSamples = (int) (sampleRate * 0.005);
                    if (i < rampSamples) {
                        envelope = (double) i / rampSamples;
                    } else if (i > buf.length - rampSamples) {
                        envelope = (double) (buf.length - i) / rampSamples;
                    }
                    buf[i] = (byte) (Math.sin(angle) * 110.0 * envelope);
                }

                AudioFormat format = new AudioFormat(sampleRate, 8, 1, true, false);
                try (SourceDataLine sdl = AudioSystem.getSourceDataLine(format)) {
                    sdl.open(format);
                    sdl.start();
                    sdl.write(buf, 0, buf.length);
                    sdl.drain();
                }
            } catch (Throwable ignored) {
                // Audio device unavailable or headless server - fail silently
            }
        });
    }
}
