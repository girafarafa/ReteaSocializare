package utils.observer;

/**
 * Base interface providing observer registration and notification capabilities.
 * Interfata care permite tuturor observerelor sa vada continutul dupa modificari
 * @param <E> the type of event data sent to observers
 */

public interface Observable<E> {
    /**
     * Registers an observer to receive future change notifications.
     *
     * @param e the {@link Observer} instance to register
     */
    void addObserver(Observer<E> e);

    /**
     * Unregisters an existing observer so it no longer receives notifications.
     *
     * @param e the {@link Observer} instance to remove
     */
    void removeObserver(Observer<E> e);

    /**
     * Broadcasts the specified event to all currently registered observers.
     *
     * @param t the event payload sent to each observer
     */
    void notifyObservers(E t);
}