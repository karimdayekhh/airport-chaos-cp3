import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

public class AirportSystem {
    private FlightRegistry registry = new FlightRegistry();
    private final List<RunwayBST> runways = new ArrayList<>();
    private final Long shuffleSeed;
    private boolean trace = false;

    public AirportSystem() {
        this(7L);
    }

    public AirportSystem(Long shuffleSeed) {
        this.shuffleSeed = shuffleSeed;
    }

    public FlightRegistry getRegistry() {
        return registry;
    }

    public List<RunwayBST> getRunways() {
        return runways;
    }

    public List<RunwayBST> sortedRunways() {
        return Sorting.radixSort(runways, RunwayBST::getName, false);
    }

    public boolean hasRunway(String name) {
        for (RunwayBST t : runways) {
            if (t.getName().equals(name)) {
                return true;
            }
        }
        return false;
    }

    public RunwayBST runway(String name) {
        for (RunwayBST t : runways) {
            if (t.getName().equals(name)) {
                return t;
            }
        }
        RunwayBST tree = new RunwayBST(name);
        tree.trace = trace;
        runways.add(tree);
        return tree;
    }

    public void setTrace(boolean on) {
        trace = on;
        registry.trace = on;
        for (RunwayBST t : runways) {
            t.trace = on;
        }
    }

    public int load(String path, List<String> errors) throws IOException {
        List<Flight> flights = Flight.readCsv(path, errors);
        registry = new FlightRegistry();
        registry.trace = trace;
        runways.clear();
        List<Flight> kept = new ArrayList<>();
        for (Flight f : flights) {
            if (registry.insert(f)) {
                kept.add(f);
            } else {
                errors.add("duplicate flight_id " + f.id + " skipped");
            }
        }
        if (shuffleSeed != null) {
            Collections.shuffle(kept, new Random(shuffleSeed));
        }
        for (Flight f : kept) {
            RunwayBST tree = runway(f.runway);
            if (tree.conflicts(f.start, f.end, f.id).isEmpty()) {
                tree.insert(f);
            } else {
                registry.delete(f.id);
                errors.add(f.id + " overlaps another flight on " + f.runway + ", skipped");
            }
        }
        return registry.size();
    }

    public Flight find(String id) {
        return registry.find(id);
    }

    public String add(Flight f) {
        if (registry.find(f.id) != null) {
            return f.id + " already exists";
        }
        List<Flight> clash = runway(f.runway).conflicts(f.start, f.end, f.id);
        if (!clash.isEmpty()) {
            return "conflicts with " + ids(clash);
        }
        registry.insert(f);
        runway(f.runway).insert(f);
        return null;
    }

    public String cancel(String id) {
        Flight f = registry.find(id);
        if (f == null) {
            return id + " not found";
        }
        if (!f.isActive()) {
            return id + " is already cancelled";
        }
        runway(f.runway).delete(f.start, f.id);
        f.status = "CANCELLED";
        return null;
    }

    public String reschedule(String id, long newStart) {
        Flight f = registry.find(id);
        if (f == null || !f.isActive()) {
            return id + " is not an active flight";
        }
        RunwayBST tree = runway(f.runway);
        long duration = f.duration();
        tree.delete(f.start, f.id);
        List<Flight> clash = tree.conflicts(newStart, newStart + duration, f.id);
        if (!clash.isEmpty()) {
            tree.insert(f);
            return "conflicts with " + ids(clash);
        }
        f.start = newStart;
        f.end = newStart + duration;
        f.status = newStart > f.origStart ? "DELAYED" : "SCHEDULED";
        tree.insert(f);
        return null;
    }

    public boolean isConsistent() {
        int active = 0;
        int inTrees = 0;
        for (RunwayBST t : runways) {
            inTrees += t.size();
        }
        for (Flight f : registry.all()) {
            if (!f.isActive()) {
                continue;
            }
            active++;
            RunwayBST.Node node = runway(f.runway).search(f.start, f.id);
            if (node == null || node.flight != f) {
                return false;
            }
        }
        if (active != inTrees) {
            return false;
        }
        for (RunwayBST t : runways) {
            List<Flight> list = t.inorder();
            for (int i = 1; i < list.size(); i++) {
                if (list.get(i - 1).end > list.get(i).start) {
                    return false;
                }
            }
        }
        return true;
    }

    public static String ids(List<Flight> flights) {
        StringBuilder sb = new StringBuilder();
        for (Flight f : flights) {
            if (sb.length() > 0) {
                sb.append(", ");
            }
            sb.append(f.id);
        }
        return sb.toString();
    }
}
