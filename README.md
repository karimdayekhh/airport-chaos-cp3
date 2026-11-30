# Airport Chaos (CP3 Algorithms)

Java 17 or newer, standard library only. No build tool needed.

## Build and run

Run these from the project folder:

```
javac -d out src/*.java
java -cp out Main                                    # interactive menu
java -cp out Main --batch scenarios/scenario_A.txt   # run a command file
java -cp out TestRunner                              # automated tests
java -Xss64m -cp out Benchmarks                      # experiments
```

`data/airport_flights.csv` must be the official file. Each scenario file starts with its own `LOAD`, so the three scenarios always start from a fresh state.

## Commands

| Command | Syntax |
| --- | --- |
| LOAD | `LOAD data/airport_flights.csv` |
| STATS | `STATS` |
| LIST_RUNWAY | `LIST_RUNWAY R1` |
| FIND | `FIND B610505` |
| ADD | `ADD <id> <airline> <origin> <dest> <runway> "<start>" "<end>" <priority>` |
| CANCEL | `CANCEL <id>` |
| RESCHEDULE | `RESCHEDULE <id> "<new start>"` |
| CHECK_CONFLICT | `CHECK_CONFLICT R1 "2026-11-27 09:00" "2026-11-27 09:05"` |
| RUNWAY_CLOSURE | `RUNWAY_CLOSURE R1 "2026-11-27 09:00" "2026-11-27 11:00"` |
| EMERGENCY_INSERT | `EMERGENCY_INSERT EM90001 EM JFK BOS R1 "2026-11-27 09:00" "2026-11-27 09:05" 1` |
| MASS_CANCEL | `MASS_CANCEL "2026-11-27 14:00" "2026-11-27 15:00"` |
| SORT_PRIORITY | `SORT_PRIORITY` (first 20 rows) |
| SORT_ID | `SORT_ID` (first 20 rows) |
| ANALYZE | `ANALYZE` |
| MATRIX | `MATRIX` |
| PERFECT_HASH | `PERFECT_HASH 163 150` |
| BENCHMARK | `BENCHMARK` |
| TRACE | `TRACE ON` / `TRACE OFF` |

Timestamps use the format `YYYY-MM-DD HH:MM` and go in double quotes. Intervals are half-open, `[start, end)`.

## Hash table parameters

- ID to integer: `x = (x * 131 + char) mod p` over the characters of the ID. A lookup always compares the full ID string as well, so two IDs that encode to the same number never get mixed up.
- `p = 2147483647` (2^31 - 1, prime).
- `a` and `b` are drawn once from `Random(310)`, with `1 <= a < p` and `0 <= b < p`.
- `m` starts at 11. When `(flights + tombstones) / m` would go above 0.5, the table grows to the next prime at or above `2m + 1`.
- Collisions are resolved with linear probing. Deleting a flight leaves a tombstone in its slot.

## Notes

- The flight registry keeps every flight, including cancelled ones. The runway BSTs keep only active flights.
- Flights are inserted into the BSTs in a shuffled order (fixed seed 7). Inserting them in time order would turn each tree into a chain.
- ID sorting uses a character-based LSD radix sort, which gives ASCII order and is case-sensitive.
- Perfect hashing uses `p = 1000003`. Level 1 is re-picked until the sum of s^2 is at most 4n.
