package cz.spsejecna.pv.banknode.business.handler;

import cz.spsejecna.pv.banknode.business.BankService;
import cz.spsejecna.pv.banknode.exception.BankException;
import cz.spsejecna.pv.banknode.protocol.CommandRequest;
import cz.spsejecna.pv.banknode.protocol.CommandResponse;
import cz.spsejecna.pv.banknode.utils.IPHelper;

/**
 * ADHandler - Account Deposit (LOCAL)
 * Vklad na účet (pouze lokální IP)
 */
public class ADHandler implements ICommandHandler {

    private final BankService bankService;

    public ADHandler(BankService bankService) {
        this.bankService = bankService;
    }

    @Override
    public CommandResponse handle(CommandRequest request, String sourceIp) throws BankException {
        // Parse account/ip
        IPHelper.AccountIpPair pair = IPHelper.parseAccountIp(request.getArgument(0));
        long amount = Long.parseLong(request.getArgument(1));

        // Proveď vklad
        bankService.deposit(pair.account, amount, sourceIp);

        return CommandResponse.success("AD");
    }

    @Override
    public String getCommandCode() {
        return "AD";
    }
}
