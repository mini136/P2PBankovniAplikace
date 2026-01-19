# Stress Test - Usage Guide

This stress test tool bombards the server with commands and measures application performance under load.

## 🚀 How to Run

### 1. Start the server
First, the bank server must be running:
```bash
.\run.bat
```

### 2. Spusť stress test (v novém terminálu)
```bash
.\test-stress.bat
```

Nebo přímo:
```bash
mvn test-compile
java -cp "target/test-classes;target/classes;..." cz.spsejecna.pv.banknode.StressTest
```

## ⚙️ Konfigurace

Uprav parametry v `StressTest.java` (řádky 19-23):

```java
private static final int NUM_THREADS = 50;           // Počet paralelních klientů
private static final int COMMANDS_PER_THREAD = 20;   // Příkazů na thread
private static final int DURATION_SECONDS = 60;      // Jak dlouho test běží
private static final boolean CONTINUOUS = true;       // true = běží kontinuálně
```

### Scénáře:

**1. Quick test (1000 příkazů):**
```java
NUM_THREADS = 50
COMMANDS_PER_THREAD = 20
CONTINUOUS = false
```

**2. Continuous bombardment (60 sekund):**
```java
NUM_THREADS = 50
CONTINUOUS = true
DURATION_SECONDS = 60
```

**3. Heavy load (100 paralelních klientů):**
```java
NUM_THREADS = 100
CONTINUOUS = true
DURATION_SECONDS = 120
```

**4. Extreme stress (200 klientů):**
```java
NUM_THREADS = 200
CONTINUOUS = true
DURATION_SECONDS = 300
```

## 📊 Co měří

Test sleduje:
- **Throughput** - kolik příkazů za sekundu server zvládne
- **Latency** - jak dlouho trvá odpověď (průměr, P50, P90, P95, P99, max)
- **Success rate** - kolik % příkazů bylo úspěšných
- **Error rate** - kolik % příkazů selhalo
- **Per-command stats** - statistiky pro každý typ příkazu (BC, AC, AD, AW, ...)

## 📈 Výstup během testu

Každých 5 sekund vidíš progress:
```
[  5s] Commands:   1234 | Success:   1156 (93.7%) | Failed:     78 | Throughput: 246.8 cmd/s | Avg Latency: 12.34 ms
[ 10s] Commands:   2567 | Success:   2401 (93.5%) | Failed:    166 | Throughput: 266.6 cmd/s | Avg Latency: 11.89 ms
```

## 📊 Finální statistiky

Po dokončení vidíš:
```
╔═══════════════════════════════════════════════════════════════╗
║                    FINAL STATISTICS                           ║
╚═══════════════════════════════════════════════════════════════╝

Duration: 60 seconds
Total commands: 15432
Successful: 14567 (94.39%)
Failed: 865 (5.61%)

Throughput: 257.20 commands/second
Average latency: 11.23 ms

Latency percentiles:
  P50: 8 ms
  P75: 12 ms
  P90: 18 ms
  P95: 24 ms
  P99: 45 ms
  Max: 234 ms

Commands breakdown:
  BC:   1723 (11.2%)
  AC:   1698 (11.0%)
  AD:   1712 (11.1%)
  AW:   1689 (10.9%)
  AB:   1701 (11.0%)
  AR:   1678 (10.9%)
  BA:   1734 (11.2%)
  BN:   1721 (11.2%)
  RP:   1776 (11.5%)
```

## 🎯 Jaký výkon očekávat?

**Dobrý výkon:**
- Throughput > 200 cmd/s
- Avg latency < 20 ms
- P95 latency < 50 ms
- Success rate > 90%

**Problémový výkon:**
- Throughput < 100 cmd/s
- Avg latency > 50 ms
- P95 latency > 200 ms
- Success rate < 80%

## 🔧 Typy příkazů v testu

Test posílá random příkazy:
- `BC` - Bank Code
- `AC` - Account Create
- `AD <account>/127.0.0.1 <amount>` - Deposit
- `AW <account>/127.0.0.1 <amount>` - Withdrawal
- `AB <account>/127.0.0.1` - Balance
- `AR <account>/127.0.0.1` - Remove (většinou failne - účet má balance)
- `BA` - Bank Amount
- `BN` - Bank Number
- `RP <amount>` - Robbery Plan (HACKER - může být pomalý)

## ⚠️ Poznámky

1. **RP příkazy** mohou být pomalé (network scan) - snižují průměrný throughput
2. **AR příkazy** často failnou (účet není prázdný) - to je OK
3. **AD/AW** na neexistující účty failnou - to je OK
4. Server má **20 consumer workers** - při 50+ threads může být congestion
5. SQLite má **WAL mode** - dobře zvládá concurrent writes

## 🐛 Troubleshooting

### "Cannot connect to server"
- Server neběží - spusť `.\run.bat`
- Špatný port - zkontroluj config.json

### Nízký throughput
- Zvyš worker threads v serveru (config.json)
- Zmenši NUM_THREADS v testu
- RP příkazy jsou pomalé - můžeš je vypnout

### Vysoká error rate
- Normální pro AR (remove non-zero balance)
- Normální pro AD/AW na neexistující účty
- Pokud > 20% chyb, může být problém

## 📝 Ukázkový run

```bash
# Terminál 1 - Server
C:\projekt> .\run.bat

# Terminál 2 - Stress test
C:\projekt> .\test-stress.bat

# Výsledek po 60s:
# - 15000+ příkazů
# - 250+ cmd/s throughput
# - ~12ms avg latency
# - 94%+ success rate
```

Tímto testem ověříš, že:
✅ Server zvládá zátěž  
✅ Producer/Consumer pattern funguje  
✅ Thread pool neblokuje  
✅ SQLite zvládá concurrent access  
✅ Network stack je stabilní  
