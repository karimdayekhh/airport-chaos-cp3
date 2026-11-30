import java.io.FileWriter;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

public class TestRunner {
    private static final String CSV = "data/airport_flights.csv";
    private static int passed = 0;
    private static int failed = 0;

    public static void main(String[] args) throws IOException {
        testCsvParsing();
        testDuplicateIds();
        testMalformedRows();
        testHashCollisionsAndTombstones();
        testResize();
        testBstRootDeletion();
        testPredecessorSuccessor();
        testExactBoundary();
        testDifferentRunways();
        testConflictInsertion();
        testScenarioA();
        testScenarioB();
        testScenarioC();
        testSortingStability();
        testMaxSubarray();
        testStrassen();
        testPerfectHash();
        System.out.println();
        System.out.println(passed + " passed, " + failed + " failed");
        if (failed > 0) {
            System.exit(1);
        }
    }

    private static void check(String name, boolean ok) {
        if (ok) {
            passed++;
        } else {
            failed++;
        }
        System.out.println((ok ? "PASS  " : "FAIL  ") + name);
    }

    private static Flight flight(String id, String runway, String start, String end, int priority) {
        return new Flight(id, "XX", "AAA", "BBB", runway, Flight.toMinutes(start), Flight.toMinutes(end), priority);
    }

    private static String writeCsv(String name, String... rows) throws IOException {
        String path = "data/test_" + name + ".csv";
        try (FileWriter w = new FileWriter(path)) {
            w.write("flight_id,airline,origin,destination,runway,start_time,end_time,priority,status\n");
            for (String r : rows) {
                w.write(r + "\n");
            }
        }
        return path;
    }

    private static AirportSystem fresh() throws IOException {
        AirportSystem s = new AirportSystem();
        s.load(CSV, new ArrayList<>());
        return s;
    }

    private static void testCsvParsing() throws IOException {
        List<String> errors = new ArrayList<>();
        AirportSystem s = new AirportSystem();
        int n = s.load(CSV, errors);
        boolean ok = n > 0 && errors.isEmpty() && s.isConsistent();
        int total = 0;
        for (RunwayBST t : s.getRunways()) {
            total += t.size();
        }
        check("CSV loads with no errors (" + n + " flights)", ok && total == n);
    }

    private static void testDuplicateIds() throws IOException {
        String path = writeCsv("dup",
                "A1,XX,AAA,BBB,R1,2026-11-27 08:00,2026-11-27 08:05,1,SCHEDULED",
                "A1,XX,AAA,BBB,R2,2026-11-27 09:00,2026-11-27 09:05,2,SCHEDULED");
        List<String> errors = new ArrayList<>();
        AirportSystem s = new AirportSystem();
        int n = s.load(path, errors);
        check("duplicate flight_id keeps the first row", n == 1 && errors.size() == 1
                && s.find("A1").runway.equals("R1"));
    }

    private static void testMalformedRows() throws IOException {
        String path = writeCsv("bad",
                "A1,XX,AAA,BBB,R1,2026-11-27 08:00,2026-11-27 08:05,1,SCHEDULED",
                "A2,XX,AAA,BBB,R1,2026-13-45 08:00,2026-11-27 08:05,1,SCHEDULED",
                "A3,XX,AAA,BBB,R1,2026-11-27 09:00,2026-11-27 08:00,1,SCHEDULED",
                "A4,XX,AAA,BBB,R1,2026-11-27 10:00,2026-11-27 10:05,7,SCHEDULED");
        List<String> errors = new ArrayList<>();
        int n = new AirportSystem().load(path, errors);
        check("malformed rows are reported, not loaded", n == 1 && errors.size() == 3);
    }

    private static void testHashCollisionsAndTombstones() {
        FlightRegistry reg = new FlightRegistry(5, 1);
        reg.resizeEnabled = false;
        List<Flight> list = new ArrayList<>();
        for (int i = 0; i < 4; i++) {
            Flight f = flight("K" + i, "R1", "2026-11-27 08:00", "2026-11-27 08:05", 1);
            list.add(f);
            reg.insert(f);
        }
        boolean collided = reg.getCollisions() > 0;
        reg.delete("K0");
        boolean ok = reg.find("K0") == null;
        for (int i = 1; i < 4; i++) {
            ok = ok && reg.find("K" + i) == list.get(i);
        }
        check("collisions happen and tombstones keep later keys reachable", collided && ok
                && reg.getTombstones() == 1);
    }

