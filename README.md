# Parallel XO: one game tree, three concurrency models

A Java program that walks the entire tic-tac-toe game tree from a given board and does it three ways: a plain recursive single thread, a fixed thread pool sized to the core count, and one virtual thread per task. The subject is the comparison, not the game: it shows what changes when a recursive search is spread over platform threads instead of Loom's virtual threads, and it logs which thread expanded which board while the search runs.

Java concurrency course project.

## What it does

- Interactive Swing board: place `X` and `O` to set any starting position.
- **Explore endings (compare):** runs the selected strategy and reports elapsed time and the number of unique terminal boards found.
- **Parallel solve (show thread activity):** runs the parallel search with per-task logging, so the interleaving of pool threads is visible in the output pane.
- Three strategies:
  - `SingleThreadExplorer`: recursive depth-first baseline.
  - `ParallelXO`: child positions submitted to `Executors.newFixedThreadPool(cores)`.
  - Virtual-thread mode: `Executors.newVirtualThreadPerTaskExecutor()`, with `ParallelXOWithLogging` for the per-thread trace.
- Results are collected in thread-safe structures (`ConcurrentHashMap`, `AtomicInteger`), and a pending-task counter with `wait()`/`notify()` closes the search when the last task finishes.
- `Board` handles move and undo, win and draw detection, copying and hashing, so positions can be deduplicated.

## Build and run

JDK 21 or newer is required: the virtual-thread strategy uses `Executors.newVirtualThreadPerTaskExecutor()`, which does not exist before 21.

```bash
javac TicTacToeExplorerGUI.java
java TicTacToeExplorerGUI
```

The whole program is one source file with several top-level classes, so no build tool is needed. Compiled `.class` files are committed in the repository; delete them and recompile if your JDK differs from the one that produced them.

## Files

| File | Contents |
| --- | --- |
| `TicTacToeExplorerGUI.java` | Everything: `Board`, `SingleThreadExplorer`, `ParallelXO`, `ParallelXOWithLogging`, the Swing GUI and `main` |
| `*.class` | Compiled output, committed with the original submission |

## Notes and limits

- The search explores every continuation from the current board, so the tree grows quickly from a nearly empty board. That is the workload, not a bug.
- Timings are single-run wall clock numbers printed in the UI. There is no warm-up, no repetition and no statistics, so read them as an illustration of concurrency, not a benchmark.
- The board is fixed at 3x3; the win check and the hashing assume it.
