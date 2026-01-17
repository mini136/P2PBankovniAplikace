package cz.spsejecna.pv.banknode.business;

import cz.spsejecna.pv.banknode.exception.BankException;
import cz.spsejecna.pv.banknode.exception.NetworkException;
import cz.spsejecna.pv.banknode.exception.TimeoutException;
import cz.spsejecna.pv.banknode.utils.ConfigManager;
import cz.spsejecna.pv.banknode.utils.Statistics;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.net.SocketTimeoutException;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.Semaphore;

/**
 * ProxyService - ESSENTIALS
 * Proxy pro AD/AW/AB příkazy s cizí IP
 * Používá Semaphore pro limit paralelních spojení
 */
public class ProxyService {
    private static final Logger logger = LoggerFactory.getLogger(ProxyService.class);
    private static ProxyService instance;

    private final Semaphore connectionSemaphore;
    private final int timeout;
    private final int port;

    private ProxyService() {
        ConfigManager config = ConfigManager.getInstance();
        this.connectionSemaphore = new Semaphore(config.getProxyMaxConnections());
        this.timeout = config.getProxyTimeout();
        this.port = config.getPort();
    }

    public static synchronized ProxyService getInstance() {
        if (instance == null) {
            instance = new ProxyService();
        }
        return instance;
    }

    /**
     * Přepošle příkaz na cílovou banku a vrátí odpověď
     * 
     * @param targetIp IP cílové banky
     * @param command  Kompletní příkaz (např. "AD 10001/10.1.2.3 1000")
     * @return Odpověď od cílové banky
     * @throws BankException Pokud dojde k chybě
     */
    public String forwardCommand(String targetIp, String command) throws BankException {
        long startTime = System.currentTimeMillis();

        // Získej permit ze semaforu (limit spojení)
        try {
            if (!connectionSemaphore.tryAcquire()) {
                throw new NetworkException("Too many active proxy connections, try again later");
            }
        } catch (Exception e) {
            throw new NetworkException("Error acquiring proxy connection");
        }

        Socket socket = null;
        try {
            logger.debug("PROXY: Forwarding to {} -> {}", targetIp, command);

            // Vytvoř socket s timeoutem
            socket = new Socket();
            socket.connect(new InetSocketAddress(targetIp, port), timeout);
            socket.setSoTimeout(timeout);

            // Připrav IO streamy
            PrintWriter writer = new PrintWriter(
                    socket.getOutputStream(), true, StandardCharsets.UTF_8);
            BufferedReader reader = new BufferedReader(
                    new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));

            // Pošli příkaz
            writer.println(command);

            // Přečti odpověď
            String response = reader.readLine();

            if (response == null) {
                throw new NetworkException("Target bank closed connection without response");
            }

            long duration = System.currentTimeMillis() - startTime;
            logger.info("PROXY: {} -> {} ({}ms): {}", targetIp, command, duration, response);

            Statistics.getInstance().incrementProxyCalls();

            return response;

        } catch (SocketTimeoutException e) {
            logger.warn("PROXY: Timeout connecting to {}", targetIp);
            throw new TimeoutException("proxy k " + targetIp);
        } catch (IOException e) {
            logger.error("PROXY: Network error to {}: {}", targetIp, e.getMessage());
            throw new NetworkException("Cannot connect to bank " + targetIp + ": " + e.getMessage());
        } finally {
            // Zavři socket
            if (socket != null && !socket.isClosed()) {
                try {
                    socket.close();
                } catch (IOException e) {
                    logger.error("Failed to close proxy socket", e);
                }
            }

            // Vrať permit
            connectionSemaphore.release();
        }
    }

    /**
     * Zjistí zdali je proxy funkce povolená
     */
    public boolean isEnabled() {
        return ConfigManager.getInstance().isProxyEnabled();
    }
}
