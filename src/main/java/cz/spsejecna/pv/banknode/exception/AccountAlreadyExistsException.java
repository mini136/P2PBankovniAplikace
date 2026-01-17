package cz.spsejecna.pv.banknode.exception;

public class AccountAlreadyExistsException extends BankException {
    public AccountAlreadyExistsException(int accountNumber) {
        super("Účet " + accountNumber + " již existuje.");
    }
}
