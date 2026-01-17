package cz.spsejecna.pv.banknode.exception;

public class InvalidAmountException extends BankException {
    public InvalidAmountException(String message) {
        super(message);
    }
    
    public InvalidAmountException() {
        super("Částka musí být nezáporné číslo.");
    }
}
