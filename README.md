# P2P Bank Node - HACKER EDITION

Bank P2P application with proxy forwarding support and network discovery for robbery planning.

## Architecture

### Vrstvy aplikace:

1. **Network Layer** - TCP server, Producer/Consumer pattern
   - `TCPServerManager` (Facade) - řídí lifecycle serveru
   - `ConnectionProducer` - přijímá spojení a vkládá do fronty
   - `ClientConsumer` (20 workers) - paralelně obsluhuje klienty
   - `ClientTask` - thread-safe fronta

2. **Protocol Layer** - parsování a routing příkazů
   - `CommandParser` - validace syntaxe, regex
   - `CommandRouter` - rozhoduje local vs proxy vs hacker
   - `CommandProcessor` (Facade) - integruje vše dohromady

3. **Business Logic Layer**
   - `BankService` (Singleton) - thread-safe bankovní operace
   - `ProxyService` (ESSENTIALS) - přeposílání příkazů na cizí banky
   - Command Handlers (Command Pattern): BC, AC, AD, AW, AB, AR, BA, BN, RP

4. **Hacker Layer**
   - `NetworkScanner` - paralelní scan sítě (50 workers)
   - `RobberyPlanner` - Greedy + Dynamic Programming algoritmy
   - `RPHandler` - plánování loupeže

5. **Data Layer**
   - Models: Account, Transaction, BankInfo, RobberyPlan
   - Repositories (Repository Pattern): AccountRepository, TransactionRepository
   - SQLite databáze s WAL mode

6. **Cross-cutting**
   - ConfigManager, Logger, Statistics, IPHelper, Exceptions

## Požadavky

- **Java 17** nebo novější
- **Maven 3.6+**
- Port **65525-65535** (konfigurovatelný)

## Build

### 1. Kompilace projektu

```bash
mvn clean package
```

To vytvoří executable JAR: `target/p2p-bank-node-1.0.0.jar`

### 2. Spuštění

```bash
java -jar target/p2p-bank-node-1.0.0.jar
```

Nebo přímo z Maven:

```bash
mvn exec:java -Dexec.mainClass="cz.spsejecna.pv.banknode.BankNodeApplication"
```

## Konfigurace

Upravte `src/main/resources/config.json`:

```json
{
  "server": {
    "port": 65530,
    "acceptTimeout": 1000,
    "clientTimeout": 30000,
    "requestTimeout": 5000
  },
  "network": {
    "localIp": "auto",
    "scanTimeout": 2000,
    "scanWorkers": 50,
    "proxyTimeout": 5000,
    "proxyMaxConnections": 5
  },
  "processing": {
    "taskQueueSize": 100,
    "consumerWorkers": 20
  },
  "features": {
    "proxyEnabled": true,
    "hackerMode": true
  }
}
```

## Použití

### Připojení přes PuTTY nebo telnet:

```bash
telnet 10.1.2.3 65530
```

nebo

```bash
PuTTY: Host: 10.1.2.3, Port: 65530, Connection type: Raw nebo Telnet
```

### Příkazy protokolu:

```
BC                           -> Vrátí kód banky (IP)
AC                           -> Vytvoří účet, vrátí číslo/IP
AD <account>/<ip> <amount>   -> Vklad
AW <account>/<ip> <amount>   -> Výběr
AB <account>/<ip>            -> Zůstatek
AR <account>/<ip>            -> Smazat účet (jen pokud balance=0)
BA                           -> Celková částka v bance
BN                           -> Počet klientů
RP <amount>                  -> [HACKER] Plán loupeže pro částku
```

### Příklady:

```
BC
BC 10.1.2.3

AC
AC 10234/10.1.2.3

AD 10234/10.1.2.3 5000
AD

AB 10234/10.1.2.3
AB 5000

RP 1000000
RP K dosažení 1000000 je třeba vyloupit banky 10.1.2.5 a 10.1.2.7 a bude poškozeno 15 klientů.
```

### Proxy funkce (ESSENTIALS):

Když zadáte AD/AW/AB s cizí IP, node automaticky přepošle příkaz:

```
AD 55555/10.1.2.50 1000    # Vklad na účet v jiné bance
```

## Využité koncepty ze školy

