package core;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;

/**
 * High-throughput, asynchronously decoupled event bus for cognitive assessment events.
 * Guarantees strict chronological delivery order via a dedicated single virtual thread.
 */
public class EventBus implements AutoCloseable {

    public sealed interface CognitiveEvent permits
            TrialStartedEvent, ResponseSubmittedEvent, SessionCompletedEvent {}

    public record TrialStartedEvent(Trial trial, long onsetNanos) implements CognitiveEvent {}
    public record ResponseSubmittedEvent(TrialRecord record) implements CognitiveEvent {}
    public record SessionCompletedEvent(SessionSummary summary) implements CognitiveEvent {}

    private final ExecutorService dispatcher;
    private final List<Consumer<CognitiveEvent>> subscribers = new CopyOnWriteArrayList<>();

    public EventBus() {
        this.dispatcher = Executors.newSingleThreadExecutor(Thread.ofVirtual().factory());
    }

    public void subscribe(Consumer<CognitiveEvent> consumer) {
        subscribers.add(consumer);
    }

    public void unsubscribe(Consumer<CognitiveEvent> consumer) {
        subscribers.remove(consumer);
    }

    /**
     * Non-blocking event submission. Dispatch is offloaded to the virtual thread.
     */
    public void publish(CognitiveEvent event) {
        if (event == null || dispatcher.isShutdown()) return;
        dispatcher.submit(() -> {
            for (Consumer<CognitiveEvent> subscriber : subscribers) {
                try {
                    subscriber.accept(event);
                } catch (Throwable t) {
                    System.err.println("Uncaught exception in EventBus subscriber: " + t.getMessage());
                }
            }
        });
    }

    @Override
    public void close() {
        dispatcher.shutdown();
        try {
            if (!dispatcher.awaitTermination(300, TimeUnit.MILLISECONDS)) {
                dispatcher.shutdownNow();
            }
        } catch (InterruptedException e) {
            dispatcher.shutdownNow();
            Thread.currentThread().interrupt();
        }
    }
}
