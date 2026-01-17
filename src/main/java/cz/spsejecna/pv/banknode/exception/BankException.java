package cz.spsejecna.pv.banknode.exception;

/**
 * Základní výjimka bankovní aplikace
 * Všechny vlastní výjimky dědí z této třídy a mapují se na ER odpovědi.
 */
public class BankException extends Exception {
    
    public BankException(String message) {
        super(message);
    }

    public BankException(String message, Throwable cause) {
        super(message, cause);
    }

    /**
     * Vrátí chybovou zprávu ve formátu pro protokol
     */
    public String getErrorResponse() {
        return "ER " + getMessage();
    }
}
