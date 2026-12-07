package core;

/**
 * Functional factory for generating parameterized psychometric stimuli.
 *
 * @param <T> Stimulus representation type.
 */
@FunctionalInterface
public interface StimulusFactory<T> {
    T create(int level);
}
