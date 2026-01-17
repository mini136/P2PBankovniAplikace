package cz.spsejecna.pv.banknode;

import cz.spsejecna.pv.banknode.network.TCPServerManager;
import cz.spsejecna.pv.banknode.protocol.CommandProcessor;
import cz.spsejecna.pv.banknode.utils.ConfigManager;
import cz.spsejecna.pv.banknode.utils.Statistics;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * BankNodeApplication - Main Entry Point
 * P2P Bank Node - HACKER EDITION
 */
public class BankNodeApplication {
    private static final Logger logger = LoggerFactory.getLogger(BankNodeApplication.class);

    private final TCPServerManager serverManager;
    private final Thread shutdownHook;

    public BankNodeApplication() {
        // Inicializuj command processor
        CommandProcessor commandProcessor = new CommandProcessor();

        // Inicializuj server manager
        this.serverManager = new TCPServerManager(commandProcessor);

        // Registruj shutdown hook pro graceful shutdown
        this.shutdownHook = new Thread(this::shutdown, "ShutdownHook");
        Runtime.getRuntime().addShutdownHook(shutdownHook);
    }

    /**
     * Spustí bankovní node
     */
    public void start() {
        try {
            ConfigManager config = ConfigManager.getInstance();

            logger.info("=".repeat(60));
            logger.info("P2P BANK NODE - HACKER EDITION");
            logger.info("=".repeat(60));
            logger.info("Bank IP: {}", config.getLocalIp());
            logger.info("Port: {}", config.getPort());
            logger.info("Proxy enabled: {}", config.isProxyEnabled());
            logger.info("Hacker mode: {}", config.isHackerMode());
            logger.info("Worker threads: {}", config.getConsumerWorkers());
            logger.info("Scan workers: {}", config.getScanWorkers());
            logger.info("=".repeat(60));

            // Spusť TCP server
            serverManager.start();

            logger.info("Bank node started successfully");
            logger.info("Ready to accept connections on port {}", config.getPort());
            logger.info("Press Ctrl+C to stop");

            // Počkej dokud server běží
            waitForShutdown();

        } catch (Exception e) {
            logger.error("Failed to start bank node", e);
            System.exit(1);
        }
    }

    /**
     * Čeká dokud není zavolán shutdown
     */
    private void waitForShutdown() {
        try {
            while (serverManager.isRunning()) {
                Thread.sleep(1000);

                // Každých 60 sekund vypiš statistiky
                if (System.currentTimeMillis() % 60000 < 1000) {
                    Statistics.getInstance().logSnapshot();
                }
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    /**
     * Graceful shutdown
     */
    private void shutdown() {
        logger.info("Shutting down bank node...");

        try {
            serverManager.stop();
            logger.info("Bank node stopped successfully");
        } catch (Exception e) {
            logger.error("Error during shutdown", e);
        }
    }

    /**
     * Main entry point
     */
    public static void main(String[] args) {
        // Banner
        printBanner();

        try {
            BankNodeApplication app = new BankNodeApplication();
            app.start();
        } catch (Exception e) {
            logger.error("Fatal error", e);
            System.exit(1);
        }
    }

    /**
     * Vypíše banner do konzole
     */
    private static void printBanner() {
        String banner = """

                ╔═══════════════════════════════════════════════════════════╗
                ║                                                                                 ║
                ║          P2P BANK NODE - HACKER EDITION,                             ║
                ║                                                                                 ║
                ║          Producer/Consumer Architecture,                            ║
                ║          Network Discovery & Robbery Planning,                      ║
                ║                                                                                 ║
                ║          Made with Java 17,                                                ║
                ║                                                                                 ║
                ╚═══════════════════════════════════════════════════════════╝

                """;

        System.out.println(banner);
    }
}
