package cz.spsejecna.pv.banknode.business.handler;

import cz.spsejecna.pv.banknode.exception.BankException;
import cz.spsejecna.pv.banknode.protocol.CommandRequest;
import cz.spsejecna.pv.banknode.protocol.CommandResponse;

/**
 * ICommandHandler - Interface pro Command Pattern
 * Každý handler implementuje zpracování jednoho příkazu
 */
public interface ICommandHandler {

    /**
     * Zpracuje příkaz a vrátí odpověď
     * 
     * @param request  Parsed příkaz
     * @param sourceIp IP adresa klienta
     * @return Odpověď
     * @throws BankException Pokud dojde k chybě
     */
    CommandResponse handle(CommandRequest request, String sourceIp) throws BankException;

    /**
     * Vrátí kód příkazu který handler obsluhuje
     */
    String getCommandCode();
}
