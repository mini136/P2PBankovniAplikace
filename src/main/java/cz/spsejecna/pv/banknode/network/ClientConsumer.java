package cz.spsejecna.pv.banknode.network;

import cz.spsejecna.pv.banknode.protocol.CommandProcessor;
import cz.spsejecna.pv.banknode.utils.Statistics;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;
import java.net.SocketTimeoutException;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.TimeUnit;

/**
 * ClientConsumer - Consumer Pattern
 * Takes tasks from queue and handles client requests with timeout protection
 */
public class ClientConsumer implements Runnable {
    private static final Logger logger = LoggerFactory.getLogger(ClientConsumer.class);
    
    private final int workerId;
    private final BlockingQueue<ClientTask> taskQueue;
    private final CommandProcessor commandProcessor;
    private volatile boolean running = true;

    public ClientConsumer(int workerId, BlockingQueue<ClientTask> taskQueue, 
                         CommandProcessor commandProcessor) {
        this.workerId = workerId;
        this.taskQueue = taskQueue;
        this.commandProcessor = commandProcessor;
    }

    @Override
    public void run() {
        logger.info("Consumer-{} started", workerId);
        
        while (running) {
            try {
                // Vezmi task z fronty (timeout 1s pro kontrolu running flag)
                ClientTask task = taskQueue.poll(1, TimeUnit.SECONDS);
                
                if (task == null) {
                    continue; // Timeout, zkontroluj running flag
                }
                
                // Zpracuj klienta
                handleClient(task);
                
            } catch (InterruptedException e) {
                logger.info("Consumer-{} interrupted", workerId);
                Thread.currentThread().interrupt();
                break;
            }
        }
        
        logger.info("Consumer-{} stopped", workerId);
    }

    private void handleClient(ClientTask task) {
        Socket socket = task.getSocket();
        String remoteAddr = task.getRemoteAddress();
        
        try {
            logger.debug("Consumer-{} handling client from {} (waited {}ms)", 
                workerId, remoteAddr, task.getWaitTime());
            
            // Reader a Writer s UTF-8
            BufferedReader reader = new BufferedReader(
                new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
            PrintWriter writer = new PrintWriter(
                socket.getOutputStream(), true, StandardCharsets.UTF_8);
            
            // Čti příkazy dokud klient neukončí spojení nebo nevyprší timeout
            String line;
            while ((line = reader.readLine()) != null) {
                line = line.trim();
                
                if (line.isEmpty()) {
                    continue; // Ignoruj prázdné řádky
                }
                
                logger.info("Consumer-{} received from {}: {}", workerId, remoteAddr, line);
                
                // Zpracuj příkaz
                long start = System.currentTimeMillis();
                String response = commandProcessor.process(line, remoteAddr);
                long duration = System.currentTimeMillis() - start;
                
                // Odešli odpověď
                writer.println(response);
                
                logger.info("Consumer-{} responded to {} ({}ms): {}", 
                    workerId, remoteAddr, duration, response);
                
                Statistics.getInstance().incrementCommands();
            }
            
        } catch (SocketTimeoutException e) {
            logger.warn("Consumer-{} timeout for client {}", workerId, remoteAddr);
        } catch (IOException e) {
            logger.debug("Consumer-{} client {} disconnected: {}", 
                workerId, remoteAddr, e.getMessage());
        } catch (Exception e) {
            logger.error("Consumer-{} error handling client {}", workerId, remoteAddr, e);
        } finally {
            // Zavři socket
            try {
                socket.close();
            } catch (IOException e) {
                logger.error("Failed to close socket", e);
            }
            
            Statistics.getInstance().decrementActiveConnections();
            logger.debug("Consumer-{} finished with client {}", workerId, remoteAddr);
        }
    }

    public void stop() {
        logger.info("Stopping Consumer-{}", workerId);
        running = false;
    }
}
