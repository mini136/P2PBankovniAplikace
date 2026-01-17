package cz.spsejecna.pv.banknode.utils;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.net.InetAddress;
import java.net.NetworkInterface;
import java.net.SocketException;
import java.net.UnknownHostException;
import java.util.ArrayList;
import java.util.Enumeration;
import java.util.List;
import java.util.regex.Pattern;

/**
 * IPHelper
 * Utility třída pro práci s IP adresami
 */
public class IPHelper {
    private static final Logger logger = LoggerFactory.getLogger(IPHelper.class);
    private static final Pattern IP_PATTERN = Pattern.compile(
            "^((25[0-5]|2[0-4][0-9]|[01]?[0-9][0-9]?)\\.){3}(25[0-5]|2[0-4][0-9]|[01]?[0-9][0-9]?)$");

    /**
     * Získá lokální IP adresu (ne loopback)
     */
    public static String getLocalIp() {
        try {
            Enumeration<NetworkInterface> interfaces = NetworkInterface.getNetworkInterfaces();
            while (interfaces.hasMoreElements()) {
                NetworkInterface networkInterface = interfaces.nextElement();

                if (networkInterface.isLoopback() || !networkInterface.isUp()) {
                    continue;
                }

                Enumeration<InetAddress> addresses = networkInterface.getInetAddresses();
                while (addresses.hasMoreElements()) {
                    InetAddress addr = addresses.nextElement();

                    // IPv4 only, not loopback, not link-local
                    if (addr.getAddress().length == 4 &&
                            !addr.isLoopbackAddress() &&
                            !addr.isLinkLocalAddress()) {
                        String ip = addr.getHostAddress();
                        logger.info("Detected local IP: {}", ip);
                        return ip;
                    }
                }
            }
        } catch (SocketException e) {
            logger.error("Failed to get local IP", e);
        }

        // Fallback
        try {
            String fallbackIp = InetAddress.getLocalHost().getHostAddress();
            logger.warn("Using fallback IP: {}", fallbackIp);
            return fallbackIp;
        } catch (UnknownHostException e) {
            logger.error("Failed to get fallback IP", e);
            return "127.0.0.1";
        }
    }

    /**
     * Validuje IP adresu
     */
    public static boolean isValidIp(String ip) {
        if (ip == null || ip.trim().isEmpty()) {
            return false;
        }
        return IP_PATTERN.matcher(ip.trim()).matches();
    }

    /**
     * Parsuje IP/účet z formátu "account/ip"
     */
    public static class AccountIpPair {
        public final int account;
        public final String ip;

        public AccountIpPair(int account, String ip) {
            this.account = account;
            this.ip = ip;
        }
    }

    public static AccountIpPair parseAccountIp(String input) throws IllegalArgumentException {
        if (input == null || !input.contains("/")) {
            throw new IllegalArgumentException("Format must be account/ip");
        }

        String[] parts = input.trim().split("/", 2);
        if (parts.length != 2) {
            throw new IllegalArgumentException("Format must be account/ip");
        }

        try {
            int account = Integer.parseInt(parts[0].trim());
            String ip = parts[1].trim();

            if (account < 10000 || account > 99999) {
                throw new IllegalArgumentException("Account number must be in range 10000-99999");
            }

            if (!isValidIp(ip)) {
                throw new IllegalArgumentException("Invalid IP address: " + ip);
            }

            return new AccountIpPair(account, ip);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Account number must be an integer");
        }
    }

    /**
     * Zjistí zdali je IP adresa lokální
     */
    public static boolean isLocalIp(String ip, String myIp) {
        return ip != null && ip.equals(myIp);
    }

    /**
     * Vygeneruje rozsah IP adres pro síťový scan
     * Například pro 10.1.2.5 vrátí generator pro 10.1.2.1-10.1.2.254
     */
    public static List<String> generateIpRange(String localIp) {
        List<String> ips = new ArrayList<>();

        if (!isValidIp(localIp)) {
            logger.warn("Invalid local IP for range generation: {}", localIp);
            return ips;
        }

        String[] octets = localIp.split("\\.");
        String subnet = octets[0] + "." + octets[1] + "." + octets[2] + ".";

        for (int i = 1; i <= 254; i++) {
            String ip = subnet + i;
            if (!ip.equals(localIp)) { // Skip own IP
                ips.add(ip);
            }
        }

        logger.info("Generated {} IPs for scanning (subnet: {}.0/24)", ips.size(), subnet + "0");
        return ips;
    }

    /**
     * Extrahuje subnet z IP (např. 10.1.2.5 -> 10.1.2)
     */
    public static String getSubnet(String ip) {
        if (!isValidIp(ip)) {
            return null;
        }
        String[] parts = ip.split("\\.");
        return parts[0] + "." + parts[1] + "." + parts[2];
    }
}
