package cz.spsejecna.pv.banknode.business.hacker;

import cz.spsejecna.pv.banknode.data.model.BankInfo;
import cz.spsejecna.pv.banknode.data.model.RobberyPlan;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * RobberyPlanner - HACKER
 * Algoritmizace: Greedy + Dynamic Programming pro optimální plán loupeže
 */
public class RobberyPlanner {
    private static final Logger logger = LoggerFactory.getLogger(RobberyPlanner.class);

    /**
     * Naplánuje loupež s použitím Greedy a DP algoritmů
     */
    public RobberyPlan planRobbery(List<BankInfo> banks, long targetAmount) {
        logger.info("Planning robbery: target={}, available banks={}", targetAmount, banks.size());

        if (banks.isEmpty()) {
            logger.warn("No banks available for robbery");
            return new RobberyPlan(List.of(), targetAmount);
        }

        // FÁZE 1: Preprocessing - filtruj a seřaď
        List<BankInfo> validBanks = preprocessBanks(banks);

        if (validBanks.isEmpty()) {
            logger.warn("No valid banks with money > 0");
            return new RobberyPlan(List.of(), targetAmount);
        }

        // FÁZE 2: Greedy přístup (rychlé řešení)
        RobberyPlan greedyPlan = greedyApproach(validBanks, targetAmount);
        logger.info("Greedy plan: {}", greedyPlan);

        // FÁZE 3: Dynamic Programming (optimální řešení)
        // Pro velké sítě může být pomalé, takže limitujeme target
        RobberyPlan dpPlan = null;
        if (targetAmount <= 100_000_000 && validBanks.size() <= 100) {
            dpPlan = dynamicProgrammingApproach(validBanks, targetAmount);
            logger.info("DP plan: {}", dpPlan);
        } else {
            logger.info("Skipping DP approach (target too large or too many banks)");
        }

        // FÁZE 4: Selection - vyber lepší plán
        return selectBestPlan(greedyPlan, dpPlan, targetAmount);
    }

    /**
     * FÁZE 1: Preprocessing
     * Filtruje banky s amount > 0 a řadí podle efektivity (amount / clients)
     */
    private List<BankInfo> preprocessBanks(List<BankInfo> banks) {
        logger.debug("Preprocessing banks");

        List<BankInfo> filtered = banks.stream()
                .filter(b -> b.getTotalAmount() > 0)
                .toList();

        // Lambda: Seřaď podle amount DESC (nejvíc peněz první)
        List<BankInfo> sorted = new ArrayList<>(filtered);
        sorted.sort(Comparator.comparingLong(BankInfo::getTotalAmount).reversed());

        logger.debug("Preprocessing: {} -> {} valid banks", banks.size(), sorted.size());
        return sorted;
    }

    /**
     * FÁZE 2: Greedy algoritmus
     * O(n log n) pro sorting + O(n) pro iteraci
     * Prostě bere banky od největší dokud nedosáhne cíle
     */
    private RobberyPlan greedyApproach(List<BankInfo> banks, long targetAmount) {
        List<BankInfo> selected = new ArrayList<>();
        long sum = 0;

        for (BankInfo bank : banks) {
            selected.add(bank);
            sum += bank.getTotalAmount();

            if (sum >= targetAmount) {
                break; // Dosáhli jsme cíle
            }
        }

        return new RobberyPlan(selected, targetAmount);
    }

    /**
     * FÁZE 3: Dynamic Programming (0-1 Knapsack varianta)
     * Cíl: minimalizovat počet klientů při dosažení targetAmount
     * 
     * O(n * target) complexity
     * dp[i][amt] = minimální počet klientů k dosažení amt pomocí prvních i bank
     */
    private RobberyPlan dynamicProgrammingApproach(List<BankInfo> banks, long targetAmount) {
        int n = banks.size();

        // Pro velké targety použijeme scale factor
        int scale = 1;
        if (targetAmount > 10_000_000) {
            scale = 1000; // Zaokrouhlíme na tisíce
        }

        int scaledTarget = (int) (targetAmount / scale);
        int maxAmount = scaledTarget + 1;

        // DP tabulka: dp[amount] = minimální počet klientů
        int[] dp = new int[maxAmount];
        int[][] choice = new int[n][maxAmount]; // Pro backtracking

        // Init: nekonečno (nedosažitelné)
        for (int i = 0; i < maxAmount; i++) {
            dp[i] = Integer.MAX_VALUE / 2;
        }
        dp[0] = 0; // 0 peněz = 0 klientů

        // DP iterace přes banky
        for (int i = 0; i < n; i++) {
            BankInfo bank = banks.get(i);
            int bankAmount = (int) (bank.getTotalAmount() / scale);
            int bankClients = bank.getClientCount();

            // Iteruj od konce (aby se předešlo opakovanému použití banky)
            for (int amt = maxAmount - 1; amt >= bankAmount; amt--) {
                int newClients = dp[amt - bankAmount] + bankClients;

                if (newClients < dp[amt]) {
                    dp[amt] = newClients;
                    choice[i][amt] = 1; // Použij tuto banku
                }
            }
        }

        // Najdi nejlepší dosažitelnou částku >= target
        int bestAmount = scaledTarget;
        while (bestAmount < maxAmount && dp[bestAmount] == Integer.MAX_VALUE / 2) {
            bestAmount++;
        }

        if (bestAmount >= maxAmount) {
            // Není řešení
            return new RobberyPlan(List.of(), targetAmount);
        }

        // Backtrack pro rekonstrukci řešení
        List<BankInfo> selected = new ArrayList<>();
        int currentAmount = bestAmount;

        for (int i = n - 1; i >= 0 && currentAmount > 0; i--) {
            if (choice[i][currentAmount] == 1) {
                BankInfo bank = banks.get(i);
                selected.add(bank);
                currentAmount -= (int) (bank.getTotalAmount() / scale);
            }
        }

        return new RobberyPlan(selected, targetAmount);
    }

    /**
     * FÁZE 4: Selection
     * Vybere lepší plán podle kritérií:
     * 1. Dosáhl cíle? (achieved >= target)
     * 2. Pokud oba dosáhli nebo oba nedosáhli -> vyber s méně klienty
     * 3. Pokud jen jeden dosáhl -> ten
     */
    private RobberyPlan selectBestPlan(RobberyPlan greedy, RobberyPlan dp, long target) {
        if (dp == null) {
            return greedy; // Jen greedy dostupný
        }

        boolean greedyMeets = greedy.meetsTarget();
        boolean dpMeets = dp.meetsTarget();

        if (greedyMeets && dpMeets) {
            // Oba dosáhli -> vyber s méně klienty
            if (dp.getTotalClients() < greedy.getTotalClients()) {
                logger.info("Selected DP plan (fewer clients)");
                return dp;
            } else {
                logger.info("Selected Greedy plan (fewer or equal clients)");
                return greedy;
            }
        } else if (greedyMeets) {
            logger.info("Selected Greedy plan (meets target, DP doesn't)");
            return greedy;
        } else if (dpMeets) {
            logger.info("Selected DP plan (meets target, Greedy doesn't)");
            return dp;
        } else {
            // Ani jeden nedosáhl -> vyber bližší k cíli
            if (Math.abs(dp.getAchievedAmount() - target) < Math.abs(greedy.getAchievedAmount() - target)) {
                logger.info("Selected DP plan (closer to target)");
                return dp;
            } else {
                logger.info("Selected Greedy plan (closer to target)");
                return greedy;
            }
        }
    }
}
