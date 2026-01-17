# Jak se připojit k serveru pomocí PuTTY

## ⚠️ DŮLEŽITÉ - Nastavení PuTTY

PuTTY **MUSÍ** být nastavený jako **Raw TCP**, NE jako SSH!

### Krok za krokem:

1. **Spusť PuTTY**

2. **V hlavním okně nastavení:**
   - **Host Name:** `localhost` nebo `127.0.0.1`
   - **Port:** `65530`
   - **Connection type:** Vyber **Raw** (NIKOLI SSH!)

3. **Nastavení enkódování (pro české znaky):**
   - V levém menu: **Window → Translation**
   - **Remote character set:** nastav na `UTF-8`

4. **Klikni na "Open"**

## Co dělat po připojení:

Server přijímá příkazy zakončené Enter. Dostupné příkazy:

### Základní příkazy:
```
BC                           - Vrátí IP adresu banky
AC                           - Vytvoří nový účet
AD 10001/127.0.0.1 5000     - Vklad 5000 na účet
AW 10001/127.0.0.1 2000     - Výběr 2000 z účtu  
AB 10001/127.0.0.1          - Zůstatek účtu
AR 10001/127.0.0.1          - Smazat účet (jen pokud balance=0)
BA                           - Celková částka v bance
BN                           - Počet klientů
```

### HACKER příkaz:
```
RP 1000000                   - Plán loupeže (najde banky v síti a naplánuje loupež)
```

## Příklad session:

```
BC
OK 192.168.41.141

AC
OK 10001

AD 10001/192.168.41.141 5000
OK

AB 10001/192.168.41.141
OK 5000

BA
OK 5000

BN
OK 1
```

## Časté problémy:

### ❌ "SSH-2.0-PuTTY_Release_0.81" a chyba
**Problém:** PuTTY je nastavený na SSH místo Raw
**Řešení:** V nastavení změň "Connection type" na **Raw**

### ❌ Rozbité české znaky v chybách
**Problém:** Špatné enkódování
**Řešení:** 
1. V PuTTY: Window → Translation → Remote character set: **UTF-8**
2. Aplikaci spusť přes `run.bat` (má správné parametry)

### ❌ Connection refused
**Problém:** Server neběží
**Řešení:** Spusť `run.bat` nebo `java -Dfile.encoding=UTF-8 -jar target\p2p-bank-node-1.0.0.jar`

### ❌ Port already in use
**Problém:** Server už běží na portu 65530
**Řešení:** Zastav starý proces nebo změň port v `src/main/resources/config.json`

## Alternativa k PuTTY:

Můžeš použít i Windows **telnet**:

```cmd
telnet localhost 65530
```

*Poznámka: Telnet není ve Windows defaultně povolený. Pokud nefunguje, použij PuTTY s Raw connection.*
