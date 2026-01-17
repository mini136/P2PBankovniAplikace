package cz.spsejecna.pv.banknode.business.handler;

import cz.spsejecna.pv.banknode.business.BankService;
import cz.spsejecna.pv.banknode.exception.BankException;
import cz.spsejecna.pv.banknode.protocol.CommandRequest;
import cz.spsejecna.pv.banknode.protocol.CommandResponse;

/**
 * BCHandler - Bank Code
 * Vrací kód banky (IP adresa)
 */
public class BCHandler implements ICommandHandler {

    private final BankService bankService;

    public BCHandler(BankService bankService) {
        this.bankService = bankService;
    }

    @Override
    public CommandResponse handle(CommandRequest request, String sourceIp) throws BankException {
        String bankCode = bankService.getBankCode();
        return CommandResponse.success("BC", bankCode);
    }

    @Override
    public String getCommandCode() {
        return "BC";
    }
}
