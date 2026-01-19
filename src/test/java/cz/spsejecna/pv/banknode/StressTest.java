package cz.spsejecna.pv.banknode;

import java.io.*;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.*;

/**
 * Stress Test - Performance testing tool for P2P Bank Node
 * 
 * Launches multiple threads, each sending random commands
 * Measures: throughput, latency, error rate, success rate, percentiles
 * (P50-P99)
 * 
 * @version 1.1.0 - Added bank IP auto-detection and comprehensive metrics
 */
public class StressTest {
    private static final String HOST = "localhost";
    private static final int PORT = 65530;

    // Test konfigurace
    private static final int NUM_THREADS = 50; // Počet paralelních klientů
    private static final int COMMANDS_PER_THREAD = 20; // Příkazů na thread
    private static final int DURATION_SECONDS = 60; // Jak dlouho test běží (0 = jen COMMANDS_PER_THREAD)
    private static final boolean CONTINUOUS = true; // true = běží kontinuálně po dobu DURATION_SECONDS

    // Metriky
    private static final AtomicLong totalCommands = new AtomicLong(0);
    private static final AtomicLong successfulCommands = new AtomicLong(0);
    private static final AtomicLong failedCommands = new AtomicLong(0);
    private static final AtomicLong totalLatency = new AtomicLong(0);
    private static final ConcurrentHashMap<String, AtomicLong> commandStats = new ConcurrentHashMap<>();
    private static final List<Long> latencies = new CopyOnWriteArrayList<>();

    private static String bankIp = null; // Detekovaná IP serveru

    private static volatile boolean running = true;

    public static void main(String[] args) throws InterruptedException {
        System.out.println("╔═══════════════════════════════════════════════════════════════╗");
        System.out.println("║          P2P BANK NODE - STRESS TEST                          ║");
        System.out.println("╚═══════════════════════════════════════════════════════════════╝");
        System.out.println();
        System.out.println("Configuration:");
        System.out.println("  Host: " + HOST + ":" + PORT);
        System.out.println("  Threads: " + NUM_THREADS);
        System.out.println("  Commands per thread: " + COMMANDS_PER_THREAD);
        System.out.println("  Duration: " + (CONTINUOUS ? DURATION_SECONDS + " seconds" : "N/A"));
        System.out.println("  Mode: " + (CONTINUOUS ? "CONTINUOUS" : "FIXED"));
        System.out.println();
        System.out.println("Starting stress test...");
        System.out.println();

        // Test connectivity and get bank IP
        System.out.println("Detecting bank IP...");
        bankIp = detectBankIp();
        if (bankIp == null) {
            System.err.println("ERROR: Cannot connect to server at " + HOST + ":" + PORT);
            System.err.println("Make sure the server is running!");
            System.exit(1);
        }
        System.out.println("Bank IP detected: " + bankIp);
        System.out.println();

        ExecutorService executor = Executors.newFixedThreadPool(NUM_THREADS);
        long startTime = System.currentTimeMillis();

        // Spusť monitoring thread
        Thread monitorThread = new Thread(() -> monitorProgress(startTime));
        monitorThread.setDaemon(true);
        monitorThread.start();

        // Spusť worker threads
        List<Future<?>> futures = new ArrayList<>();
        for (int i = 0; i < NUM_THREADS; i++) {
            final int threadId = i;
            Future<?> future = executor.submit(() -> workerThread(threadId, startTime));
            futures.add(future);
        }

        // Čekej na dokončení nebo timeout
        if (CONTINUOUS) {
            Thread.sleep(DURATION_SECONDS * 1000L);
            running = false;
        }

        // Čekej na všechny workers
        for (Future<?> future : futures) {
            try {
                future.get();
            } catch (Exception e) {
                e.printStackTrace();
            }
        }

        executor.shutdown();
        executor.awaitTermination(10, TimeUnit.SECONDS);

        long endTime = System.currentTimeMillis();

        // Vyprintuj finální statistiky
        printFinalStats(startTime, endTime);
    }

