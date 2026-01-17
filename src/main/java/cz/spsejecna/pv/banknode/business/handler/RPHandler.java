package cz.spsejecna.pv.banknode.business.handler;

import cz.spsejecna.pv.banknode.business.hacker.NetworkScanner;
import cz.spsejecna.pv.banknode.business.hacker.RobberyPlanner;
import cz.spsejecna.pv.banknode.data.model.BankInfo;
import cz.spsejecna.pv.banknode.data.model.RobberyPlan;
import cz.spsejecna.pv.banknode.exception.BankException;
import cz.spsejecna.pv.banknode.protocol.CommandRequest;
import cz.spsejecna.pv.banknode.protocol.CommandResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;

/**
 * RPHandler - HACKER
 * Robbery Plan - naplánuje loupež v síti
 */
public class RPHandler implements ICommandHandler {
    private static final Logger logger = LoggerFactory.getLogger(RPHandler.class);

    private final NetworkScanner networkScanner;
    private final RobberyPlanner robberyPlanner;

    public RPHandler() {
        this.networkScanner = new NetworkScanner();
        this.robberyPlanner = new RobberyPlanner();
    }

    @Override
    public CommandResponse handle(CommandRequest request, String sourceIp) throws BankException {
        logger.info("RP command received from {}", sourceIp);

        // Parse target amount
        long targetAmount = Long.parseLong(request.getArgument(0));
        logger.info("Target amount for robbery: {}", targetAmount);

        try {
            // 1. Scan network
            logger.info("Starting network scan...");
            List<BankInfo> banks = networkScanner.scanNetwork();
            logger.info("Network scan completed: {} banks found", banks.size());

            if (banks.isEmpty()) {
                return CommandResponse.success("RP",
                        "V síti nebyly nalezeny žádné banky");
            }

            // 2. Plan robbery
            logger.info("Planning robbery...");
            RobberyPlan plan = robberyPlanner.planRobbery(banks, targetAmount);
            logger.info("Robbery plan calculated: {}", plan);

            // 3. Format response
            String response = plan.formatResponse();
            return CommandResponse.success("RP", response.substring(3)); // Remove "RP " prefix

        } catch (Exception e) {
            logger.error("Error during robbery planning", e);
            throw new BankException("Error during robbery planning: " + e.getMessage());
        }
    }

    @Override
    public String getCommandCode() {
        return "RP";
    }
}
