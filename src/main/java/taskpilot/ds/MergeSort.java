package taskpilot.ds;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Recursive, stable merge sort: O(n log n) time, O(n) extra space. */
public final class MergeSort {
    private MergeSort() { }

    /** Sorts the list in place. */
    public static <T> void sort(List<T> list, Comparator<? super T> order) {
        if (list.size() < 2) return;
        int mid = list.size() / 2;
        List<T> left = new ArrayList<>(list.subList(0, mid));
        List<T> right = new ArrayList<>(list.subList(mid, list.size()));
        sort(left, order);
        sort(right, order);
        merge(left, right, list, order);
    }

    private static <T> void merge(List<T> left, List<T> right, List<T> out, Comparator<? super T> order) {
        int l = 0, r = 0;
        for (int i = 0; i < out.size(); i++) {
            // "<= 0" takes from the left on a tie, which keeps the sort stable.
            boolean takeLeft = r == right.size()
                    || (l < left.size() && order.compare(left.get(l), right.get(r)) <= 0);
            out.set(i, takeLeft ? left.get(l++) : right.get(r++));
        }
    }
}