    private static void testResize() {
        FlightRegistry reg = new FlightRegistry();
        int start = reg.capacity();
        for (int i = 0; i < 500; i++) {
            reg.insert(flight("R" + i, "R1", "2026-11-27 08:00", "2026-11-27 08:05", 1));
        }
        boolean ok = reg.capacity() > start && reg.loadFactor() <= 0.5 && reg.size() == 500;
        for (int i = 0; i < 500; i++) {
            ok = ok && reg.find("R" + i) != null;
        }
        check("table resizes and every key is still found", ok && reg.find("missing") == null);
    }

    private static RunwayBST smallTree() {
        RunwayBST t = new RunwayBST("R1");
        String[] times = {"10:00", "08:00", "12:00", "07:00", "09:00", "11:00", "13:00"};
        for (int i = 0; i < times.length; i++) {
            t.insert(flight("T" + i, "R1", "2026-11-27 " + times[i], "2026-11-27 " + times[i].substring(0, 3) + "05", 1));
        }
        return t;
    }

    private static void testBstRootDeletion() {
        RunwayBST t = smallTree();
        t.delete(Flight.toMinutes("2026-11-27 10:00"), "T0");
        List<Flight> list = t.inorder();
        boolean sorted = true;
        for (int i = 1; i < list.size(); i++) {
            sorted = sorted && list.get(i - 1).start < list.get(i).start;
        }
        check("deleting a root with two children keeps inorder sorted", sorted && list.size() == 6
                && t.search(Flight.toMinutes("2026-11-27 10:00"), "T0") == null);
    }

    private static void testPredecessorSuccessor() {
        RunwayBST t = smallTree();
        long nine = Flight.toMinutes("2026-11-27 09:00");
        long seven = Flight.toMinutes("2026-11-27 07:00");
        long one = Flight.toMinutes("2026-11-27 13:00");
        boolean ok = t.predecessor(nine, "T4").id.equals("T1")
                && t.successor(nine, "T4").id.equals("T0")
                && t.predecessor(seven, "T3") == null
                && t.successor(one, "T6") == null;
        check("predecessor and successor, including min and max", ok);
    }

    private static void testExactBoundary() {
        AirportSystem s = new AirportSystem();
        s.add(flight("A1", "R1", "2026-11-27 09:15", "2026-11-27 09:20", 1));
        String error = s.add(flight("A2", "R1", "2026-11-27 09:20", "2026-11-27 09:25", 1));
        check("flight ending 09:20 does not conflict with one starting 09:20", error == null);
    }

    private static void testDifferentRunways() {
        AirportSystem s = new AirportSystem();
        s.add(flight("A1", "R1", "2026-11-27 09:00", "2026-11-27 09:05", 1));
        String error = s.add(flight("A2", "R2", "2026-11-27 09:00", "2026-11-27 09:05", 1));
        check("same time on different runways is allowed", error == null);
    }

    private static void testConflictInsertion() {
        AirportSystem s = new AirportSystem();
        s.add(flight("A1", "R1", "2026-11-27 09:00", "2026-11-27 09:10", 1));
        String error = s.add(flight("A2", "R1", "2026-11-27 09:05", "2026-11-27 09:15", 1));
        check("overlapping flight is refused and names A1", error != null && error.contains("A1")
                && s.find("A2") == null && s.isConsistent());
    }

    private static void testScenarioA() throws IOException {
        AirportSystem s = fresh();
        long from = Flight.toMinutes("2026-11-27 09:00");
        long to = Flight.toMinutes("2026-11-27 11:00");
        List<Flight> otherBefore = new ArrayList<>();
        for (RunwayBST t : s.getRunways()) {
            if (!t.getName().equals("R1")) {
                otherBefore.addAll(t.inorder());
            }
        }
        List<Crisis.Result> results = Crisis.runwayClosure(s, "R1", from, to);
        boolean ok = s.runway("R1").conflicts(from, to, "").isEmpty() && s.isConsistent();
        for (Crisis.Result r : results) {
            if (r.newStart != null && r.newStart - r.flight.origStart > Crisis.MAX_DELAY) {
                ok = false;
            }
        }
        for (Flight f : otherBefore) {
            if (f.start != f.origStart || !f.status.equals("SCHEDULED")) {
                ok = false;
            }
        }
        check("Scenario A: R1 window cleared, delays <= 120, other runways untouched ("
                + results.size() + " affected)", ok && !results.isEmpty());
    }

    private static void testScenarioB() throws IOException {
        AirportSystem s = fresh();
        Flight em = flight("EM90001", "R1", "2026-11-27 09:00", "2026-11-27 09:05", 1);
        int before = s.runway("R1").size();
        List<Flight> clashes = s.runway("R1").conflicts(em.start, em.end, em.id);
        Crisis.emergencyInsert(s, em, () -> true);
        Flight placed = s.find("EM90001");
        boolean ok = placed != null && s.runway("R1").size() == before + 1 && s.isConsistent();
        for (Flight f : clashes) {
            ok = ok && f.start == f.origStart;
        }
        check("Scenario B: conflict reported, EM90001 placed without moving others", ok);
    }

