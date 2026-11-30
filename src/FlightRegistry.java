import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public class FlightRegistry {
    public static final long P = 2147483647L;
    private static final Flight DELETED = new Flight("#deleted#", "", "", "", "", 0, 1, 1);

    private final long a;
    private final long b;
    private Flight[] table;
    private int m;
    private int count = 0;
    private int tombstones = 0;
    private int collisions = 0;
    private int resizes = 0;
    private int lastProbes = 0;
    public double maxLoad = 0.5;
    public boolean resizeEnabled = true;
    public boolean trace = false;

    public FlightRegistry() {
        this(11, 310);
    }

    public FlightRegistry(int size, long seed) {
        Random rng = new Random(seed);
        a = 1 + rng.nextInt((int) P - 1);
        b = rng.nextInt((int) P);
        m = size;
        table = new Flight[m];
    }

    public static long encode(String id) {
        long x = 0;
        for (int i = 0; i < id.length(); i++) {
            x = (x * 131 + id.charAt(i)) % P;
        }
        return x;
    }

    public int hash(String id) {
        return (int) (((a * encode(id) + b) % P) % m);
    }

    public Flight find(String id) {
        lastProbes = 0;
        int h = hash(id);
        for (int i = 0; i < m; i++) {
            int slot = (h + i) % m;
            lastProbes++;
            if (trace) {
                System.out.println("  probe " + lastProbes + ": slot " + slot);
            }
            Flight f = table[slot];
            if (f == null) {
                return null;
            }
            if (f != DELETED && f.id.equals(id)) {
                return f;
            }
        }
        return null;
    }

    public boolean insert(Flight f) {
        if (find(f.id) != null) {
            return false;
        }
        if (resizeEnabled && (count + tombstones + 1) / (double) m > maxLoad) {
            resize();
        }
        int h = hash(f.id);
        lastProbes = 0;
        for (int i = 0; i < m; i++) {
            int slot = (h + i) % m;
            lastProbes++;
            if (table[slot] == null || table[slot] == DELETED) {
                if (table[slot] == DELETED) {
                    tombstones--;
                }
                table[slot] = f;
                count++;
                return true;
            }
            collisions++;
        }
        return false;
    }

    public boolean delete(String id) {
        int h = hash(id);
        for (int i = 0; i < m; i++) {
            int slot = (h + i) % m;
            if (table[slot] == null) {
                return false;
            }
            if (table[slot] != DELETED && table[slot].id.equals(id)) {
                table[slot] = DELETED;
                count--;
                tombstones++;
                return true;
            }
        }
        return false;
    }

    private void resize() {
        List<Flight> old = all();
        m = nextPrime(2 * m + 1);
        table = new Flight[m];
        count = 0;
        tombstones = 0;
        resizes++;
        for (Flight f : old) {
            insert(f);
        }
    }

    public List<Flight> all() {
        List<Flight> list = new ArrayList<>();
        for (Flight f : table) {
            if (f != null && f != DELETED) {
                list.add(f);
            }
        }
        return list;
    }

    public int size() {
        return count;
    }

    public int capacity() {
        return m;
    }

    public int getLastProbes() {
        return lastProbes;
    }

    public int getCollisions() {
        return collisions;
    }

    public int getResizes() {
        return resizes;
    }

    public int getTombstones() {
        return tombstones;
    }

    public double loadFactor() {
        return count / (double) m;
    }

    public String stats() {
        return String.format("flights=%d  m=%d  load=%.3f  collisions=%d  tombstones=%d  resizes=%d  p=%d  a=%d  b=%d",
                count, m, loadFactor(), collisions, tombstones, resizes, P, a, b);
    }

    private static boolean isPrime(int x) {
        if (x < 2) {
            return false;
        }
        for (int i = 2; (long) i * i <= x; i++) {
            if (x % i == 0) {
                return false;
            }
        }
        return true;
    }

    private static int nextPrime(int x) {
        while (!isPrime(x)) {
            x++;
        }
        return x;
    }
}