✅ **OOP**: Třídy, dědičnost, interface, zapouzdření  
✅ **Collections**: List, Map, Queue, Set  
✅ **Exceptions**: Custom hierarchie, try-catch  
✅ **String Processing**: Regex, parsing, validace  
✅ **Lambda výrazy**: Sorting, filtering, stream API  
✅ **Generátory**: Lazy evaluation pro IP range  
✅ **Paralelní programování**: Thread pools, Producer/Consumer, Semaphore, Locks  
✅ **Soubory**: JSON config, logging  
✅ **Relační DB**: SQLite, tables, FK, indexes, transactions  
✅ **TCP/IP**: Socket, ServerSocket, timeouts  
✅ **Návrhové vzory**: Singleton, Command, Strategy, Repository, Facade, Observer, Producer/Consumer  
✅ **Algoritmizace**: Greedy O(n log n), DP O(n*target), Knapsack, analýza složitosti

## Struktura projektu

```
src/main/java/cz/spsejecna/pv/banknode/
├── BankNodeApplication.java           # Main entry point
├── network/                           # Network Layer
│   ├── TCPServerManager.java
│   ├── ConnectionProducer.java
│   ├── ClientConsumer.java
│   └── ClientTask.java
├── protocol/                          # Protocol Layer
│   ├── CommandParser.java
│   ├── CommandRouter.java
│   ├── CommandProcessor.java
│   ├── CommandRequest.java
│   └── CommandResponse.java
├── business/                          # Business Logic
│   ├── BankService.java
│   ├── ProxyService.java
│   ├── handler/                       # Command Handlers
│   │   ├── ICommandHandler.java
│   │   ├── BCHandler.java
│   │   ├── ACHandler.java
│   │   ├── ADHandler.java
│   │   ├── AWHandler.java
│   │   ├── ABHandler.java
│   │   ├── ARHandler.java
│   │   ├── BAHandler.java
│   │   ├── BNHandler.java
│   │   └── RPHandler.java
│   └── hacker/                        # Hacker features
│       ├── NetworkScanner.java
│       └── RobberyPlanner.java
├── data/                              # Data Layer
│   ├── model/
│   │   ├── Account.java
│   │   ├── Transaction.java
│   │   ├── BankInfo.java
│   │   └── RobberyPlan.java
│   └── repository/
│       ├── AccountRepository.java
│       └── TransactionRepository.java
├── utils/                             # Cross-cutting
│   ├── ConfigManager.java
│   ├── IPHelper.java
│   └── Statistics.java
└── exception/                         # Exceptions
    ├── BankException.java
    ├── InvalidCommandException.java
    ├── AccountNotFoundException.java
    ├── InsufficientFundsException.java
    ├── TimeoutException.java
    └── NetworkException.java
```

## Testování

### Lokální test:

1. Spusť node:
   ```bash
   java -jar target/p2p-bank-node-1.0.0.jar
   ```

2. Připoj se z jiného terminálu:
   ```bash
   telnet localhost 65530
   ```

3. Zadej příkazy:
   ```
   BC
   AC
   AD 10001/127.0.0.1 1000
   AB 10001/127.0.0.1
   BA
   BN
   ```

### Síťový test (s více nody):

1. Spusť na více PC v síti (každý na svém portu)
2. Zkus proxy příkazy mezi bankami
3. Použij RP pro scan a plánování

## Logování

Logy najdeš v `logs/bank.log` (rotace každý den, max 30 dní).

Obsahuje:
- Start/stop serveru
- Všechna spojení a příkazy
- Proxy přeposílání
- Scan výsledky
- Chyby a timeouty
- Statistiky

## Persistence

Data jsou uložena v `data/bank.db` (SQLite).

Po restartu se načtou všechny účty a zůstatky.

Volitelný JSON backup v `data/backup.json` (každých 5 minut).

## Známé problémy a omezení

- DP algoritmus je limitován na target <= 100M a <= 100 bank (kvůli paměti)
- Scan timeout 2s může být krátký pro pomalé sítě
- SQLite není ideální pro vysokou concurrency (WAL mode pomáhá)

## Použité zdroje

- Java 17 Documentation: https://docs.oracle.com/en/java/javase/17/
- SQLite JDBC: https://github.com/xerial/sqlite-jdbc
- Logback: https://logback.qos.ch/
- Gson: https://github.com/google/gson
- 0-1 Knapsack algoritmus: Cormen et al., Introduction to Algorithms

## Autor

SPŠE Ječná - Programování 4. ročník  
P2P Bankovní Aplikace - HACKER EDITION

---

**Poznámka:** Tento projekt je školní úloha a neslouží pro reálné bankovní operace!
