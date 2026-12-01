import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;

public class Crisis {
    public static int STEP = 5;
    public static int MAX_DELAY = 120;

    public static class Result {
        public Flight flight;
        public long oldStart;
        public Long newStart;

        public Result(Flight flight, long oldStart, Long newStart) {
            this.flight = flight;
            this.oldStart = oldStart;
            this.newStart = newStart;
        }
    }

    private static int recoveryOrder(Flight x, Flight y) {
        if (x.priority != y.priority) {
            return Integer.compare(x.priority, y.priority);
        }
        if (x.origStart != y.origStart) {
            return Long.compare(x.origStart, y.origStart);
        }
        return x.id.compareTo(y.id);
    }

    public static List<Result> recover(AirportSystem sys, List<Flight> affected, long notBefore) {
        List<Result> results = new ArrayList<>();
        List<Flight> order = Sorting.insertionSort(affected, Crisis::recoveryOrder);
        for (Flight f : order) {
            RunwayBST tree = sys.runway(f.runway);
            long duration = f.duration();
            long oldStart = f.start;
            Long newStart = null;
            for (long t = notBefore; t - f.origStart <= MAX_DELAY; t += STEP) {
                if (tree.conflicts(t, t + duration, f.id).isEmpty()) {
                    newStart = t;
                    break;
                }
            }
            if (newStart == null) {
                f.status = "CANCELLED";
            } else {
                f.start = newStart;
                f.end = newStart + duration;
                f.status = "DELAYED";
                tree.insert(f);
            }
            results.add(new Result(f, oldStart, newStart));
        }
        return results;
    }

    public static List<Result> runwayClosure(AirportSystem sys, String runway, long from, long to) {
        RunwayBST tree = sys.runway(runway);
        List<Flight> affected = tree.conflicts(from, to, "");
        for (Flight f : affected) {
            tree.delete(f.start, f.id);
        }
        return recover(sys, affected, to);
    }

    public static void emergencyInsert(AirportSystem sys, Flight f, BooleanSupplier accept) {
        RunwayBST tree = sys.runway(f.runway);
        List<Flight> clash = tree.conflicts(f.start, f.end, f.id);
        if (clash.isEmpty()) {
            String error = sys.add(f);
            System.out.println(error == null ? "No conflict. " + f.id + " inserted at " + Flight.toText(f.start) : error);
            return;
        }
        System.out.println("CONFLICT with: " + AirportSystem.ids(clash));
        long duration = f.duration();
        long t = f.start + STEP;
        while (!tree.conflicts(t, t + duration, f.id).isEmpty()) {
            t += STEP;
        }
        System.out.println("Earliest feasible slot: " + Flight.toText(t) + " - " + Flight.toText(t + duration));
        if (accept.getAsBoolean()) {
            f.start = t;
            f.end = t + duration;
            String error = sys.add(f);
            System.out.println(error == null ? f.id + " inserted at " + Flight.toText(t) : error);
        } else {
            System.out.println("Not inserted.");
        }
    }

    public static List<Result> massCancel(AirportSystem sys, long from, long to) {
        List<Result> results = new ArrayList<>();
        for (RunwayBST tree : sys.sortedRunways()) {
            for (Flight f : tree.rangeSearch(from, to)) {
                tree.delete(f.start, f.id);
                f.status = "CANCELLED";
                results.add(new Result(f, f.start, null));
            }
        }
        return results;
    }

    public static void printReport(String title, List<Result> results) {
        System.out.println("=== " + title + " ===");
        System.out.printf("%-10s %-6s %-17s %-17s %s%n", "flight", "runway", "old start", "new start", "status");
        int delayed = 0;
        int cancelled = 0;
        long totalDelay = 0;
        for (Result r : results) {
            String newText = r.newStart == null ? "-" : Flight.toText(r.newStart);
            System.out.printf("%-10s %-6s %-17s %-17s %s%n", r.flight.id, r.flight.runway,
                    Flight.toText(r.oldStart), newText, r.flight.status);
            if (r.flight.status.equals("DELAYED")) {
                delayed++;
                totalDelay += r.newStart - r.flight.origStart;
            } else if (r.flight.status.equals("CANCELLED")) {
                cancelled++;
            }
        }
        System.out.printf("affected=%d  delayed=%d  cancelled=%d  total delay=%d min%n",
                results.size(), delayed, cancelled, totalDelay);
    }
}
