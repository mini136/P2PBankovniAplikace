package cz.spsejecna.pv.banknode.protocol;

import cz.spsejecna.pv.banknode.exception.InvalidCommandException;
import cz.spsejecna.pv.banknode.utils.IPHelper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.regex.Pattern;

/**
 * CommandParser - String Processing
 * Parsuje text příkazu, validuje formát, vytváří CommandRequest
 */
public class CommandParser {
    private static final Logger logger = LoggerFactory.getLogger(CommandParser.class);

    // Regex pattern pro validaci
    private static final Pattern NUMBER_PATTERN = Pattern.compile("^\\d+$");
    private static final Pattern ACCOUNT_IP_PATTERN = Pattern.compile("^\\d{5}/[0-9.]+$");

    /**
     * Parsuje příkaz z textu
     */
    public CommandRequest parse(String line) throws InvalidCommandException {
        if (line == null || line.trim().isEmpty()) {
            throw new InvalidCommandException("Empty command");
        }

        String trimmed = line.trim();
        String[] parts = trimmed.split("\\s+", 3); // Max 3 části: CMD ARG1 ARG2

        if (parts.length == 0 || parts[0].length() != 2) {
            throw new InvalidCommandException("Command must start with two-letter code");
        }

        String commandCode = parts[0].toUpperCase();
        String[] arguments = parts.length > 1 ? java.util.Arrays.copyOfRange(parts, 1, parts.length) : new String[0];

        // Validace podle typu příkazu
        validateCommand(commandCode, arguments);

        return new CommandRequest(commandCode, arguments, trimmed);
    }

    /**
     * Validuje příkaz podle protokolu
     */
    private void validateCommand(String code, String[] args) throws InvalidCommandException {
        switch (code) {
            case "BC", "AC", "BA", "BN":
                // Tyto příkazy nemají argumenty
                if (args.length > 0) {
                    throw new InvalidCommandException("Command " + code + " must not have arguments");
                }
                break;

            case "AB", "AR":
                // Formát: AB <account>/<ip>
                if (args.length != 1) {
                    throw new InvalidCommandException("Command " + code + " requires 1 argument");
                }
                validateAccountIp(args[0]);
                break;

            case "AD", "AW":
                // Formát: AD <account>/<ip> <number>
                if (args.length != 2) {
                    throw new InvalidCommandException("Command " + code + " requires 2 arguments");
                }
                validateAccountIp(args[0]);
                validateNumber(args[1]);
                break;

            case "RP":
                // HACKER: RP <number>
                if (args.length != 1) {
                    throw new InvalidCommandException("Command RP requires 1 argument");
                }
                validateNumber(args[0]);
                break;

            default:
                throw new InvalidCommandException("Unknown command: " + code);
        }
    }

    /**
     * Validuje formát account/ip
     */
    private void validateAccountIp(String accountIp) throws InvalidCommandException {
        if (!ACCOUNT_IP_PATTERN.matcher(accountIp).matches()) {
            throw new InvalidCommandException("Format must be account/ip (e.g. 10001/10.1.2.3)");
        }

        try {
            IPHelper.AccountIpPair pair = IPHelper.parseAccountIp(accountIp);
            // parseAccountIp již validuje rozsah účtu a formát IP
        } catch (IllegalArgumentException e) {
            throw new InvalidCommandException(e.getMessage());
        }
    }

    /**
     * Validuje číslo (částku)
     */
    private void validateNumber(String number) throws InvalidCommandException {
        if (!NUMBER_PATTERN.matcher(number).matches()) {
            throw new InvalidCommandException("Amount must be a non-negative integer");
        }

        try {
            long value = Long.parseLong(number);
            if (value < 0) {
                throw new InvalidCommandException("Amount must not be negative");
            }
        } catch (NumberFormatException e) {
            throw new InvalidCommandException("Amount is out of allowed range");
        }
    }
}
