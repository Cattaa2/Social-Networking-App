package util.events;

/**
 * Generic event representing an add, update, or delete operation on an entity.
 *
 * @param <E> the type of the affected entity
 */
public class EntityChangeEvent<E> implements Event {
    private final ChangeEventType type;
    private final E data;
    private E oldData;

    public EntityChangeEvent(ChangeEventType type, E data) {
        this.type = type;
        this.data = data;
    }

    public EntityChangeEvent(ChangeEventType type, E data, E oldData) {
        this.type = type;
        this.data = data;
        this.oldData = oldData;
    }

    public ChangeEventType getType() {
        return type;
    }

    public E getData() {
        return data;
    }

    public E getOldData() {
        return oldData;
    }
}
