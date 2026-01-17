package cz.spsejecna.pv.banknode.exception;

public class NetworkException extends BankException {
    public NetworkException(String message) {
        super(message);
    }

    public NetworkException(String message, Throwable cause) {
        super(message, cause);
    }
}
