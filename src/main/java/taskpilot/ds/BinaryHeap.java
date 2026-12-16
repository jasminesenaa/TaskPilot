package taskpilot.ds;

import java.util.Arrays;
import java.util.Comparator;

/**
 * Array-based binary min-heap. The item the comparator ranks first sits at index 0.
 * For index i: parent = (i - 1) / 2, children = 2i + 1 and 2i + 2.
 * add and poll are O(log n); isEmpty is O(1).
 */
public final class BinaryHeap<T> implements PriorityQueueADT<T> {
    private final Comparator<? super T> order;
    private Object[] items = new Object[16];
    private int size;

    public BinaryHeap(Comparator<? super T> order) {
        this.order = order;
    }

    @Override
    public void add(T item) {
        if (size == items.length) items = Arrays.copyOf(items, size * 2);
        items[size] = item;
        siftUp(size++);
    }

    @Override
    public T poll() {
        if (size == 0) return null;
        T first = at(0);
        items[0] = items[--size];
        items[size] = null;
        siftDown(0);
        return first;
    }

    @Override
    public boolean isEmpty() { return size == 0; }

    private void siftUp(int i) {
        while (i > 0) {
            int parent = (i - 1) / 2;
            if (order.compare(at(i), at(parent)) >= 0) return;
            swap(i, parent);
            i = parent;
        }
    }

    private void siftDown(int i) {
        while (2 * i + 1 < size) {
            int child = 2 * i + 1;
            if (child + 1 < size && order.compare(at(child + 1), at(child)) < 0) child++;
            if (order.compare(at(child), at(i)) >= 0) return;
            swap(i, child);
            i = child;
        }
    }

    private void swap(int a, int b) {
        Object tmp = items[a];
        items[a] = items[b];
        items[b] = tmp;
    }

    @SuppressWarnings("unchecked")
    private T at(int i) { return (T) items[i]; }
}
