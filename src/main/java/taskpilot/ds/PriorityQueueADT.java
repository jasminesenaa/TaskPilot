package taskpilot.ds;

/** Abstract data type: items always come out in priority order. */
public interface PriorityQueueADT<T> {
    void add(T item);

    /** Removes and returns the first item, or null if empty. */
    T poll();

    boolean isEmpty();
}