    /**
     * Detekuje IP serveru pomocí BC příkazu
     */
    private static String detectBankIp() {
        try {
            String response = sendCommand("BC");
            if (response != null && response.startsWith("BC ")) {
                return response.substring(3).trim();
            }
            return null;
        } catch (Exception e) {
            return null;
        }
    }

    /**
     * Worker thread - posílá příkazy
     */
    private static void workerThread(int threadId, long testStartTime) {
        Random random = new Random(threadId);
        int commandCount = 0;

        // Debug: verify bankIp is set
        if (bankIp == null) {
            System.err.println("Thread-" + threadId + " ERROR: bankIp is null!");
            return;
        }

        while (running) {
            if (!CONTINUOUS && commandCount >= COMMANDS_PER_THREAD) {
                break;
            }

            try {
                // Vyber random příkaz
                String command = generateRandomCommand(random, threadId);

                // Pošli příkaz a měř latency
                long start = System.nanoTime();
                String response = sendCommand(command);
                long latency = (System.nanoTime() - start) / 1_000_000; // ms

                // Updatuj statistiky
                totalCommands.incrementAndGet();
                totalLatency.addAndGet(latency);
                latencies.add(latency);

                if (response.startsWith("OK")) {
                    successfulCommands.incrementAndGet();
                } else {
                    failedCommands.incrementAndGet();
                }

                // Track per-command stats
                String cmdCode = command.split("\\s+")[0];
                commandStats.computeIfAbsent(cmdCode, k -> new AtomicLong(0)).incrementAndGet();

                commandCount++;

                // Malá pauza aby to nebylo moc agresivní
                if (CONTINUOUS) {
                    Thread.sleep(random.nextInt(10)); // 0-10ms
                }

            } catch (Exception e) {
                failedCommands.incrementAndGet();
                totalCommands.incrementAndGet();

                // Log first 5 errors to see what's wrong
                if (failedCommands.get() <= 5) {
                    System.err.println("Thread-" + threadId + " ERROR: " + e.getMessage());
                    e.printStackTrace();
                }
            }
        }
    }

    /**
     * Generate random command
     */
    private static String generateRandomCommand(Random random, int threadId) {
        int cmdType = random.nextInt(9);
        int account;

        switch (cmdType) {
            case 0:
                return "BC";
            case 1:
                // AC - create account (using real server IP!)
                account = 10000 + random.nextInt(90000);
                return "AC " + account + "/" + bankIp;
            case 2:
                // AD - deposit (using real server IP!)
                account = 10000 + random.nextInt(90000);
                long depositAmount = 100 + random.nextInt(9900);
                return "AD " + account + "/" + bankIp + " " + depositAmount;
            case 3:
                // AW - withdrawal (using real server IP!)
                account = 10000 + random.nextInt(90000);
                long withdrawAmount = 100 + random.nextInt(5000);
                return "AW " + account + "/" + bankIp + " " + withdrawAmount;
            case 4:
                // AB - balance (using real server IP!)
                account = 10000 + random.nextInt(90000);
                return "AB " + account + "/" + bankIp;
            case 5:
                // AR - remove (likely to fail - account has balance)
                account = 10000 + random.nextInt(90000);
                return "AR " + account + "/" + bankIp;
            case 6:
                return "BA";
            case 7:
                return "BN";
            case 8:
                // RP - robbery plan (HACKER)
                long robberyAmount = 100000 + random.nextInt(900000);
                return "RP " + robberyAmount;
            default:
                return "BC";
        }
    }

