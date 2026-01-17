# Spuštění projektu

## Rychlý start

1. **Kompilace:**
   ```bash
   mvn clean package
   ```

2. **Spuštění:**
   ```bash
   java -jar target/p2p-bank-node-1.0.0.jar
   ```

3. **Test (jiný terminál):**
   ```bash
   telnet localhost 65530
   ```
   
   Nebo použij PuTTY:
   - Host: localhost
   - Port: 65530
   - Connection type: Raw

4. **Zkus příkazy:**
   ```
   BC
   AC
   AD 10001/127.0.0.1 5000
   AB 10001/127.0.0.1
   BA
   BN
   ```

## Build bez testů

```bash
mvn clean package -DskipTests
```

## Spuštění s vlastním config

```bash
java -jar target/p2p-bank-node-1.0.0.jar --config=/path/to/config.json
```

## Debug mode

```bash
java -Dlogback.configurationFile=logback-debug.xml -jar target/p2p-bank-node-1.0.0.jar
```

## Vypnutí

Stiskni `Ctrl+C` pro graceful shutdown.
