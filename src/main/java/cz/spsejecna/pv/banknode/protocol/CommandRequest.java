package cz.spsejecna.pv.banknode.protocol;

/**
 * CommandRequest - OOP reprezentace parsed příkazu
 */
public class CommandRequest {
    private final String commandCode;
    private final String[] arguments;
    private final String rawCommand;

    public CommandRequest(String commandCode, String[] arguments, String rawCommand) {
        this.commandCode = commandCode.toUpperCase();
        this.arguments = arguments;
        this.rawCommand = rawCommand;
    }

    public String getCommandCode() {
        return commandCode;
    }

    public String[] getArguments() {
        return arguments;
    }

    public String getRawCommand() {
        return rawCommand;
    }

    public int getArgumentCount() {
        return arguments != null ? arguments.length : 0;
    }

    public String getArgument(int index) {
        if (arguments == null || index < 0 || index >= arguments.length) {
            return null;
        }
        return arguments[index];
    }

    @Override
    public String toString() {
        return "CommandRequest{" +
                "commandCode='" + commandCode + '\'' +
                ", arguments=" + (arguments != null ? String.join(", ", arguments) : "none") +
                '}';
    }
}
