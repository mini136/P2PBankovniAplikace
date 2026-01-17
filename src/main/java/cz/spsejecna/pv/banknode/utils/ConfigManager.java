package cz.spsejecna.pv.banknode.utils;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.FileReader;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;

/**
 * ConfigManager - Singleton
 * Načítá a poskytuje konfiguraci z config.json
 */
public class ConfigManager {
    private static final Logger logger = LoggerFactory.getLogger(ConfigManager.class);
    private static ConfigManager instance;
    private Config config;

    private ConfigManager() {
        loadConfig();
    }

    public static synchronized ConfigManager getInstance() {
        if (instance == null) {
            instance = new ConfigManager();
        }
        return instance;
    }

    private void loadConfig() {
        try {
            String configPath = "src/main/resources/config.json";
            if (!Files.exists(Paths.get(configPath))) {
                configPath = "config.json"; // fallback pro JAR
            }
            
            Gson gson = new GsonBuilder().create();
            config = gson.fromJson(new FileReader(configPath), Config.class);
            logger.info("Configuration loaded successfully from {}", configPath);
        } catch (IOException e) {
            logger.error("Failed to load config, using defaults", e);
            config = createDefaultConfig();
        }
    }

    private Config createDefaultConfig() {
        Config defaultConfig = new Config();
        defaultConfig.server = new ServerConfig();
        defaultConfig.server.port = 65530;
        defaultConfig.server.acceptTimeout = 1000;
        defaultConfig.server.clientTimeout = 30000;
        defaultConfig.server.requestTimeout = 5000;
        
        defaultConfig.network = new NetworkConfig();
        defaultConfig.network.localIp = "auto";
        defaultConfig.network.ipRange = "auto";
        defaultConfig.network.scanTimeout = 2000;
        defaultConfig.network.scanWorkers = 50;
        defaultConfig.network.proxyTimeout = 5000;
        defaultConfig.network.proxyMaxConnections = 5;
        
        defaultConfig.processing = new ProcessingConfig();
        defaultConfig.processing.taskQueueSize = 100;
        defaultConfig.processing.consumerWorkers = 20;
        
        defaultConfig.database = new DatabaseConfig();
        defaultConfig.database.path = "data/bank.db";
        defaultConfig.database.enableWal = true;
        defaultConfig.database.backupEnabled = true;
        defaultConfig.database.backupPath = "data/backup.json";
        defaultConfig.database.backupInterval = 300000;
        
        defaultConfig.logging = new LoggingConfig();
        defaultConfig.logging.level = "INFO";
        defaultConfig.logging.logToFile = true;
        defaultConfig.logging.logPath = "logs/bank.log";
        
        defaultConfig.features = new FeaturesConfig();
        defaultConfig.features.proxyEnabled = true;
        defaultConfig.features.hackerMode = true;
        
        return defaultConfig;
    }

    public Config getConfig() {
        return config;
    }

    public int getPort() {
        return config.server.port;
    }

    public int getAcceptTimeout() {
        return config.server.acceptTimeout;
    }

    public int getClientTimeout() {
        return config.server.clientTimeout;
    }

    public int getRequestTimeout() {
        return config.server.requestTimeout;
    }

    public String getLocalIp() {
        if ("auto".equals(config.network.localIp)) {
            return IPHelper.getLocalIp();
        }
        return config.network.localIp;
    }

    public int getScanTimeout() {
        return config.network.scanTimeout;
    }

    public int getScanWorkers() {
        return config.network.scanWorkers;
    }

    public int getProxyTimeout() {
        return config.network.proxyTimeout;
    }

    public int getProxyMaxConnections() {
        return config.network.proxyMaxConnections;
    }

    public int getTaskQueueSize() {
        return config.processing.taskQueueSize;
    }

    public int getConsumerWorkers() {
        return config.processing.consumerWorkers;
    }

    public String getDatabasePath() {
        return config.database.path;
    }

    public boolean isWalEnabled() {
        return config.database.enableWal;
    }

    public boolean isBackupEnabled() {
        return config.database.backupEnabled;
    }

    public String getBackupPath() {
        return config.database.backupPath;
    }

    public long getBackupInterval() {
        return config.database.backupInterval;
    }

    public boolean isProxyEnabled() {
        return config.features.proxyEnabled;
    }

    public boolean isHackerMode() {
        return config.features.hackerMode;
    }

    // Inner classes for config structure
    public static class Config {
        public ServerConfig server;
        public NetworkConfig network;
        public ProcessingConfig processing;
        public DatabaseConfig database;
        public LoggingConfig logging;
        public FeaturesConfig features;
    }

    public static class ServerConfig {
        public int port;
        public int acceptTimeout;
        public int clientTimeout;
        public int requestTimeout;
    }

    public static class NetworkConfig {
        public String localIp;
        public String ipRange;
        public int scanTimeout;
        public int scanWorkers;
        public int proxyTimeout;
        public int proxyMaxConnections;
    }

    public static class ProcessingConfig {
        public int taskQueueSize;
        public int consumerWorkers;
    }

    public static class DatabaseConfig {
        public String path;
        public boolean enableWal;
        public boolean backupEnabled;
        public String backupPath;
        public long backupInterval;
    }

    public static class LoggingConfig {
        public String level;
        public boolean logToFile;
        public String logPath;
        public String maxFileSize;
        public int maxFiles;
    }

    public static class FeaturesConfig {
        public boolean proxyEnabled;
        public boolean hackerMode;
    }
}
