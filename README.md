# Parallel XO — Multithreaded Tic-Tac-Toe Explorer

A Java concurrency project that explores the **Tic-Tac-Toe game tree** using multiple execution strategies, including **single-threaded execution, fixed thread pools, and Java Virtual Threads**.

The project includes an interactive **Java Swing GUI** that allows users to configure a board, explore all possible game endings, compare execution performance, and observe parallel threads working in real time.

---

## 🚀 Project Overview

The main goal of **Parallel XO** is to demonstrate how different concurrency models behave when solving a recursive search problem.

Instead of simply implementing a playable Tic-Tac-Toe game, the application explores every possible continuation from a given board state until it reaches all unique terminal states.

Three execution strategies can be compared:

* **Single Thread** — Sequential recursive exploration
* **Fixed Thread Pool** — Parallel exploration using multiple platform threads
* **Virtual Threads** — Lightweight concurrent execution using Java Project Loom

---

## ✨ Key Features

* 🎮 Interactive 3×3 Tic-Tac-Toe board
* 🔍 Complete game-state exploration
* 🧵 Single-threaded execution
* ⚡ Fixed Thread Pool execution
* 🪶 Java Virtual Threads support
* 📊 Execution-time comparison
* 🧮 Unique terminal-state counting
* 👀 Live thread activity visualization
* 🔄 Board reset and custom starting positions
* 🖥️ Java Swing graphical interface

---

## 🧠 How It Works

The program treats Tic-Tac-Toe as a **game-tree search problem**.

Starting from the current board:

```text
Current Board
     │
     ├── Possible Move
     │       ├── Possible Move
     │       └── Possible Move
     │
     ├── Possible Move
     │       └── ...
     │
     └── Possible Move
             └── ...
                    │
                    ▼
             Terminal States
```

For every state, the application:

1. Checks whether the game is over.
2. Determines the current player.
3. Finds all available moves.
4. Creates a child board for each move.
5. Explores each child state.
6. Stores unique terminal boards.

Parallel strategies submit these child states as independent tasks that can be processed concurrently.

---

## 🧵 Execution Strategies

### Single Thread

The baseline implementation performs a traditional recursive depth-first exploration.

```text
Task → Task → Task → Task
```

Only one execution thread processes the search.

### Fixed Thread Pool

Uses Java's `ExecutorService` with:

```java
Executors.newFixedThreadPool(cores);
```

The pool size is based on the number of available processors.

```text
             ┌── Thread 1
Tasks ───────┼── Thread 2
             ├── Thread 3
             └── Thread N
```

### Virtual Threads

Uses Java Virtual Threads:

```java
Executors.newVirtualThreadPerTaskExecutor();
```

This allows exploration tasks to execute using Java's lightweight thread model provided by **Project Loom**.

> Java 21+ is required for Virtual Threads.

---

## 👀 Live Thread Visualization

One of the main features of the project is the ability to see concurrency happening in real time.

Select:

**Parallel Solve (Show Thread Activity)**

The application logs which thread is exploring each board state.

Example:

```text
=== PARALLEL SOLVING WITH THREAD ACTIVITY ===

[Pool-2] Exploring board: X........
[Pool-4] Exploring board: XO.......
[Pool-1] Exploring board: X.O......
[Pool-3] TERMINAL: XOXOXOXOX

>>> All tasks completed! <<<
```

This provides a simple visual demonstration of how multiple threads divide the search workload.

---

## 📊 Performance Comparison

The **Explore Endings (Compare)** option measures the selected strategy.

Example:

```text
Strategy: Fixed Thread Pool (using 8 threads)
Time: 135 ms
Unique terminal boards: 958
```

This makes it possible to compare sequential and concurrent execution on the same search problem.

---

## 🏗️ Core Components

### `Board`

Handles the Tic-Tac-Toe game state, including:

* Making and undoing moves
* Finding available positions
* Winner detection
* Game-over detection
* Current-player detection
* Board copying
* Board equality and hashing

### `SingleThreadExplorer`

Sequential recursive implementation used as the baseline.

### `ParallelXO`

Parallel implementation responsible for distributing game states across an `ExecutorService`.

### `ParallelXOWithLogging`

Parallel explorer with real-time thread activity logging.

### `TicTacToeExplorerGUI`

Swing-based graphical interface used to interact with the board and control the exploration.

---

## 🔒 Concurrency Techniques

The project uses several Java concurrency mechanisms:

| Component             | Purpose                                |
| --------------------- | -------------------------------------- |
| `ExecutorService`     | Executes exploration tasks             |
| `FixedThreadPool`     | Provides bounded parallelism           |
| `Virtual Threads`     | Provides lightweight concurrency       |
| `ConcurrentHashMap`   | Stores results safely across threads   |
| `AtomicInteger`       | Tracks pending tasks                   |
| `ThreadLocal`         | Maintains thread-local board instances |
| `wait()` / `notify()` | Coordinates task completion            |

---

## 🛠️ Tech Stack

![Java](https://img.shields.io/badge/Java-21%2B-orange)
![Swing](https://img.shields.io/badge/GUI-Java%20Swing-blue)
![Concurrency](https://img.shields.io/badge/Java-Concurrency-green)
![Virtual Threads](https://img.shields.io/badge/Project-Loom-purple)

**Technologies:**

`Java` • `Swing` • `ExecutorService` • `ThreadLocal` • `ConcurrentHashMap` • `AtomicInteger` • `Virtual Threads`

---

## 📋 Requirements

* **JDK 21+**
* No external libraries required

Check your Java version:

```bash
java --version
```

---

## ▶️ Getting Started

Clone the repository:

```bash
git clone <your-repository-url>
cd <repository-folder>
```

Compile:

```bash
javac TicTacToeExplorerGUI.java
```

Run:

```bash
java TicTacToeExplorerGUI
```

---

## 🎮 Usage

1. Run the application.
2. Create a starting board by placing `X` and `O`.
3. Select an exploration strategy.
4. Click **Explore Endings (Compare)** for performance results.
5. Click **Parallel Solve (Show Thread Activity)** to visualize concurrency.
6. Click **Reset Board** to start again.

---

## 🎯 Learning Objectives

This project provides a practical demonstration of:

* Java Multithreading
* Parallel Programming
* Concurrent Programming
* Recursive Search Algorithms
* Game Tree Exploration
* Executor Framework
* Thread Pools
* Virtual Threads
* Project Loom
* Thread-Safe Data Structures
* Synchronization
* Java Swing

---

## 💡 Why Tic-Tac-Toe?

Tic-Tac-Toe provides a small but clear **search space** where many independent branches can be generated.

That makes it useful for demonstrating the difference between:

```text
Sequential Search
       ↓
Traditional Multithreading
       ↓
Virtual Thread Concurrency
```

The focus of the project is therefore not the game itself, but the **concurrency techniques used to explore its state space**.

---

## 🔮 Future Improvements

* Visual game-tree representation
* CPU and memory monitoring
* Configurable thread-pool size
* Multiple benchmark runs
* Performance charts
* Exportable benchmark results
* Improved Swing interface
* Additional search algorithms

---

## 👨‍💻 Author

Developed as a **Java Parallel Programming & Concurrency** project.

---

## ⭐ Support

If you find this project useful, consider giving the repository a **Star ⭐**.
