package cz.spsejecna.pv.banknode.business.handler;

import cz.spsejecna.pv.banknode.business.BankService;
import cz.spsejecna.pv.banknode.exception.BankException;
import cz.spsejecna.pv.banknode.protocol.CommandRequest;
import cz.spsejecna.pv.banknode.protocol.CommandResponse;
import cz.spsejecna.pv.banknode.utils.IPHelper;

/**
 * ARHandler - Account Remove
 * Smaže účet (pouze pokud je zůstatek 0)
 */
public class ARHandler implements ICommandHandler {

    private final BankService bankService;

    public ARHandler(BankService bankService) {
        this.bankService = bankService;
    }

    @Override
    public CommandResponse handle(CommandRequest request, String sourceIp) throws BankException {
        // Parse account/ip
        IPHelper.AccountIpPair pair = IPHelper.parseAccountIp(request.getArgument(0));

        // Smaž účet
        bankService.removeAccount(pair.account, sourceIp);

        return CommandResponse.success("AR");
    }

    @Override
    public String getCommandCode() {
        return "AR";
    }
}
