package cz.spsejecna.pv.banknode.exception;

public class AccountNotFoundException extends BankException {
    public AccountNotFoundException(String accountIdentifier) {
        super("Účet " + accountIdentifier + " nebyl nalezen.");
    }
}
