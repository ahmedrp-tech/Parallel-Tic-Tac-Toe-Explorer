import javax.swing.*;
import java.awt.*;
import java.util.*;
import java.util.List;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

// ----------------------------------------------------------------------
// Board class (unchanged)
// ----------------------------------------------------------------------
class Board {
    private final char[][] grid;

    public Board() {
        grid = new char[3][3];
        for (int i = 0; i < 3; i++) Arrays.fill(grid[i], ' ');
    }

    public Board(Board other) {
        this();
        for (int i = 0; i < 3; i++)
            System.arraycopy(other.grid[i], 0, this.grid[i], 0, 3);
    }

    public void copyFrom(Board other) {
        for (int i = 0; i < 3; i++)
            System.arraycopy(other.grid[i], 0, this.grid[i], 0, 3);
    }

    public boolean makeMove(int row, int col, char player) {
        if (grid[row][col] != ' ') return false;
        grid[row][col] = player;
        return true;
    }

    public void undoMove(int row, int col) {
        grid[row][col] = ' ';
    }

    public List<int[]> getAvailableMoves() {
        List<int[]> moves = new ArrayList<>();
        for (int i = 0; i < 3; i++)
            for (int j = 0; j < 3; j++)
                if (grid[i][j] == ' ') moves.add(new int[]{i, j});
        return moves;
    }

    public boolean isFull() {
        for (int i = 0; i < 3; i++)
            for (int j = 0; j < 3; j++)
                if (grid[i][j] == ' ') return false;
        return true;
    }

    public char getWinner() {
        for (int i = 0; i < 3; i++) {
            if (grid[i][0] != ' ' && grid[i][0] == grid[i][1] && grid[i][1] == grid[i][2])
                return grid[i][0];
        }
        for (int j = 0; j < 3; j++) {
            if (grid[0][j] != ' ' && grid[0][j] == grid[1][j] && grid[1][j] == grid[2][j])
                return grid[0][j];
        }
        if (grid[0][0] != ' ' && grid[0][0] == grid[1][1] && grid[1][1] == grid[2][2])
            return grid[0][0];
        if (grid[0][2] != ' ' && grid[0][2] == grid[1][1] && grid[1][1] == grid[2][0])
            return grid[0][2];
        return 0;
    }

    public boolean isGameOver() {
        return getWinner() != 0 || isFull();
    }

    public char getCurrentPlayer() {
        int x = 0, o = 0;
        for (int i = 0; i < 3; i++)
            for (int j = 0; j < 3; j++)
                if (grid[i][j] == 'X') x++;
                else if (grid[i][j] == 'O') o++;
        return (x == o) ? 'X' : 'O';
    }

    public void setCell(int row, int col, char c) {
        if (c == 'X' || c == 'O' || c == ' ')
            grid[row][col] = c;
    }

    public char getCell(int row, int col) {
        return grid[row][col];
    }

    public String toCompactString() {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 3; i++) {
            for (int j = 0; j < 3; j++) {
                char c = grid[i][j];
                sb.append(c == ' ' ? '.' : c);
            }
        }
        return sb.toString();
    }

    @Override
    public boolean equals(Object o) {
        if (!(o instanceof Board)) return false;
        Board other = (Board) o;
        return Arrays.deepEquals(grid, other.grid);
    }

    @Override
    public int hashCode() {
        return Arrays.deepHashCode(grid);
    }
}

// ----------------------------------------------------------------------
// ParallelXO with activity logging
// ----------------------------------------------------------------------
class ParallelXOWithLogging {
    private final ExecutorService executor;
    private final ThreadLocal<Board> threadLocalBoard = ThreadLocal.withInitial(Board::new);
    private final Set<Board> results = ConcurrentHashMap.newKeySet();
    private final AtomicInteger pendingTasks = new AtomicInteger(0);
    private final Object lock = new Object();
    private final JTextArea logArea;
    private final boolean virtualThreads;

    public ParallelXOWithLogging(ExecutorService executor, JTextArea logArea, boolean virtualThreads) {
        this.executor = executor;
        this.logArea = logArea;
        this.virtualThreads = virtualThreads;
    }

