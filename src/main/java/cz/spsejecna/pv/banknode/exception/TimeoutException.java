package cz.spsejecna.pv.banknode.exception;

public class TimeoutException extends BankException {
    public TimeoutException(String operation) {
        super("Timeout při operaci: " + operation);
    }
}
