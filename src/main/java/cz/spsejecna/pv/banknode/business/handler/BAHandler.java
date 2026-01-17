package cz.spsejecna.pv.banknode.business.handler;

import cz.spsejecna.pv.banknode.business.BankService;
import cz.spsejecna.pv.banknode.exception.BankException;
import cz.spsejecna.pv.banknode.protocol.CommandRequest;
import cz.spsejecna.pv.banknode.protocol.CommandResponse;

/**
 * BAHandler - Bank Amount
 * Vrací celkový součet všech peněz v bance
 */
public class BAHandler implements ICommandHandler {

    private final BankService bankService;

    public BAHandler(BankService bankService) {
        this.bankService = bankService;
    }

    @Override
    public CommandResponse handle(CommandRequest request, String sourceIp) throws BankException {
        long totalAmount = bankService.getTotalAmount();
        return CommandResponse.success("BA", String.valueOf(totalAmount));
    }

    @Override
    public String getCommandCode() {
        return "BA";
    }
}
