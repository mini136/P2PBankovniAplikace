package cz.spsejecna.pv.banknode.business;

import cz.spsejecna.pv.banknode.data.model.Account;
import cz.spsejecna.pv.banknode.data.model.Transaction;
import cz.spsejecna.pv.banknode.data.repository.AccountRepository;
import cz.spsejecna.pv.banknode.data.repository.TransactionRepository;
import cz.spsejecna.pv.banknode.exception.*;
import cz.spsejecna.pv.banknode.utils.ConfigManager;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.sql.SQLException;
import java.util.Optional;
import java.util.Random;
import java.util.concurrent.locks.ReentrantLock;

/**
 * BankService - Singleton
 * Hlavní business logika banky, thread-safe operace
 */
public class BankService {
    private static final Logger logger = LoggerFactory.getLogger(BankService.class);
    private static BankService instance;

    private final AccountRepository accountRepository;
    private final TransactionRepository transactionRepository;
    private final ReentrantLock lock;
    private final String bankIp;
    private final Random random;

    private BankService() {
        this.accountRepository = new AccountRepository();
        this.transactionRepository = new TransactionRepository();
        this.lock = new ReentrantLock();
        this.bankIp = ConfigManager.getInstance().getLocalIp();
        this.random = new Random();
    }

    public static synchronized BankService getInstance() {
        if (instance == null) {
            instance = new BankService();
        }
        return instance;
    }

    /**
     * Vrátí kód banky (IP adresa)
     */
    public String getBankCode() {
        return bankIp;
    }

    /**
     * Vytvoří nový účet
     */
    public Account createAccount() throws BankException {
        lock.lock();
        try {
            // Vygeneruj unikátní číslo účtu
            int accountNumber = generateAccountNumber();

            // Vytvoř účet s nulou
            Account account = new Account(accountNumber, bankIp, 0);

            accountRepository.save(account);
            transactionRepository.recordTransaction(
                    accountNumber,
                    Transaction.TransactionType.ACCOUNT_CREATED,
                    0,
                    bankIp);

            logger.info("Account created: {}", accountNumber);
            return account;

        } catch (SQLException e) {
            logger.error("Failed to create account", e);
            throw new BankException("Error creating account: " + e.getMessage());
        } finally {
            lock.unlock();
        }
    }

    /**
     * Generuje unikátní číslo účtu v rozsahu 10000-99999
     */
    private int generateAccountNumber() throws SQLException {
        int maxAttempts = 100;

        for (int i = 0; i < maxAttempts; i++) {
            int accountNumber = 10000 + random.nextInt(90000); // 10000-99999

            if (!accountRepository.exists(accountNumber)) {
                return accountNumber;
            }
        }

        throw new SQLException("Cannot generate unique account number");
    }

    /**
     * Vklad na účet
     */
    public void deposit(int accountNumber, long amount, String sourceIp) throws BankException {
        if (amount <= 0) {
            throw new InvalidAmountException("Amount must be a positive number");
        }

        lock.lock();
        try {
            Optional<Account> accountOpt = accountRepository.findByNumber(accountNumber);

            if (accountOpt.isEmpty()) {
                throw new AccountNotFoundException(accountNumber + "/" + bankIp);
            }

            Account account = accountOpt.get();
            long newBalance = account.getBalance() + amount;

            accountRepository.updateBalance(accountNumber, newBalance);
            transactionRepository.recordTransaction(
                    accountNumber,
                    Transaction.TransactionType.DEPOSIT,
                    amount,
                    sourceIp);

            logger.info("Deposit: {} -> account {}, new balance: {}",
                    amount, accountNumber, newBalance);

        } catch (SQLException e) {
            logger.error("Failed to deposit", e);
            throw new BankException("Error during deposit: " + e.getMessage());
        } finally {
            lock.unlock();
        }
    }

    /**
     * Výběr z účtu
     */
    public void withdraw(int accountNumber, long amount, String sourceIp) throws BankException {
        if (amount <= 0) {
            throw new InvalidAmountException("Amount must be a positive number");
        }

        lock.lock();
        try {
            Optional<Account> accountOpt = accountRepository.findByNumber(accountNumber);

            if (accountOpt.isEmpty()) {
                throw new AccountNotFoundException(accountNumber + "/" + bankIp);
            }

            Account account = accountOpt.get();

            if (account.getBalance() < amount) {
                throw new InsufficientFundsException(account.getBalance(), amount);
            }

            long newBalance = account.getBalance() - amount;

            accountRepository.updateBalance(accountNumber, newBalance);
            transactionRepository.recordTransaction(
                    accountNumber,
                    Transaction.TransactionType.WITHDRAWAL,
                    amount,
                    sourceIp);

            logger.info("Withdrawal: {} from account {}, new balance: {}",
                    amount, accountNumber, newBalance);

        } catch (SQLException e) {
            logger.error("Failed to withdraw", e);
            throw new BankException("Error during withdrawal: " + e.getMessage());
        } finally {
            lock.unlock();
        }
    }

    /**
     * Vrátí zůstatek účtu
     */
    public long getBalance(int accountNumber) throws BankException {
        try {
            Optional<Account> accountOpt = accountRepository.findByNumber(accountNumber);

            if (accountOpt.isEmpty()) {
                throw new AccountNotFoundException(accountNumber + "/" + bankIp);
            }

            return accountOpt.get().getBalance();

        } catch (SQLException e) {
            logger.error("Failed to get balance", e);
            throw new BankException("Error getting balance: " + e.getMessage());
        }
    }

    /**
     * Smaže účet (pouze pokud je zůstatek 0)
     */
    public void removeAccount(int accountNumber, String sourceIp) throws BankException {
        lock.lock();
        try {
            Optional<Account> accountOpt = accountRepository.findByNumber(accountNumber);

            if (accountOpt.isEmpty()) {
                throw new AccountNotFoundException(accountNumber + "/" + bankIp);
            }

            Account account = accountOpt.get();

            if (account.getBalance() != 0) {
                throw new CannotRemoveNonZeroBalanceException(account.getBalance());
            }

            transactionRepository.recordTransaction(
                    accountNumber,
                    Transaction.TransactionType.ACCOUNT_REMOVED,
                    0,
                    sourceIp);

            accountRepository.delete(accountNumber);

            logger.info("Account removed: {}", accountNumber);

        } catch (SQLException e) {
            logger.error("Failed to remove account", e);
            throw new BankException("Error removing account: " + e.getMessage());
        } finally {
            lock.unlock();
        }
    }

    /**
     * Vrátí celkový součet všech peněz v bance (BA příkaz)
     */
    public long getTotalAmount() throws BankException {
        try {
            return accountRepository.sumAllBalances();
        } catch (SQLException e) {
            logger.error("Failed to get total amount", e);
            throw new BankException("Error getting total amount: " + e.getMessage());
        }
    }

    /**
     * Vrátí počet klientů (BN příkaz)
     */
    public int getClientCount() throws BankException {
        try {
            return accountRepository.countAccounts();
        } catch (SQLException e) {
            logger.error("Failed to get client count", e);
            throw new BankException("Error getting client count: " + e.getMessage());
        }
    }
}