    /**
     * Send command to server and return response
     */
    private static String sendCommand(String command) throws IOException {
        try (Socket socket = new Socket(HOST, PORT)) {
            socket.setSoTimeout(5000); // 5s timeout

            PrintWriter writer = new PrintWriter(
                    socket.getOutputStream(), true, StandardCharsets.UTF_8);
            BufferedReader reader = new BufferedReader(
                    new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));

            writer.println(command);
            String response = reader.readLine();

            return response != null ? response : "ER No response";
        }
    }

    /**
     * Monitor progress every 5 seconds
     */
    private static void monitorProgress(long startTime) {
        long lastTotal = 0;
        long lastTime = startTime;

        while (running) {
            try {
                Thread.sleep(5000); // každých 5s

                long now = System.currentTimeMillis();
                long elapsed = (now - startTime) / 1000;
                long total = totalCommands.get();
                long success = successfulCommands.get();
                long failed = failedCommands.get();

                // Throughput za poslední interval
                long intervalCommands = total - lastTotal;
                long intervalTime = (now - lastTime) / 1000;
                double intervalThroughput = intervalTime > 0 ? intervalCommands / (double) intervalTime : 0;

                // Celkový throughput
                double overallThroughput = elapsed > 0 ? total / (double) elapsed : 0;

                // Průměrná latence
                double avgLatency = total > 0 ? totalLatency.get() / (double) total : 0;

                System.out.printf("[%3ds] Commands: %6d | Success: %6d (%.1f%%) | Failed: %6d | " +
                        "Throughput: %.1f cmd/s | Avg Latency: %.2f ms%n",
                        elapsed, total, success,
                        total > 0 ? (success * 100.0 / total) : 0,
                        failed, intervalThroughput, avgLatency);

                lastTotal = total;
                lastTime = now;

            } catch (InterruptedException e) {
                break;
            }
        }
    }

    /**
     * Vyprintuje finální statistiky
     */
    private static void printFinalStats(long startTime, long endTime) {
        long duration = (endTime - startTime) / 1000;
        long total = totalCommands.get();
        long success = successfulCommands.get();
        long failed = failedCommands.get();

        System.out.println();
        System.out.println("╔═══════════════════════════════════════════════════════════════╗");
        System.out.println("║                    FINAL STATISTICS                           ║");
        System.out.println("╚═══════════════════════════════════════════════════════════════╝");
        System.out.println();
        System.out.println("Duration: " + duration + " seconds");
        System.out.println("Total commands: " + total);
        System.out.println("Successful: " + success + " (" + String.format("%.2f%%", success * 100.0 / total) + ")");
        System.out.println("Failed: " + failed + " (" + String.format("%.2f%%", failed * 100.0 / total) + ")");
        System.out.println();
        System.out.println("Throughput: " + String.format("%.2f", total / (double) duration) + " commands/second");
        System.out.println("Average latency: " + String.format("%.2f", totalLatency.get() / (double) total) + " ms");

        // Latency percentiles
        if (!latencies.isEmpty()) {
            List<Long> sortedLatencies = new ArrayList<>(latencies);
            Collections.sort(sortedLatencies);

            System.out.println();
            System.out.println("Latency percentiles:");
            System.out.println("  P50: " + getPercentile(sortedLatencies, 50) + " ms");
            System.out.println("  P75: " + getPercentile(sortedLatencies, 75) + " ms");
            System.out.println("  P90: " + getPercentile(sortedLatencies, 90) + " ms");
            System.out.println("  P95: " + getPercentile(sortedLatencies, 95) + " ms");
            System.out.println("  P99: " + getPercentile(sortedLatencies, 99) + " ms");
            System.out.println("  Max: " + sortedLatencies.get(sortedLatencies.size() - 1) + " ms");
        }

        // Per-command statistics
        System.out.println();
        System.out.println("Commands breakdown:");
        commandStats.entrySet().stream()
                .sorted((a, b) -> b.getValue().get() > a.getValue().get() ? 1 : -1)
                .forEach(entry -> {
                    String cmd = entry.getKey();
                    long count = entry.getValue().get();
                    double percentage = count * 100.0 / total;
                    System.out.printf("  %s: %6d (%.1f%%)%n", cmd, count, percentage);
                });

        System.out.println();
    }

    /**
     * Vypočítá percentil z latencí
     */
    private static long getPercentile(List<Long> sorted, int percentile) {
        int index = (int) Math.ceil(sorted.size() * percentile / 100.0) - 1;
        return sorted.get(Math.max(0, Math.min(index, sorted.size() - 1)));
    }
}
