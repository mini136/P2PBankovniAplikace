package cz.spsejecna.pv.banknode.exception;

public class InsufficientFundsException extends BankException {
    public InsufficientFundsException(long balance, long requestedAmount) {
        super("Není dostatek finančních prostředků. Zůstatek: " + balance + ", požadováno: " + requestedAmount);
    }
}
