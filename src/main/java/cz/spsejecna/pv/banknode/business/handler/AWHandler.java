package cz.spsejecna.pv.banknode.business.handler;

import cz.spsejecna.pv.banknode.business.BankService;
import cz.spsejecna.pv.banknode.exception.BankException;
import cz.spsejecna.pv.banknode.protocol.CommandRequest;
import cz.spsejecna.pv.banknode.protocol.CommandResponse;
import cz.spsejecna.pv.banknode.utils.IPHelper;

/**
 * AWHandler - Account Withdrawal (LOCAL)
 * Výběr z účtu (pouze lokální IP)
 */
public class AWHandler implements ICommandHandler {

    private final BankService bankService;

    public AWHandler(BankService bankService) {
        this.bankService = bankService;
    }

    @Override
    public CommandResponse handle(CommandRequest request, String sourceIp) throws BankException {
        // Parse account/ip
        IPHelper.AccountIpPair pair = IPHelper.parseAccountIp(request.getArgument(0));
        long amount = Long.parseLong(request.getArgument(1));

        // Proveď výběr
        bankService.withdraw(pair.account, amount, sourceIp);

        return CommandResponse.success("AW");
    }

    @Override
    public String getCommandCode() {
        return "AW";
    }
}
