package cz.spsejecna.pv.banknode.network;

import java.net.Socket;

/**
 * ClientTask - představuje úlohu pro zpracování klienta
 * Používá se v Task Queue mezi Producer a Consumer
 */
public class ClientTask {
    private final Socket socket;
    private final String remoteAddress;
    private final long receivedAt;

    public ClientTask(Socket socket) {
        this.socket = socket;
        this.remoteAddress = socket.getRemoteSocketAddress().toString();
        this.receivedAt = System.currentTimeMillis();
    }

    public Socket getSocket() {
        return socket;
    }

    public String getRemoteAddress() {
        return remoteAddress;
    }

    public long getReceivedAt() {
        return receivedAt;
    }

    public long getWaitTime() {
        return System.currentTimeMillis() - receivedAt;
    }
}
