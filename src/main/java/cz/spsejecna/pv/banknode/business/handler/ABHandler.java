package cz.spsejecna.pv.banknode.business.handler;

import cz.spsejecna.pv.banknode.business.BankService;
import cz.spsejecna.pv.banknode.exception.BankException;
import cz.spsejecna.pv.banknode.protocol.CommandRequest;
import cz.spsejecna.pv.banknode.protocol.CommandResponse;
import cz.spsejecna.pv.banknode.utils.IPHelper;

/**
 * ABHandler - Account Balance (LOCAL)
 * Vrací zůstatek účtu (pouze lokální IP)
 */
public class ABHandler implements ICommandHandler {

    private final BankService bankService;

    public ABHandler(BankService bankService) {
        this.bankService = bankService;
    }

    @Override
    public CommandResponse handle(CommandRequest request, String sourceIp) throws BankException {
        // Parse account/ip
        IPHelper.AccountIpPair pair = IPHelper.parseAccountIp(request.getArgument(0));

        // Zjisti zůstatek
        long balance = bankService.getBalance(pair.account);

        return CommandResponse.success("AB", String.valueOf(balance));
    }

    @Override
    public String getCommandCode() {
        return "AB";
    }
}
