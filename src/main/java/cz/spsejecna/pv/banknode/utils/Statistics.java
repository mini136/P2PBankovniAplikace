package cz.spsejecna.pv.banknode.utils;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.concurrent.atomic.AtomicLong;

/**
 * Statistics - Observer Pattern / Singleton
 * Thread-safe server statistics with performance monitoring
 */
public class Statistics {
    private static final Logger logger = LoggerFactory.getLogger(Statistics.class);
    private static Statistics instance;

    private final AtomicLong totalConnections = new AtomicLong(0);
    private final AtomicLong activeConnections = new AtomicLong(0);
    private final AtomicLong totalCommands = new AtomicLong(0);
    private final AtomicLong totalErrors = new AtomicLong(0);
    private final AtomicLong totalProxyCalls = new AtomicLong(0);
    private final AtomicLong totalScanAttempts = new AtomicLong(0);
    private final AtomicLong totalScanSuccesses = new AtomicLong(0);
    
    private final long startTime;

    private Statistics() {
        this.startTime = System.currentTimeMillis();
    }

    public static synchronized Statistics getInstance() {
        if (instance == null) {
            instance = new Statistics();
        }
        return instance;
    }

    public void incrementConnections() {
        totalConnections.incrementAndGet();
        activeConnections.incrementAndGet();
    }

    public void decrementActiveConnections() {
        activeConnections.decrementAndGet();
    }

    public void incrementCommands() {
        totalCommands.incrementAndGet();
    }

    public void incrementErrors() {
        totalErrors.incrementAndGet();
    }

    public void incrementProxyCalls() {
        totalProxyCalls.incrementAndGet();
    }

    public void incrementScanAttempts() {
        totalScanAttempts.incrementAndGet();
    }

    public void incrementScanSuccesses() {
        totalScanSuccesses.incrementAndGet();
    }

    public StatisticsSnapshot getSnapshot() {
        return new StatisticsSnapshot(
            totalConnections.get(),
            activeConnections.get(),
            totalCommands.get(),
            totalErrors.get(),
            totalProxyCalls.get(),
            totalScanAttempts.get(),
            totalScanSuccesses.get(),
            System.currentTimeMillis() - startTime
        );
    }

    public void logSnapshot() {
        StatisticsSnapshot snapshot = getSnapshot();
        logger.info("=== SERVER STATISTICS ===");
        logger.info("Uptime: {} seconds", snapshot.uptimeMs / 1000);
        logger.info("Total connections: {}", snapshot.totalConnections);
        logger.info("Active connections: {}", snapshot.activeConnections);
        logger.info("Total commands: {}", snapshot.totalCommands);
        logger.info("Total errors: {}", snapshot.totalErrors);
        logger.info("Total proxy calls: {}", snapshot.totalProxyCalls);
        logger.info("Scan attempts: {}, successes: {}", snapshot.totalScanAttempts, snapshot.totalScanSuccesses);
    }

    public static class StatisticsSnapshot {
        public final long totalConnections;
        public final long activeConnections;
        public final long totalCommands;
        public final long totalErrors;
        public final long totalProxyCalls;
        public final long totalScanAttempts;
        public final long totalScanSuccesses;
        public final long uptimeMs;

        public StatisticsSnapshot(long totalConnections, long activeConnections,
                                 long totalCommands, long totalErrors, long totalProxyCalls,
                                 long totalScanAttempts, long totalScanSuccesses, long uptimeMs) {
            this.totalConnections = totalConnections;
            this.activeConnections = activeConnections;
            this.totalCommands = totalCommands;
            this.totalErrors = totalErrors;
            this.totalProxyCalls = totalProxyCalls;
            this.totalScanAttempts = totalScanAttempts;
            this.totalScanSuccesses = totalScanSuccesses;
            this.uptimeMs = uptimeMs;
        }
    }
}
