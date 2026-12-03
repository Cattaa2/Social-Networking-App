package util.observer;

import util.events.Event;

/**
 * Interface for objects that can be observed by {@link Observer} instances.
 *
 * @param <E> the type of event broadcast to observers
 */
public interface Observer<E extends Event> {
    void update(E e);
}
