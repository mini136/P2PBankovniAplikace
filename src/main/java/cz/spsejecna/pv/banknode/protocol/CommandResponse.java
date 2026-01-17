package cz.spsejecna.pv.banknode.protocol;

/**
 * CommandResponse - OOP reprezentace odpovědi
 */
public class CommandResponse {
    private final boolean success;
    private final String responseCode;
    private final String data;
    private final String errorMessage;

    private CommandResponse(boolean success, String responseCode, String data, String errorMessage) {
        this.success = success;
        this.responseCode = responseCode;
        this.data = data;
        this.errorMessage = errorMessage;
    }

    public static CommandResponse success(String responseCode, String data) {
        return new CommandResponse(true, responseCode, data, null);
    }

    public static CommandResponse success(String responseCode) {
        return new CommandResponse(true, responseCode, null, null);
    }

    public static CommandResponse error(String errorMessage) {
        return new CommandResponse(false, "ER", null, errorMessage);
    }

    public boolean isSuccess() {
        return success;
    }

    public String getResponseCode() {
        return responseCode;
    }

    public String getData() {
        return data;
    }

    public String getErrorMessage() {
        return errorMessage;
    }

    /**
     * Formátuje jako protokolový řetězec
     */
    public String format() {
        if (!success) {
            return "ER " + errorMessage;
        }
        
        if (data != null && !data.isEmpty()) {
            return responseCode + " " + data;
        }
        
        return responseCode;
    }

    @Override
    public String toString() {
        return format();
    }
}
