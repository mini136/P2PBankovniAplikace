package cz.spsejecna.pv.banknode.network;

import cz.spsejecna.pv.banknode.protocol.CommandProcessor;
import cz.spsejecna.pv.banknode.utils.ConfigManager;
import cz.spsejecna.pv.banknode.utils.Statistics;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.SocketTimeoutException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;

/**
 * TCPServerManager - Facade Pattern
 * Řídí lifecycle TCP serveru a všech jeho komponent
 */
public class TCPServerManager {
    private static final Logger logger = LoggerFactory.getLogger(TCPServerManager.class);
    
    private ServerSocket serverSocket;
    private BlockingQueue<ClientTask> taskQueue;
    private Thread producerThread;
    private List<Thread> consumerThreads;
    private ConnectionProducer producer;
    private List<ClientConsumer> consumers;
    private CommandProcessor commandProcessor;
    
    private volatile boolean running = false;

    public TCPServerManager(CommandProcessor commandProcessor) {
        this.commandProcessor = commandProcessor;
        this.consumerThreads = new ArrayList<>();
        this.consumers = new ArrayList<>();
    }

    /**
     * Spustí server
     */
    public void start() throws IOException {
        if (running) {
            logger.warn("Server already running");
            return;
        }

        ConfigManager config = ConfigManager.getInstance();
        int port = config.getPort();
        int queueSize = config.getTaskQueueSize();
        int workerCount = config.getConsumerWorkers();
        int acceptTimeout = config.getAcceptTimeout();

        logger.info("Starting TCP Server on port {}", port);
        logger.info("Task queue size: {}, Worker count: {}", queueSize, workerCount);

        // Vytvoř ServerSocket
        serverSocket = new ServerSocket(port);
        serverSocket.setSoTimeout(acceptTimeout);
        logger.info("ServerSocket listening on port {}", port);

        // Vytvoř task queue
        taskQueue = new LinkedBlockingQueue<>(queueSize);

        // Vytvoř a spusť producer
        producer = new ConnectionProducer(serverSocket, taskQueue);
        producerThread = new Thread(producer, "ConnectionProducer");
        producerThread.start();
        logger.info("ConnectionProducer started");

        // Vytvoř a spusť consumers
        for (int i = 0; i < workerCount; i++) {
            ClientConsumer consumer = new ClientConsumer(i, taskQueue, commandProcessor);
            consumers.add(consumer);
            
            Thread consumerThread = new Thread(consumer, "Consumer-" + i);
            consumerThreads.add(consumerThread);
            consumerThread.start();
        }
        logger.info("{} consumer workers started", workerCount);

        running = true;
        logger.info("TCP Server started successfully on port {}", port);
    }

    /**
     * Zastaví server (graceful shutdown)
     */
    public void stop() {
        if (!running) {
            logger.warn("Server not running");
            return;
        }

        logger.info("Stopping TCP Server (graceful shutdown)");
        running = false;

        // Zastav producer
        if (producer != null) {
            producer.stop();
        }

        // Zavři ServerSocket (ukončí accept loop)
        if (serverSocket != null && !serverSocket.isClosed()) {
            try {
                serverSocket.close();
                logger.info("ServerSocket closed");
            } catch (IOException e) {
                logger.error("Error closing ServerSocket", e);
            }
        }

        // Počkej na producer thread
        if (producerThread != null && producerThread.isAlive()) {
            try {
                producerThread.join(5000);
                if (producerThread.isAlive()) {
                    logger.warn("Producer thread did not stop in time");
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }

        // Zastav consumers
        for (ClientConsumer consumer : consumers) {
            consumer.stop();
        }

        // Počkej na consumer threads
        for (Thread thread : consumerThreads) {
            if (thread.isAlive()) {
                try {
                    thread.join(5000);
                    if (thread.isAlive()) {
                        logger.warn("Consumer thread {} did not stop in time", thread.getName());
                    }
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }
        }

        // Vypiš statistiky
        Statistics.getInstance().logSnapshot();

        logger.info("TCP Server stopped");
    }

    /**
     * Zjistí zdali server běží
     */
    public boolean isRunning() {
        return running;
    }

    /**
     * Vrátí počet čekajících tasků ve frontě
     */
    public int getQueueSize() {
        return taskQueue != null ? taskQueue.size() : 0;
    }

    /**
     * Vrátí statistiky
     */
    public Statistics.StatisticsSnapshot getStatistics() {
        return Statistics.getInstance().getSnapshot();
    }
}
