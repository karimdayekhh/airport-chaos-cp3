import java.io.BufferedReader;
import java.io.FileReader;
import java.io.IOException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

public class Flight {
    private static final LocalDateTime BASE = LocalDateTime.of(2000, 1, 1, 0, 0);
    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    public String id;
    public String airline;
    public String origin;
    public String dest;
    public String runway;
    public long start;
    public long end;
    public final long origStart;
    public final long origEnd;
    public int priority;
    public String status = "SCHEDULED";

    public Flight(String id, String airline, String origin, String dest, String runway,
                  long start, long end, int priority) {
        this.id = id;
        this.airline = airline;
        this.origin = origin;
        this.dest = dest;
        this.runway = runway;
        this.start = start;
        this.end = end;
        this.origStart = start;
        this.origEnd = end;
        this.priority = priority;
    }

    public long duration() {
        return end - start;
    }

    public boolean isActive() {
        return !status.equals("CANCELLED");
    }

    public String toString() {
        return String.format("%-10s %-3s %s -> %s  P%d  %s", id, runway, toText(start),
                toText(end).substring(11), priority, status);
    }

    public static long toMinutes(String text) {
        return ChronoUnit.MINUTES.between(BASE, LocalDateTime.parse(text.trim(), FMT));
    }

    public static String toText(long minutes) {
        return BASE.plusMinutes(minutes).format(FMT);
    }

    public static int compareKeys(long s1, String id1, long s2, String id2) {
        if (s1 != s2) {
            return Long.compare(s1, s2);
        }
        return id1.compareTo(id2);
    }

    public static List<Flight> readCsv(String path, List<String> errors) throws IOException {
        List<Flight> flights = new ArrayList<>();
        try (BufferedReader in = new BufferedReader(new FileReader(path))) {
            String headerLine = in.readLine();
            if (headerLine == null) {
                errors.add("file is empty");
                return flights;
            }
            String[] header = headerLine.replace("﻿", "").split(",");
            int cId = column(header, "flight_id");
            int cAirline = column(header, "airline");
            int cOrigin = column(header, "origin");
            int cDest = column(header, "destination");
            int cRunway = column(header, "runway");
            int cStart = column(header, "start_time");
            int cEnd = column(header, "end_time");
            int cPriority = column(header, "priority");
            String line;
            int lineNo = 1;
            while ((line = in.readLine()) != null) {
                lineNo++;
                if (line.isBlank()) {
                    continue;
                }
                try {
                    String[] p = line.split(",", -1);
                    long s = toMinutes(p[cStart]);
                    long e = toMinutes(p[cEnd]);
                    int pr = Integer.parseInt(p[cPriority].trim());
                    if (s >= e) {
                        throw new IllegalArgumentException("start_time must be before end_time");
                    }
                    if (pr < 1 || pr > 3) {
                        throw new IllegalArgumentException("priority must be 1, 2 or 3");
                    }
                    String id = p[cId].trim();
                    if (id.isEmpty()) {
                        throw new IllegalArgumentException("empty flight_id");
                    }
                    flights.add(new Flight(id, p[cAirline].trim(), p[cOrigin].trim(),
                            p[cDest].trim(), p[cRunway].trim(), s, e, pr));
                } catch (RuntimeException ex) {
                    errors.add("line " + lineNo + ": " + ex.getMessage());
                }
            }
        }
        return flights;
    }

    private static int column(String[] header, String name) {
        for (int i = 0; i < header.length; i++) {
            if (header[i].trim().equalsIgnoreCase(name)) {
                return i;
            }
        }
        throw new IllegalArgumentException("CSV is missing column " + name);
    }
}
