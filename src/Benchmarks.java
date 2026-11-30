import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Random;

public class Benchmarks {
    private static final int REPEATS = 5;

    public static void main(String[] args) {
        runAll();
    }

    public static void runAll() {
        System.out.println("Java " + System.getProperty("java.version") + " on " + System.getProperty("os.name")
                + ", " + Runtime.getRuntime().availableProcessors() + " cores");
        System.out.println("Median of " + REPEATS + " runs after one warm-up run\n");
        hashLoadFactor();
        bstInsertOrder();
        sorting();
        matrices();
    }

    private static double median(Runnable job) {
        job.run();
        long[] times = new long[REPEATS];
        for (int i = 0; i < REPEATS; i++) {
            long t = System.nanoTime();
            job.run();
            times[i] = System.nanoTime() - t;
        }
        Arrays.sort(times);
        return times[REPEATS / 2] / 1e6;
    }

    private static List<Flight> makeFlights(int n, long seed) {
        Random rng = new Random(seed);
        List<Flight> list = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            String id = "F" + (100000 + rng.nextInt(900000)) + "_" + i;
            list.add(new Flight(id, "XX", "AAA", "BBB", "R1", 10L * i, 10L * i + 5, 1 + rng.nextInt(3)));
        }
        return list;
    }

    private static void hashLoadFactor() {
        System.out.println("1) Hash table: average probes per successful FIND (no resizing)");
        System.out.println("   load   avg probes");
        int m = 10007;
        for (double load : new double[]{0.1, 0.3, 0.5, 0.7, 0.9}) {
            FlightRegistry reg = new FlightRegistry(m, 310);
            reg.resizeEnabled = false;
            List<Flight> flights = makeFlights((int) (m * load), 1);
            for (Flight f : flights) {
                reg.insert(f);
            }
            long total = 0;
            for (Flight f : flights) {
                reg.find(f.id);
                total += reg.getLastProbes();
            }
            System.out.printf("   %.1f    %.2f%n", load, total / (double) flights.size());
        }
        System.out.println();
    }

    private static void bstInsertOrder() {
        System.out.println("2) BST: insert n flights in sorted vs shuffled order");
        System.out.println("   n       sorted ms  height   shuffled ms  height");
        for (int n : new int[]{1000, 2000, 4000, 8000}) {
            List<Flight> sorted = makeFlights(n, 2);
            List<Flight> shuffled = new ArrayList<>(sorted);
            Collections.shuffle(shuffled, new Random(7));
            RunwayBST[] last = new RunwayBST[2];
            double t1 = median(() -> last[0] = build(sorted));
            double t2 = median(() -> last[1] = build(shuffled));
            System.out.printf("   %-7d %9.2f  %6d   %11.2f  %6d%n", n, t1, last[0].height(), t2, last[1].height());
        }
        System.out.println();
    }

    private static RunwayBST build(List<Flight> flights) {
        RunwayBST tree = new RunwayBST("R1");
        for (Flight f : flights) {
            tree.insert(f);
        }
        return tree;
    }

    private static void sorting() {
        System.out.println("3) Sorting: counting sort (priority), radix sort (id), library sort baseline");
        System.out.println("   n         counting ms   radix ms   Collections.sort ms");
        for (int n : new int[]{10000, 100000, 1000000}) {
            List<Flight> flights = makeFlights(n, 3);
            double t1 = median(() -> Sorting.sortByPriority(flights));
            double t2 = median(() -> Sorting.sortById(flights, false));
            double t3 = median(() -> {
                List<Flight> copy = new ArrayList<>(flights);
                Collections.sort(copy, (x, y) -> x.id.compareTo(y.id));
            });
            System.out.printf("   %-9d %11.2f %10.2f %20.2f%n", n, t1, t2, t3);
        }
        System.out.println();
    }

    private static void matrices() {
        System.out.println("4) Matrix multiplication: classical vs Strassen (cutoff " + MatrixMult.CUTOFF + ")");
        System.out.println("   n      classical ms   strassen ms   equal");
        Random rng = new Random(4);
        for (int n : new int[]{16, 32, 64, 128, 256}) {
            long[][] a = new long[n][n];
            for (int i = 0; i < n; i++) {
                for (int j = 0; j < n; j++) {
                    a[i][j] = rng.nextInt(10);
                }
            }
            double t1 = median(() -> MatrixMult.classical(a, a));
            double t2 = median(() -> MatrixMult.strassen(a, a));
            boolean ok = MatrixMult.same(MatrixMult.classical(a, a), MatrixMult.strassen(a, a));
            System.out.printf("   %-6d %12.2f %13.2f   %s%n", n, t1, t2, ok);
        }
        System.out.println();
    }
}