    private static void testScenarioC() throws IOException {
        AirportSystem s = fresh();
        long from = Flight.toMinutes("2026-11-27 14:00");
        long to = Flight.toMinutes("2026-11-27 15:00");
        int total = s.getRegistry().size();
        List<Crisis.Result> results = Crisis.massCancel(s, from, to);
        boolean ok = s.getRegistry().size() == total && s.isConsistent();
        for (RunwayBST t : s.getRunways()) {
            ok = ok && t.rangeSearch(from, to).isEmpty();
        }
        for (Crisis.Result r : results) {
            ok = ok && s.find(r.flight.id) != null && s.find(r.flight.id).status.equals("CANCELLED");
        }
        check("Scenario C: no active flight starts in the window, records kept ("
                + results.size() + " cancelled)", ok && !results.isEmpty());
    }

    private static void testSortingStability() {
        List<Flight> list = new ArrayList<>();
        list.add(flight("X1", "R1", "2026-11-27 08:00", "2026-11-27 08:05", 2));
        list.add(flight("Y1", "R1", "2026-11-27 08:10", "2026-11-27 08:15", 1));
        list.add(flight("X2", "R1", "2026-11-27 08:20", "2026-11-27 08:25", 2));
        list.add(flight("Y2", "R1", "2026-11-27 08:30", "2026-11-27 08:35", 1));
        List<Flight> byPriority = Sorting.sortByPriority(list);
        String order = byPriority.get(0).id + byPriority.get(1).id + byPriority.get(2).id + byPriority.get(3).id;
        Random rng = new Random(5);
        List<Flight> ids = new ArrayList<>();
        String chars = "ABCabc0123";
        for (int i = 0; i < 200; i++) {
            StringBuilder sb = new StringBuilder();
            int len = 1 + rng.nextInt(6);
            for (int j = 0; j < len; j++) {
                sb.append(chars.charAt(rng.nextInt(chars.length())));
            }
            ids.add(flight(sb.toString(), "R1", "2026-11-27 08:00", "2026-11-27 08:05", 1));
        }
        List<Flight> radix = Sorting.sortById(ids, false);
        List<String> expected = new ArrayList<>();
        for (Flight f : ids) {
            expected.add(f.id);
        }
        Collections.sort(expected);
        boolean same = true;
        for (int i = 0; i < radix.size(); i++) {
            same = same && radix.get(i).id.equals(expected.get(i));
        }
        check("counting sort is stable (Y1 Y2 X1 X2) and radix matches string order", order.equals("Y1Y2X1X2") && same);
    }

    private static void testMaxSubarray() {
        Random rng = new Random(6);
        boolean ok = true;
        for (int t = 0; t < 50; t++) {
            int[] a = new int[1 + rng.nextInt(40)];
            for (int i = 0; i < a.length; i++) {
                a[i] = rng.nextInt(21) - 10;
            }
            ok = ok && Analysis.maxSubarray(a, 0, a.length - 1)[2] == Analysis.bruteForce(a)[2];
        }
        long[] zero = Analysis.maxSubarray(new int[288], 0, 287);
        check("divide and conquer equals O(n^2) check, all-zero gives (0,0,0)", ok
                && zero[0] == 0 && zero[1] == 0 && zero[2] == 0);
    }

    private static void testStrassen() {
        int old = MatrixMult.CUTOFF;
        MatrixMult.CUTOFF = 1;
        Random rng = new Random(8);
        boolean ok = true;
        for (int n : new int[]{1, 3, 5, 6, 8}) {
            long[][] a = new long[n][n];
            long[][] b = new long[n][n];
            for (int i = 0; i < n; i++) {
                for (int j = 0; j < n; j++) {
                    a[i][j] = rng.nextInt(10);
                    b[i][j] = rng.nextInt(10);
                }
            }
            ok = ok && MatrixMult.same(MatrixMult.classical(a, b), MatrixMult.strassen(a, b));
        }
        MatrixMult.CUTOFF = old;
        check("Strassen equals classical on sizes 1, 3, 5, 6, 8", ok);
    }

    private static void testPerfectHash() {
        PerfectHash ph = new PerfectHash(PerfectHash.RULE_IDS, 310);
        boolean ok = true;
        for (int k : PerfectHash.RULE_IDS) {
            ok = ok && ph.contains(k);
        }
        ok = ok && !ph.contains(150) && !ph.contains(0) && !ph.contains(999);
        check("perfect hash finds all 20 rule IDs and rejects others", ok);
    }
}
