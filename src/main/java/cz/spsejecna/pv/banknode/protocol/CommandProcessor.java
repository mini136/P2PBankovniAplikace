package cz.spsejecna.pv.banknode.protocol;

import cz.spsejecna.pv.banknode.exception.BankException;
import cz.spsejecna.pv.banknode.utils.ConfigManager;
import cz.spsejecna.pv.banknode.utils.Statistics;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * CommandProcessor - Facade Pattern
 * Jednotný vstupní bod pro zpracování příkazů
 * Integruje Parser, Router, ošetřuje chyby a timeouty
 */
public class CommandProcessor {
    private static final Logger logger = LoggerFactory.getLogger(CommandProcessor.class);

    private final CommandParser parser;
    private final CommandRouter router;
    private final int requestTimeout;

    public CommandProcessor() {
        this.parser = new CommandParser();
        this.router = new CommandRouter();
        this.requestTimeout = ConfigManager.getInstance().getRequestTimeout();
    }

    /**
     * Zpracuje příkaz a vrátí odpověď
     * 
     * @param line     Textový řádek příkazu
     * @param sourceIp IP adresa klienta
     * @return Textová odpověď (protokol)
     */
    public String process(String line, String sourceIp) {
        long startTime = System.currentTimeMillis();

        try {
            // 1. Parse příkazu
            CommandRequest request = parser.parse(line);
            logger.debug("Parsed command: {}", request);

            // 2. Route a execute
            CommandResponse response = router.route(request, sourceIp);

            // 3. Check timeout
            long duration = System.currentTimeMillis() - startTime;
            if (duration > requestTimeout) {
                logger.warn("Command processing exceeded timeout: {}ms > {}ms",
                        duration, requestTimeout);
                Statistics.getInstance().incrementErrors();
                return "ER Timeout při zpracování příkazu";
            }

            // 4. Format odpovědi
            String result = response.format();
            logger.debug("Response ({}ms): {}", duration, result);

            return result;

        } catch (BankException e) {
            // Známá business chyba
            logger.info("Business error: {}", e.getMessage());
            Statistics.getInstance().incrementErrors();
            return e.getErrorResponse();

        } catch (Exception e) {
            // Neočekávaná chyba
            logger.error("Unexpected error processing command: {}", line, e);
            Statistics.getInstance().incrementErrors();
            return "ER Neočekávaná chyba serveru";
        }
    }
}
