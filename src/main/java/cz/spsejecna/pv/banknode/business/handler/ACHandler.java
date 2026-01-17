package cz.spsejecna.pv.banknode.business.handler;

import cz.spsejecna.pv.banknode.business.BankService;
import cz.spsejecna.pv.banknode.data.model.Account;
import cz.spsejecna.pv.banknode.exception.BankException;
import cz.spsejecna.pv.banknode.protocol.CommandRequest;
import cz.spsejecna.pv.banknode.protocol.CommandResponse;

/**
 * ACHandler - Account Create
 * Vytvoří nový účet
 */
public class ACHandler implements ICommandHandler {

    private final BankService bankService;

    public ACHandler(BankService bankService) {
        this.bankService = bankService;
    }

    @Override
    public CommandResponse handle(CommandRequest request, String sourceIp) throws BankException {
        Account account = bankService.createAccount();
        String data = account.getAccountIdentifier(); // "10001/10.1.2.3"
        return CommandResponse.success("AC", data);
    }

    @Override
    public String getCommandCode() {
        return "AC";
    }
}
