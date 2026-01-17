package cz.spsejecna.pv.banknode.business.hacker;

import cz.spsejecna.pv.banknode.data.model.BankInfo;
import cz.spsejecna.pv.banknode.utils.ConfigManager;
import cz.spsejecna.pv.banknode.utils.IPHelper;
import cz.spsejecna.pv.banknode.utils.Statistics;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.net.SocketTimeoutException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.*;

/**
 * NetworkScanner - HACKER
 * Producer/Consumer pattern pro paralelní scan sítě
 * Hledá běžící banky a zjišťuje jejich BA a BN
 */
public class NetworkScanner {
    private static final Logger logger = LoggerFactory.getLogger(NetworkScanner.class);

    private final int scanTimeout;
    private final int workerCount;
    private final int port;
    private final String myIp;

    public NetworkScanner() {
        ConfigManager config = ConfigManager.getInstance();
        this.scanTimeout = config.getScanTimeout();
        this.workerCount = config.getScanWorkers();
        this.port = config.getPort();
        this.myIp = config.getLocalIp();
    }

    /**
     * Provede scan celé sítě a vrátí seznam bank
     */
    public List<BankInfo> scanNetwork() {
        logger.info("Starting network scan (workers: {}, timeout: {}ms)", workerCount, scanTimeout);
        long startTime = System.currentTimeMillis();

        // Vygeneruj seznam IP adres k prohledání
        List<String> ipsToScan = IPHelper.generateIpRange(myIp);
        logger.info("Generated {} IPs to scan", ipsToScan.size());

        // Fronty pro producer/consumer
        BlockingQueue<String> scanQueue = new LinkedBlockingQueue<>(ipsToScan.size());
        BlockingQueue<BankInfo> discoveredQueue = new LinkedBlockingQueue<>();

        // Vlož IP do fronty (producer)
        for (String ip : ipsToScan) {
            scanQueue.offer(ip);
        }

        // Spusť worker pool (consumers)
        ExecutorService executorService = Executors.newFixedThreadPool(workerCount);
        CountDownLatch workersFinished = new CountDownLatch(workerCount);

        for (int i = 0; i < workerCount; i++) {
            int workerId = i;
            executorService.submit(() -> {
                try {
                    scanWorker(workerId, scanQueue, discoveredQueue);
                } finally {
                    workersFinished.countDown();
                }
            });
        }

        // Počkej na dokončení všech workerů
        try {
            workersFinished.await();
        } catch (InterruptedException e) {
            logger.error("Network scan interrupted", e);
            Thread.currentThread().interrupt();
        }

        // Ukončit executor
        executorService.shutdown();

        // Sbírej výsledky
        List<BankInfo> discoveredBanks = new ArrayList<>();
        discoveredQueue.drainTo(discoveredBanks);

        long duration = System.currentTimeMillis() - startTime;
        logger.info("Network scan completed in {}ms: found {} banks", duration, discoveredBanks.size());

        // Log summary
        for (BankInfo bank : discoveredBanks) {
            logger.info("Discovered: {}", bank);
        }

        return discoveredBanks;
    }

    /**
     * Worker pro scanování (consumer)
     */
    private void scanWorker(int workerId, BlockingQueue<String> scanQueue,
            BlockingQueue<BankInfo> discoveredQueue) {
        logger.debug("Scan worker {} started", workerId);

        while (true) {
            String ip = scanQueue.poll();
            if (ip == null) {
                break; // Fronta prázdná, končím
            }

            try {
                BankInfo bankInfo = scanBank(ip);
                if (bankInfo != null) {
                    discoveredQueue.offer(bankInfo);
                    logger.info("Worker-{} discovered bank: {}", workerId, bankInfo);
                }
            } catch (Exception e) {
                logger.debug("Worker-{} scan failed for {}: {}", workerId, ip, e.getMessage());
            }
        }

        logger.debug("Scan worker {} finished", workerId);
    }

    /**
     * Naskenuje jednu banku
     */
    private BankInfo scanBank(String ip) {
        Statistics.getInstance().incrementScanAttempts();

        Socket socket = null;
        try {
            // Pokus o spojení s timeoutem
            socket = new Socket();
            socket.connect(new InetSocketAddress(ip, port), scanTimeout);
            socket.setSoTimeout(scanTimeout);

            PrintWriter writer = new PrintWriter(
                    socket.getOutputStream(), true, StandardCharsets.UTF_8);
            BufferedReader reader = new BufferedReader(
                    new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));

            // 1. Ověř že běží banka (BC příkaz)
            writer.println("BC");
            String bcResponse = reader.readLine();

            if (bcResponse == null || !bcResponse.startsWith("BC ")) {
                return null; // Není banka
            }

            // 2. Zjisti celkovou částku (BA příkaz)
            writer.println("BA");
            String baResponse = reader.readLine();

            if (baResponse == null || !baResponse.startsWith("BA ")) {
                return null; // Chybná odpověď
            }

            long totalAmount = Long.parseLong(baResponse.substring(3).trim());

            // 3. Zjisti počet klientů (BN příkaz)
            writer.println("BN");
            String bnResponse = reader.readLine();

            if (bnResponse == null || !bnResponse.startsWith("BN ")) {
                return null; // Chybná odpověď
            }

            int clientCount = Integer.parseInt(bnResponse.substring(3).trim());

            // Úspěch
            Statistics.getInstance().incrementScanSuccesses();
            return new BankInfo(ip, totalAmount, clientCount);

        } catch (SocketTimeoutException e) {
            // Timeout je normální při scanu
            return null;
        } catch (Exception e) {
            // Jakákoliv jiná chyba
            logger.trace("Scan error for {}: {}", ip, e.getMessage());
            return null;
        } finally {
            if (socket != null && !socket.isClosed()) {
                try {
                    socket.close();
                } catch (Exception e) {
                    // Ignoruj
                }
            }
        }
    }
}
