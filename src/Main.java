import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;

public class Main {
    private static final String[] MENU = {"LOAD", "STATS", "LIST_RUNWAY", "FIND", "ADD", "CANCEL",
            "RESCHEDULE", "CHECK_CONFLICT", "RUNWAY_CLOSURE", "EMERGENCY_INSERT", "MASS_CANCEL",
            "SORT_PRIORITY", "SORT_ID", "ANALYZE", "MATRIX", "PERFECT_HASH", "BENCHMARK", "TRACE"};

    private static final String[] USAGE = {"LOAD <file.csv>", "STATS", "LIST_RUNWAY <runway>", "FIND <id>",
            "ADD <id> <airline> <origin> <dest> <runway> \"<start>\" \"<end>\" <priority>", "CANCEL <id>",
            "RESCHEDULE <id> \"<new start>\"", "CHECK_CONFLICT <runway> \"<start>\" \"<end>\"",
            "RUNWAY_CLOSURE <runway> \"<from>\" \"<to>\"",
            "EMERGENCY_INSERT <id> <airline> <origin> <dest> <runway> \"<start>\" \"<end>\" <priority>",
            "MASS_CANCEL \"<from>\" \"<to>\"", "SORT_PRIORITY", "SORT_ID", "ANALYZE", "MATRIX",
            "PERFECT_HASH <id> <id> ...", "BENCHMARK", "TRACE ON|OFF"};

    private static AirportSystem system = new AirportSystem();
    private static Scanner input = new Scanner(System.in);
    private static boolean batchMode = false;
    private static boolean trace = false;

    public static void main(String[] args) throws IOException {
        if (args.length == 2 && args[0].equals("--batch")) {
            batchMode = true;
            for (String line : Files.readAllLines(Path.of(args[1]))) {
                if (!line.isBlank() && !line.trim().startsWith("#")) {
                    System.out.println("> " + line.trim());
                }
                run(line);
            }
            return;
        }
        menu();
    }

    private static void menu() {
        while (true) {
            System.out.println();
            for (int i = 0; i < MENU.length; i++) {
                System.out.printf("%2d. %s%n", i + 1, MENU[i]);
            }
            System.out.println(" 0. EXIT");
            String choice = ask("Choose a number or type a full command: ");
            if (choice.equals("0") || choice.equalsIgnoreCase("EXIT")) {
                return;
            }
            if (choice.matches("\\d+")) {
                int n = Integer.parseInt(choice);
                if (n < 1 || n > MENU.length) {
                    System.out.println("Invalid choice.");
                    continue;
                }
                System.out.println("Usage: " + USAGE[n - 1]);
                choice = MENU[n - 1] + " " + ask("Arguments: ");
            }
            run(choice);
        }
    }

    private static String ask(String question) {
        System.out.print(question);
        if (!input.hasNextLine()) {
            return "0";
        }
        return input.nextLine().trim();
    }

    public static void run(String line) {
        line = line.trim();
        if (line.isEmpty() || line.startsWith("#")) {
            return;
        }
        try {
            List<String> words = split(line);
            String cmd = words.get(0).toUpperCase();
            List<String> args = words.subList(1, words.size());
            execute(cmd, args);
        } catch (IndexOutOfBoundsException e) {
            System.out.println("Error: missing arguments. Check the syntax in the README.");
        } catch (DateTimeParseException e) {
            System.out.println("Error: dates must look like \"2026-11-27 09:00\"");
        } catch (IllegalArgumentException e) {
            System.out.println("Error: " + e.getMessage());
        } catch (IOException e) {
            System.out.println("File error: " + e.getMessage());
        }
    }

    private static void execute(String cmd, List<String> args) throws IOException {
        switch (cmd) {
            case "LOAD" -> load(args.get(0));
            case "STATS" -> stats();
            case "LIST_RUNWAY" -> listRunway(args.get(0));
            case "FIND" -> find(args.get(0));
            case "ADD" -> report(system.add(makeFlight(args)), args.get(0) + " added");
            case "CANCEL" -> report(system.cancel(args.get(0)), args.get(0) + " cancelled");
            case "RESCHEDULE" -> report(system.reschedule(args.get(0), Flight.toMinutes(args.get(1))),
                    args.get(0) + " rescheduled");
            case "CHECK_CONFLICT" -> checkConflict(args);
            case "RUNWAY_CLOSURE" -> Crisis.printReport("RUNWAY_CLOSURE " + args.get(0),
                    Crisis.runwayClosure(system, args.get(0), Flight.toMinutes(args.get(1)),
                            Flight.toMinutes(args.get(2))));
            case "EMERGENCY_INSERT" -> Crisis.emergencyInsert(system, makeFlight(args),
                    () -> batchMode || ask("Accept this slot? (y/n) ").equalsIgnoreCase("y"));
            case "MASS_CANCEL" -> Crisis.printReport("MASS_CANCEL",
                    Crisis.massCancel(system, Flight.toMinutes(args.get(0)), Flight.toMinutes(args.get(1))));
            case "SORT_PRIORITY" -> printFirst(Sorting.sortByPriority(system.getRegistry().all()));
            case "SORT_ID" -> printFirst(Sorting.sortById(system.getRegistry().all(), trace));
            case "ANALYZE" -> Analysis.analyze(system.getRegistry().all());
            case "MATRIX" -> matrix();
            case "PERFECT_HASH" -> perfectHash(args);
            case "BENCHMARK" -> Benchmarks.runAll();
            case "TRACE" -> setTrace(args.get(0));
            default -> System.out.println("Unknown command: " + cmd);
        }
    }

