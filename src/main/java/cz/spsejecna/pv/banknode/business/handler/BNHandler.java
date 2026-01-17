package cz.spsejecna.pv.banknode.business.handler;

import cz.spsejecna.pv.banknode.business.BankService;
import cz.spsejecna.pv.banknode.exception.BankException;
import cz.spsejecna.pv.banknode.protocol.CommandRequest;
import cz.spsejecna.pv.banknode.protocol.CommandResponse;

/**
 * BNHandler - Bank Number (of clients)
 * Vrací počet klientů v bance
 */
public class BNHandler implements ICommandHandler {

    private final BankService bankService;

    public BNHandler(BankService bankService) {
        this.bankService = bankService;
    }

    @Override
    public CommandResponse handle(CommandRequest request, String sourceIp) throws BankException {
        int clientCount = bankService.getClientCount();
        return CommandResponse.success("BN", String.valueOf(clientCount));
    }

    @Override
    public String getCommandCode() {
        return "BN";
    }
}