    public Set<Board> explore(Board start) {
        results.clear();
        pendingTasks.set(0);
        synchronized (lock) {
            submitTask(new Board(start), "ROOT");
            try {
                while (pendingTasks.get() > 0) lock.wait();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
        return new HashSet<>(results);
    }

    private void submitTask(Board snapshot, String parentMoveDesc) {
        pendingTasks.incrementAndGet();
        executor.submit(() -> {
            long threadId = Thread.currentThread().threadId();
            String threadName = virtualThreads ? 
                "VT-" + threadId : 
                "Pool-" + threadId % Runtime.getRuntime().availableProcessors();
            
            try {
                Board local = threadLocalBoard.get();
                local.copyFrom(snapshot);

                // Log activity
                SwingUtilities.invokeLater(() -> {
                    logArea.append(String.format("[%s] Exploring board: %s (parent: %s)\n",
                        threadName, local.toCompactString(), parentMoveDesc));
                    logArea.setCaretPosition(logArea.getDocument().getLength());
                });

                if (local.isGameOver()) {
                    results.add(new Board(local));
                    SwingUtilities.invokeLater(() -> {
                        logArea.append(String.format("[%s] TERMINAL: %s (winner=%s, draw=%s)\n",
                            threadName, local.toCompactString(),
                            local.getWinner() != 0 ? local.getWinner() : "none",
                            local.isFull() && local.getWinner() == 0));
                    });
                    return;
                }

                char player = local.getCurrentPlayer();
                List<int[]> moves = local.getAvailableMoves();
                for (int[] move : moves) {
                    int r = move[0], c = move[1];
                    local.makeMove(r, c, player);
                    Board childSnapshot = new Board(local);
                    local.undoMove(r, c);
                    String moveDesc = String.format("%c at (%d,%d)", player, r, c);
                    submitTask(childSnapshot, moveDesc);
                }
            } finally {
                if (pendingTasks.decrementAndGet() == 0) {
                    synchronized (lock) {
                        lock.notify();
                    }
                    SwingUtilities.invokeLater(() -> {
                        logArea.append(">>> All tasks completed! <<<\n");
                    });
                }
            }
        });
    }

    public void shutdown() {
        executor.shutdown();
    }
}

// ----------------------------------------------------------------------
// Single-thread explorer (no logging – baseline)
// ----------------------------------------------------------------------
class SingleThreadExplorer {
    public static Set<Board> explore(Board start) {
        Set<Board> terminals = new HashSet<>();
        exploreRec(start, terminals);
        return terminals;
    }

    private static void exploreRec(Board board, Set<Board> terminals) {
        if (board.isGameOver()) {
            terminals.add(new Board(board));
            return;
        }
        char player = board.getCurrentPlayer();
        for (int[] move : board.getAvailableMoves()) {
            int r = move[0], c = move[1];
            board.makeMove(r, c, player);
            exploreRec(board, terminals);
            board.undoMove(r, c);
        }
    }
}

// ----------------------------------------------------------------------
// GUI with three main actions:
// 1) Explore Endings (comparison, no detailed logging)
// 2) Parallel Solve (Show Thread Activity) – demonstrates threads in action
// 3) Reset board
// ----------------------------------------------------------------------
public class TicTacToeExplorerGUI extends JFrame {
    private final JButton[][] cellButtons = new JButton[3][3];
    private final Board currentBoard = new Board();
    private final JComboBox<String> strategyCombo;
    private final JTextArea outputArea;
    private final JButton exploreButton;
    private final JButton solveWithThreadsButton;
    private final JButton resetButton;
    private char nextPlaceSymbol = 'X';

    public TicTacToeExplorerGUI() {
        setTitle("Parallel XO - See Threads Solving the Game");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLayout(new BorderLayout(10, 10));

        // Top panel
        JPanel topPanel = new JPanel(new FlowLayout());
        topPanel.add(new JLabel("Exploration Strategy:"));
        strategyCombo = new JComboBox<>(new String[]{"Single Thread", "Fixed Thread Pool", "Virtual Threads"});
        topPanel.add(strategyCombo);
        exploreButton = new JButton("Explore Endings (Compare)");
        solveWithThreadsButton = new JButton("Parallel Solve (Show Thread Activity)");
        resetButton = new JButton("Reset Board");
        topPanel.add(exploreButton);
        topPanel.add(solveWithThreadsButton);
        topPanel.add(resetButton);
        add(topPanel, BorderLayout.NORTH);

        // Grid
        JPanel gridPanel = new JPanel(new GridLayout(3, 3));
        for (int i = 0; i < 3; i++) {
            for (int j = 0; j < 3; j++) {
                JButton btn = new JButton(" ");
                btn.setFont(new Font("SansSerif", Font.BOLD, 40));
                btn.setFocusPainted(false);
                final int row = i, col = j;
                btn.addActionListener(e -> onCellClick(row, col));
                cellButtons[i][j] = btn;
                gridPanel.add(btn);
            }
        }
        add(gridPanel, BorderLayout.CENTER);

        // Output area
        outputArea = new JTextArea(15, 60);
        outputArea.setEditable(false);
        outputArea.setFont(new Font("Monospaced", Font.PLAIN, 11));
        JScrollPane scrollPane = new JScrollPane(outputArea);
        add(scrollPane, BorderLayout.SOUTH);

        // Actions
        exploreButton.addActionListener(e -> runExplorationComparison());
        solveWithThreadsButton.addActionListener(e -> runParallelWithLogging());
        resetButton.addActionListener(e -> resetBoard());

        resetBoard();
        pack();
        setLocationRelativeTo(null);
    }

    private void onCellClick(int row, int col) {
        if (currentBoard.getCell(row, col) != ' ') return;
        currentBoard.setCell(row, col, nextPlaceSymbol);
        updateButtonText();
        nextPlaceSymbol = (nextPlaceSymbol == 'X') ? 'O' : 'X';
    }

    private void updateButtonText() {
        for (int i = 0; i < 3; i++) {
            for (int j = 0; j < 3; j++) {
                char c = currentBoard.getCell(i, j);
                cellButtons[i][j].setText(c == ' ' ? " " : String.valueOf(c));
            }
        }
    }

    private void resetBoard() {
        for (int i = 0; i < 3; i++)
            for (int j = 0; j < 3; j++)
                currentBoard.setCell(i, j, ' ');
        nextPlaceSymbol = 'X';
        updateButtonText();
        outputArea.setText("");
    }

    // ---------- Comparison (original requirement) ----------
    private void runExplorationComparison() {
        exploreButton.setEnabled(false);
        solveWithThreadsButton.setEnabled(false);
        resetButton.setEnabled(false);
        outputArea.setText("Running comparison...\n");

        Board startBoard = new Board(currentBoard);
        new Thread(() -> {
            String strategy = (String) strategyCombo.getSelectedItem();
            long startTime = System.nanoTime();
            Set<Board> endings;
            String info = "";

            try {
                if ("Single Thread".equals(strategy)) {
                    endings = SingleThreadExplorer.explore(startBoard);
                } else if ("Fixed Thread Pool".equals(strategy)) {
                    int cores = Runtime.getRuntime().availableProcessors();
                    ExecutorService pool = Executors.newFixedThreadPool(cores);
                    ParallelXO parallelXO = new ParallelXO(pool, false);
                    endings = parallelXO.explore(startBoard);
                    parallelXO.shutdown();
                    info = " (using " + cores + " threads)";
                } else {
                    ExecutorService virtualExec = Executors.newVirtualThreadPerTaskExecutor();
                    ParallelXO parallelXO = new ParallelXO(virtualExec, true);
                    endings = parallelXO.explore(startBoard);
                    parallelXO.shutdown();
                    info = " (Project Loom)";
                }
            } catch (Exception ex) {
                long elapsedMs = (System.nanoTime() - startTime) / 1_000_000;
                String errorMsg = "Error: " + ex.getMessage() + "\n";
                if (strategy.equals("Virtual Threads") && ex instanceof UnsupportedOperationException) {
                    errorMsg += "Virtual threads require Java 21+.\n";
                }
                final String finalError = errorMsg;
                SwingUtilities.invokeLater(() -> outputArea.setText(finalError));
                enableButtons(true);
                return;
            }

            long elapsedMs = (System.nanoTime() - startTime) / 1_000_000;
            final int count = endings.size();
            final String resultText = String.format(
                "Strategy: %s%s\nTime: %d ms\nUnique terminal boards: %d\n",
                strategy, info, elapsedMs, count
            );
            SwingUtilities.invokeLater(() -> {
                outputArea.setText(resultText);
                enableButtons(true);
            });
        }).start();
    }

    // ---------- Parallel solve with live thread logging ----------
    private void runParallelWithLogging() {
        solveWithThreadsButton.setEnabled(false);
        exploreButton.setEnabled(false);
        resetButton.setEnabled(false);
        outputArea.setText(""); // clear previous
        outputArea.append("=== PARALLEL SOLVING WITH THREAD ACTIVITY ===\n");
        outputArea.append("Each line shows which thread is exploring which board.\n\n");

        Board startBoard = new Board(currentBoard);
        String selectedStrategy = (String) strategyCombo.getSelectedItem();
        
        // Force use of parallel strategies only for this demo
        String strategy = selectedStrategy;
        if (strategy.equals("Single Thread")) {
            outputArea.append("Single thread does not show concurrency. Switching to Fixed Thread Pool.\n");
            strategy = "Fixed Thread Pool";
        }
        
        final String finalStrategy = strategy;

        new Thread(() -> {
            ExecutorService executor;
            boolean isVirtual = false;
            int cores = Runtime.getRuntime().availableProcessors();
            
            if (finalStrategy.equals("Fixed Thread Pool")) {
                executor = Executors.newFixedThreadPool(cores);
            } else {
                try {
                    executor = Executors.newVirtualThreadPerTaskExecutor();
                    isVirtual = true;
                } catch (Throwable t) {
                    SwingUtilities.invokeLater(() -> {
                        outputArea.append("Virtual threads not available. Falling back to fixed pool.\n");
                    });
                    executor = Executors.newFixedThreadPool(cores);
                    isVirtual = false;
                }
            }

            ParallelXOWithLogging explorer = new ParallelXOWithLogging(executor, outputArea, isVirtual);
            long startTime = System.nanoTime();
            Set<Board> endings = explorer.explore(startBoard);
            long elapsedMs = (System.nanoTime() - startTime) / 1_000_000;
            explorer.shutdown();

            final long elapsed = elapsedMs;
            final int count = endings.size();
            SwingUtilities.invokeLater(() -> {
                outputArea.append(String.format("\n=== RESULT ===\nTime: %d ms\nUnique terminal boards: %d\n", elapsed, count));
                enableButtons(true);
            });
        }).start();
    }

    private void enableButtons(boolean enabled) {
        exploreButton.setEnabled(enabled);
        solveWithThreadsButton.setEnabled(enabled);
        resetButton.setEnabled(enabled);
    }

    // ------------------------------------------------------------------
    // Simplified ParallelXO for the comparison (no logging overhead)
    // ------------------------------------------------------------------
    static class ParallelXO {
        private final ExecutorService executor;
        private final ThreadLocal<Board> threadLocalBoard = ThreadLocal.withInitial(Board::new);
        private final Set<Board> results = ConcurrentHashMap.newKeySet();
        private final AtomicInteger pendingTasks = new AtomicInteger(0);
        private final Object lock = new Object();

        ParallelXO(ExecutorService executor, boolean dummy) {
            this.executor = executor;
        }

        Set<Board> explore(Board start) {
            results.clear();
            pendingTasks.set(0);
            synchronized (lock) {
                submitTask(new Board(start));
                try {
                    while (pendingTasks.get() > 0) lock.wait();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }
            return new HashSet<>(results);
        }

        private void submitTask(Board snapshot) {
            pendingTasks.incrementAndGet();
            executor.submit(() -> {
                try {
                    Board local = threadLocalBoard.get();
                    local.copyFrom(snapshot);
                    if (local.isGameOver()) {
                        results.add(new Board(local));
                        return;
                    }
                    char player = local.getCurrentPlayer();
                    for (int[] move : local.getAvailableMoves()) {
                        int r = move[0], c = move[1];
                        local.makeMove(r, c, player);
                        Board childSnapshot = new Board(local);
                        local.undoMove(r, c);
                        submitTask(childSnapshot);
                    }
                } finally {
                    if (pendingTasks.decrementAndGet() == 0) {
                        synchronized (lock) { lock.notify(); }
                    }
                }
            });
        }

        void shutdown() { executor.shutdown(); }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new TicTacToeExplorerGUI().setVisible(true));
    }
}