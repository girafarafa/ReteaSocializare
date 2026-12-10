package utils.observer;

/**
 * Interfata care permite actualizarea mai multor ferestre dupa modificari.
 *
 * @param <E> the type of event data sent with the notification
 */
public interface Observer<E> {

    /**
     * Invoked by an {@link Observable} subject whenever a state change occurs.
     *
     * @param event the event describing the change
     */
    void update(E event);
}