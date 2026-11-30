import java.util.List;

public class Analysis {
    public static final int BUCKETS = 288;

    public static long dayStart(List<Flight> flights) {
        long min = Long.MAX_VALUE;
        for (Flight f : flights) {
            min = Math.min(min, f.origStart);
        }
        return min / 1440 * 1440;
    }

    public static int[] loads(List<Flight> flights, long day) {
        int[] load = new int[BUCKETS];
        for (Flight f : flights) {
            long i = (f.origStart - day) / 5;
            boolean disrupted = f.status.equals("DELAYED") || f.status.equals("CANCELLED");
            if (i >= 0 && i < BUCKETS && disrupted) {
                load[(int) i]++;
            }
        }
        return load;
    }

    public static long[] maxSubarray(int[] a, int low, int high) {
        if (low == high) {
            return new long[]{low, high, a[low]};
        }
        int mid = (low + high) / 2;
        long[] left = maxSubarray(a, low, mid);
        long[] right = maxSubarray(a, mid + 1, high);
        long[] cross = maxCrossing(a, low, mid, high);
        if (left[2] >= right[2] && left[2] >= cross[2]) {
            return left;
        }
        if (right[2] >= cross[2]) {
            return right;
        }
        return cross;
    }

    private static long[] maxCrossing(int[] a, int low, int mid, int high) {
        long leftSum = Long.MIN_VALUE;
        long sum = 0;
        int maxLeft = mid;
        for (int i = mid; i >= low; i--) {
            sum += a[i];
            if (sum > leftSum) {
                leftSum = sum;
                maxLeft = i;
            }
        }
        long rightSum = Long.MIN_VALUE;
        sum = 0;
        int maxRight = mid + 1;
        for (int j = mid + 1; j <= high; j++) {
            sum += a[j];
            if (sum > rightSum) {
                rightSum = sum;
                maxRight = j;
            }
        }
        return new long[]{maxLeft, maxRight, leftSum + rightSum};
    }

    public static long[] bruteForce(int[] a) {
        long[] best = {0, 0, a[0]};
        for (int i = 0; i < a.length; i++) {
            long sum = 0;
            for (int j = i; j < a.length; j++) {
                sum += a[j];
                if (sum > best[2]) {
                    best = new long[]{i, j, sum};
                }
            }
        }
        return best;
    }

    public static void analyze(List<Flight> flights) {
        if (flights.isEmpty()) {
            System.out.println("No flights loaded.");
            return;
        }
        long day = dayStart(flights);
        int[] load = loads(flights, day);
        long[] r = maxSubarray(load, 0, load.length - 1);
        long[] check = bruteForce(load);
        if (r[2] == 0) {
            System.out.println("No disrupted flights on " + Flight.toText(day).substring(0, 10) + " (total = 0)");
        } else {
            System.out.printf("Max disruption: buckets %d..%d  (%s to %s)  total = %d%n", r[0], r[1],
                    Flight.toText(day + 5 * r[0]), Flight.toText(day + 5 * (r[1] + 1)), r[2]);
        }
        System.out.println("O(n^2) check total = " + check[2] + (check[2] == r[2] ? "  (match)" : "  (MISMATCH)"));
    }
}
