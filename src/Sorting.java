import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Function;
import java.util.function.ToIntFunction;

public class Sorting {
    @SuppressWarnings("unchecked")
    public static <T> List<T> countingSort(List<T> items, ToIntFunction<T> key, int k) {
        int[] count = new int[k];
        for (T item : items) {
            count[key.applyAsInt(item)]++;
        }
        for (int d = 1; d < k; d++) {
            count[d] += count[d - 1];
        }
        Object[] out = new Object[items.size()];
        for (int j = items.size() - 1; j >= 0; j--) {
            T item = items.get(j);
            int d = key.applyAsInt(item);
            count[d]--;
            out[count[d]] = item;
        }
        List<T> result = new ArrayList<>();
        for (Object o : out) {
            result.add((T) o);
        }
        return result;
    }

    public static List<Flight> sortByPriority(List<Flight> flights) {
        return countingSort(flights, f -> f.priority, 4);
    }

    public static <T> List<T> radixSort(List<T> items, Function<T, String> text, boolean trace) {
        int width = 0;
        for (T item : items) {
            width = Math.max(width, text.apply(item).length());
        }
        List<T> result = new ArrayList<>(items);
        for (int pos = width - 1; pos >= 0; pos--) {
            final int p = pos;
            result = countingSort(result, item -> charAt(text.apply(item), p), 256);
            if (trace) {
                System.out.println("  pass on character " + pos + ": " + preview(result, text));
            }
        }
        return result;
    }

    private static int charAt(String s, int pos) {
        if (pos >= s.length()) {
            return 0;
        }
        return Math.min(s.charAt(pos), 255);
    }

    private static <T> String preview(List<T> items, Function<T, String> text) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < Math.min(8, items.size()); i++) {
            sb.append(text.apply(items.get(i))).append(' ');
        }
        return sb + "...";
    }

    public static List<Flight> sortById(List<Flight> flights, boolean trace) {
        return radixSort(flights, f -> f.id, trace);
    }

    public static <T> List<T> insertionSort(List<T> items, Comparator<T> cmp) {
        List<T> list = new ArrayList<>(items);
        for (int i = 1; i < list.size(); i++) {
            T current = list.get(i);
            int j = i - 1;
            while (j >= 0 && cmp.compare(list.get(j), current) > 0) {
                list.set(j + 1, list.get(j));
                j--;
            }
            list.set(j + 1, current);
        }
        return list;
    }
}
