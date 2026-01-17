package cz.spsejecna.pv.banknode.exception;

public class CannotRemoveNonZeroBalanceException extends BankException {
    public CannotRemoveNonZeroBalanceException(long balance) {
        super("Nelze smazat účet s nenulovým zůstatkem. Zůstatek: " + balance);
    }
}
