package cz.spsejecna.pv.banknode.protocol;

import cz.spsejecna.pv.banknode.business.BankService;
import cz.spsejecna.pv.banknode.business.ProxyService;
import cz.spsejecna.pv.banknode.business.handler.*;
import cz.spsejecna.pv.banknode.exception.BankException;
import cz.spsejecna.pv.banknode.exception.InvalidCommandException;
import cz.spsejecna.pv.banknode.utils.ConfigManager;
import cz.spsejecna.pv.banknode.utils.IPHelper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.HashMap;
import java.util.Map;

/**
 * CommandRouter - Strategy Pattern
 * Rozhoduje kam směrovat příkaz: local handler, proxy, nebo hacker handler
 */
public class CommandRouter {
    private static final Logger logger = LoggerFactory.getLogger(CommandRouter.class);

    private final Map<String, ICommandHandler> localHandlers;
    private final BankService bankService;
    private final ProxyService proxyService;
    private final String myIp;
    private final boolean proxyEnabled;
    private final boolean hackerMode;

    public CommandRouter() {
        this.bankService = BankService.getInstance();
        this.proxyService = ProxyService.getInstance();
        this.myIp = ConfigManager.getInstance().getLocalIp();
        this.proxyEnabled = ConfigManager.getInstance().isProxyEnabled();
        this.hackerMode = ConfigManager.getInstance().isHackerMode();
        this.localHandlers = new HashMap<>();

        registerHandlers();
    }

    /**
     * Registruje všechny local handlery
     */
    private void registerHandlers() {
        // Handlers pro lokální příkazy
        registerHandler(new BCHandler(bankService));
        registerHandler(new ACHandler(bankService));
        registerHandler(new ADHandler(bankService));
        registerHandler(new AWHandler(bankService));
        registerHandler(new ABHandler(bankService));
        registerHandler(new ARHandler(bankService));
        registerHandler(new BAHandler(bankService));
        registerHandler(new BNHandler(bankService));

        // RP handler pro hacker mode
        if (hackerMode) {
            registerHandler(new RPHandler());
        }

        logger.info("Registered {} command handlers", localHandlers.size());
    }

    private void registerHandler(ICommandHandler handler) {
        localHandlers.put(handler.getCommandCode(), handler);
    }

    /**
     * Směruje příkaz na správný handler nebo proxy
     */
    public CommandResponse route(CommandRequest request, String sourceIp) throws BankException {
        String code = request.getCommandCode();

        logger.debug("Routing command: {} from {}", code, sourceIp);

        // Příkazy které jsou vždy lokální
        if (isAlwaysLocal(code)) {
            return routeToLocal(request, sourceIp);
        }

        // Routovatelné příkazy (AD, AW, AB) - rozhodujeme podle IP v argumentu
        if (isRoutable(code)) {
            return routeRoutable(request, sourceIp);
        }

        throw new InvalidCommandException("Unknown command: " + code);
    }

    /**
     * Příkazy které jsou vždy lokální
     */
    private boolean isAlwaysLocal(String code) {
        return code.equals("BC") || code.equals("AC") || code.equals("AR") ||
                code.equals("BA") || code.equals("BN") || code.equals("RP");
    }

    /**
     * Příkazy které lze proxyovat (AD, AW, AB)
     */
    private boolean isRoutable(String code) {
        return code.equals("AD") || code.equals("AW") || code.equals("AB");
    }

    /**
     * Směruje na lokální handler
     */
    private CommandResponse routeToLocal(CommandRequest request, String sourceIp) throws BankException {
        String code = request.getCommandCode();
        ICommandHandler handler = localHandlers.get(code);

        if (handler == null) {
            throw new InvalidCommandException("Handler for command " + code + " not found");
        }

        return handler.handle(request, sourceIp);
    }

    /**
     * Směruje routovatelný příkaz (local vs proxy)
     */
    private CommandResponse routeRoutable(CommandRequest request, String sourceIp) throws BankException {
        String code = request.getCommandCode();

        // Parse account/ip z prvního argumentu
        String accountIpArg = request.getArgument(0);
        IPHelper.AccountIpPair pair = IPHelper.parseAccountIp(accountIpArg);

        // Rozhodnutí: local nebo proxy?
        if (IPHelper.isLocalIp(pair.ip, myIp)) {
            // Lokální IP -> zpracuj lokálně
            logger.debug("Routing {} to LOCAL (account in this bank)", code);
            return routeToLocal(request, sourceIp);
        } else {
            // Cizí IP -> proxy (pokud je povoleno)
            if (!proxyEnabled) {
                throw new InvalidCommandException("Proxy funkce není povolena");
            }

            logger.debug("Routing {} to PROXY (target bank: {})", code, pair.ip);
            return routeToProxy(request, pair.ip);
        }
    }

    /**
     * Proxy přeposílání
     */
    private CommandResponse routeToProxy(CommandRequest request, String targetIp) throws BankException {
        // Pošli celý příkaz na cílovou banku
        String rawCommand = request.getRawCommand();
        String response = proxyService.forwardCommand(targetIp, rawCommand);

        // Parse odpovědi (jednoduše vrátíme jako success s datou)
        // Odpověď by měla být ve formátu "AD" nebo "AW" nebo "AB <number>" nebo "ER
        // ..."

        if (response.startsWith("ER ")) {
            // Chyba od cílové banky
            return CommandResponse.error(response.substring(3));
        } else {
            // Success - extrahuj kód a případná data
            String[] parts = response.split("\\s+", 2);
            String respCode = parts[0];
            String respData = parts.length > 1 ? parts[1] : null;

            if (respData != null) {
                return CommandResponse.success(respCode, respData);
            } else {
                return CommandResponse.success(respCode);
            }
        }
    }
}
