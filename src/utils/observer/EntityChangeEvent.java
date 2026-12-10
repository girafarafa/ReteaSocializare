package utils.observer;

/**
 * Event emitted by services whenever an entity is added, updated, or deleted.
 */
public class EntityChangeEvent {
    public enum Type {
        USER,
        FRIENDSHIP,
        FRIEND_REQUEST
    }

    private final Type type;

    /**
     * Constructs a new change event for the specified entity type.
     *
     * @param type the {@link Type} of entity that was modified
     */
    public EntityChangeEvent(Type type) {
        this.type = type;
    }

    /**
     * Returns the category of the entity affected by this event.
     *
     * @return the {@link Type} of the modified entity
     */
    public Type getType() {
        return type;
    }
}