    private static void load(String path) throws IOException {
        List<String> errors = new ArrayList<>();
        int n = system.load(path, errors);
        System.out.println("Loaded " + n + " flights on " + system.getRunways().size() + " runways.");
        for (String e : errors) {
            System.out.println("  ! " + e);
        }
    }

    private static void stats() {
        FlightRegistry r = system.getRegistry();
        System.out.println("Registry: " + r.stats());
        for (RunwayBST tree : system.sortedRunways()) {
            System.out.printf("  %s: %d active flights, BST height %d%n", tree.getName(), tree.size(), tree.height());
        }
        int cancelled = 0;
        int delayed = 0;
        for (Flight f : r.all()) {
            if (f.status.equals("CANCELLED")) {
                cancelled++;
            } else if (f.status.equals("DELAYED")) {
                delayed++;
            }
        }
        System.out.println("  delayed=" + delayed + "  cancelled=" + cancelled
                + "  consistent=" + system.isConsistent());
    }

    private static void listRunway(String name) {
        if (!system.hasRunway(name)) {
            System.out.println("No runway called " + name);
            return;
        }
        for (Flight f : system.runway(name).inorder()) {
            System.out.println(f);
        }
    }

    private static void find(String id) {
        Flight f = system.find(id);
        int probes = system.getRegistry().getLastProbes();
        if (f == null) {
            System.out.println(id + " not found (" + probes + " probes)");
        } else {
            System.out.println(f + "   (" + probes + " probes)");
        }
    }

    private static void checkConflict(List<String> args) {
        long start = Flight.toMinutes(args.get(1));
        long end = Flight.toMinutes(args.get(2));
        if (start >= end) {
            throw new IllegalArgumentException("start must be before end");
        }
        List<Flight> clash = system.runway(args.get(0)).conflicts(start, end, "");
        System.out.println(clash.isEmpty() ? "No conflict." : "Conflicts with: " + AirportSystem.ids(clash));
    }

    private static void matrix() {
        List<Flight> flights = system.getRegistry().all();
        List<String> codes = MatrixMult.airports(flights);
        long[][] a = MatrixMult.buildMatrix(flights, codes);
        long[][] c1 = MatrixMult.classical(a, a);
        long[][] c2 = MatrixMult.strassen(a, a);
        System.out.println(codes.size() + " airports: " + codes);
        System.out.println("A x A computed with both methods. Results equal: " + MatrixMult.same(c1, c2));
        int show = Math.min(6, codes.size());
        for (int i = 0; i < show; i++) {
            StringBuilder row = new StringBuilder(String.format("  %-4s", codes.get(i)));
            for (int j = 0; j < show; j++) {
                row.append(String.format("%6d", c1[i][j]));
            }
            System.out.println(row);
        }
    }

    private static void perfectHash(List<String> args) {
        PerfectHash ph = new PerfectHash(PerfectHash.RULE_IDS, 310);
        ph.print();
        for (String s : args) {
            int key = Integer.parseInt(s);
            System.out.println("  contains(" + key + ") = " + ph.contains(key));
        }
    }

    private static void setTrace(String value) {
        trace = value.equalsIgnoreCase("ON");
        system.setTrace(trace);
        System.out.println("Trace " + (trace ? "on" : "off"));
    }

    private static Flight makeFlight(List<String> args) {
        long start = Flight.toMinutes(args.get(5));
        long end = Flight.toMinutes(args.get(6));
        int priority = Integer.parseInt(args.get(7));
        if (start >= end) {
            throw new IllegalArgumentException("start must be before end");
        }
        if (priority < 1 || priority > 3) {
            throw new IllegalArgumentException("priority must be 1, 2 or 3");
        }
        return new Flight(args.get(0), args.get(1), args.get(2), args.get(3), args.get(4), start, end, priority);
    }

    private static void report(String error, String success) {
        System.out.println(error == null ? success : "Error: " + error);
    }

    private static void printFirst(List<Flight> flights) {
        for (int i = 0; i < Math.min(20, flights.size()); i++) {
            System.out.println(flights.get(i));
        }
        System.out.println("(" + flights.size() + " flights in total)");
    }

    public static List<String> split(String line) {
        List<String> words = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        boolean quoted = false;
        for (char c : line.toCharArray()) {
            if (c == '"') {
                quoted = !quoted;
            } else if (c == ' ' && !quoted) {
                if (current.length() > 0) {
                    words.add(current.toString());
                    current.setLength(0);
                }
            } else {
                current.append(c);
            }
        }
        if (quoted) {
            throw new IllegalArgumentException("missing closing quote");
        }
        if (current.length() > 0) {
            words.add(current.toString());
        }
        return words;
    }
}
