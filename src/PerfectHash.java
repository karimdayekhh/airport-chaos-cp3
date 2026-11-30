import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;

public class PerfectHash {
    public static final long P = 1000003L;
    public static final int[] RULE_IDS = {101, 107, 113, 127, 131, 149, 157, 163, 173, 181,
            193, 211, 223, 227, 239, 251, 263, 269, 277, 283};

    private final Random rng;
    private final int m;
    private long a;
    private long b;
    private long[] a2;
    private long[] b2;
    private int[][] tables;
    private List<List<Integer>> buckets;
    private int level1Tries = 0;
    private int[] level2Tries;

    public PerfectHash(int[] keys, long seed) {
        rng = new Random(seed);
        m = keys.length;
        buildLevelOne(keys);
        buildLevelTwo();
    }

    private static int hash(long k, long a, long b, int size) {
        return (int) (((a * k + b) % P) % size);
    }

    private void buildLevelOne(int[] keys) {
        while (true) {
            level1Tries++;
            a = 1 + rng.nextInt((int) P - 1);
            b = rng.nextInt((int) P);
            buckets = new ArrayList<>();
            for (int i = 0; i < m; i++) {
                buckets.add(new ArrayList<>());
            }
            for (int k : keys) {
                buckets.get(hash(k, a, b, m)).add(k);
            }
            long space = 0;
            for (List<Integer> bucket : buckets) {
                space += (long) bucket.size() * bucket.size();
            }
            if (space <= 4L * keys.length) {
                return;
            }
        }
    }

    private void buildLevelTwo() {
        a2 = new long[m];
        b2 = new long[m];
        tables = new int[m][];
        level2Tries = new int[m];
        for (int i = 0; i < m; i++) {
            List<Integer> bucket = buckets.get(i);
            int size = bucket.size() * bucket.size();
            tables[i] = new int[size];
            if (size == 0) {
                continue;
            }
            boolean ok = false;
            while (!ok) {
                level2Tries[i]++;
                a2[i] = 1 + rng.nextInt((int) P - 1);
                b2[i] = rng.nextInt((int) P);
                Arrays.fill(tables[i], -1);
                ok = true;
                for (int k : bucket) {
                    int j = hash(k, a2[i], b2[i], size);
                    if (tables[i][j] != -1) {
                        ok = false;
                        break;
                    }
                    tables[i][j] = k;
                }
            }
        }
    }

    public boolean contains(int key) {
        if (key < 0) {
            return false;
        }
        int i = hash(key, a, b, m);
        int size = tables[i].length;
        return size > 0 && tables[i][hash(key, a2[i], b2[i], size)] == key;
    }

    public int storage() {
        int total = m;
        for (int[] t : tables) {
            total += t.length;
        }
        return total;
    }

    public void print() {
        System.out.println("Level 1: m=" + m + " a=" + a + " b=" + b + " p=" + P + " tries=" + level1Tries);
        for (int i = 0; i < m; i++) {
            if (buckets.get(i).isEmpty()) {
                continue;
            }
            int s = buckets.get(i).size();
            System.out.printf("  bucket %2d: keys=%s  s=%d  table=%d  a=%d b=%d  tries=%d%n",
                    i, buckets.get(i), s, s * s, a2[i], b2[i], level2Tries[i]);
        }
        System.out.println("Total storage: " + storage() + " slots for " + RULE_IDS.length + " keys");
    }
}
