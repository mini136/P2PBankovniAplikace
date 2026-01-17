package cz.spsejecna.pv.banknode.network;

import cz.spsejecna.pv.banknode.utils.ConfigManager;
import cz.spsejecna.pv.banknode.utils.Statistics;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.SocketTimeoutException;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.TimeUnit;

/**
 * ConnectionProducer - Producer Pattern
 * Accept loop pro TCP spojení, vkládá do fronty
 */
public class ConnectionProducer implements Runnable {
    private static final Logger logger = LoggerFactory.getLogger(ConnectionProducer.class);
    
    private final ServerSocket serverSocket;
    private final BlockingQueue<ClientTask> taskQueue;
    private final int queueTimeout;
    private volatile boolean running = true;

    public ConnectionProducer(ServerSocket serverSocket, BlockingQueue<ClientTask> taskQueue) {
        this.serverSocket = serverSocket;
        this.taskQueue = taskQueue;
        this.queueTimeout = 5; // timeout pro vložení do fronty (sec)
    }

    @Override
    public void run() {
        logger.info("ConnectionProducer started");
        
        while (running) {
            try {
                // Accept s timeoutem aby se mohl kontrolovat running flag
                Socket clientSocket = serverSocket.accept();
                
                // Nastav timeout pro klienta
                int clientTimeout = ConfigManager.getInstance().getClientTimeout();
                clientSocket.setSoTimeout(clientTimeout);
                
                logger.debug("Connection accepted from {}", clientSocket.getRemoteSocketAddress());
                
                // Vytvoř task
                ClientTask task = new ClientTask(clientSocket);
                
                // Vlož do fronty s timeoutem (backpressure)
                boolean added = taskQueue.offer(task, queueTimeout, TimeUnit.SECONDS);
                
                if (added) {
                    Statistics.getInstance().incrementConnections();
                } else {
                    // Fronta plná - reject connection
                    logger.warn("Task queue full, rejecting connection from {}", 
                        clientSocket.getRemoteSocketAddress());
                    try {
                        clientSocket.close();
                    } catch (IOException e) {
                        logger.error("Failed to close rejected socket", e);
                    }
                }
                
            } catch (SocketTimeoutException e) {
                // Timeout na accept - normální, pokračuj
                continue;
            } catch (InterruptedException e) {
                logger.info("ConnectionProducer interrupted");
                Thread.currentThread().interrupt();
                break;
            } catch (IOException e) {
                if (running) {
                    logger.error("Error accepting connection", e);
                } else {
                    logger.info("ServerSocket closed, stopping producer");
                }
                break;
            }
        }
        
        logger.info("ConnectionProducer stopped");
    }

    public void stop() {
        logger.info("Stopping ConnectionProducer");
        running = false;
    }
}
