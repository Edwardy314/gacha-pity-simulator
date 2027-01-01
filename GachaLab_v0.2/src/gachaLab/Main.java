package gachaLab;

import java.util.Scanner;

/**
 * GachaLab v0.2 entry point: Swing GUI by default; --console runs the old console menu.
 * Run:  java -cp out gachaLab.Main
 */
public class Main {
    private static final Scanner IN = new Scanner(System.in);

    public static void main(String[] args) {
        if (args != null && args.length > 0 && "--console".equals(args[0])) {
            runConsole();
            return;
        }
        javax.swing.SwingUtilities.invokeLater(new Runnable() {
            public void run() { new MainFrame().setVisible(true); }
        });
    }

    private static void runConsole() {
        System.out.println("============================================================");
        System.out.println(" GachaLab v0.2 - Gacha Probability Analyzer (console prototype)");
        System.out.println("============================================================");

        boolean keepGoing = true;
        while (keepGoing) {
            System.out.println();
            System.out.println("1) Quick calculation - Genshin-like example rule");
            System.out.println("2) Custom rule (you type the rule)");
            System.out.println("3) Show the example rule's per-pull 5-star rate table");
            System.out.println("4) Run self-tests (TestSuite)");
            System.out.println("0) Exit");
            int choice = askInt("Choose an option: ", 1);
            if (choice == 0) {
                keepGoing = false;
            } else if (choice == 1) {
                runQuick();
            } else if (choice == 2) {
                runCustom();
            } else if (choice == 3) {
                showRateTable(BannerRule.genshinLike());
            } else if (choice == 4) {
                TestSuite.main(new String[0]);
            } else {
                System.out.println("Unknown option.");
            }
        }
        System.out.println("Bye.");
    }

    private static void runQuick() {
        BannerRule rule = BannerRule.genshinLike();
        System.out.println();
        System.out.println("Example rule: " + rule.describe());
        int pulls = askInt("How many pulls do you want to test? [90]: ", 90);
        int startPity = askInt("Current pity count (pulls since last 5-star, 0 = fresh) [0]: ", 0);
        boolean startGuaranteed = askYesNo("Is your next 5-star guaranteed? (y/N) [N]: ", false);
        int target = askInt("How many featured 5-stars do you want to get? [1]: ", 1);
        try {
            showResult(rule, pulls, startPity, startGuaranteed, target);
            if (askYesNo("Show the calculation trace? (y/N) [N]: ", false)) {
                showTrace(rule, pulls, startPity, startGuaranteed);
            }
        } catch (IllegalArgumentException ex) {
            System.out.println("Invalid input: " + ex.getMessage());
        }
    }

    private static void runCustom() {
        System.out.println();
        System.out.println("=== Custom rule ===");
        System.out.println("Press Enter to accept the default value shown in [brackets].");
        double basePct = askDouble("Base 5-star chance, in % [0.6]: ", 0.6);
        int softStart = askInt("Soft-pity start pull number (0 = disable) [74]: ", 74);
        double incPct = askDouble("Soft-pity increase per pull, in percentage points [6.0]: ", 6.0);
        int hard = askInt("Hard-pity pull number [90]: ", 90);
        double featPct = askDouble("Featured (UP) chance when a 5-star appears, in % [50.0]: ", 50.0);
        boolean guarEnabled = askYesNo("Enable the guarantee after losing the 50/50? (Y/n) [Y]: ", true);

        BannerRule rule;
        try {
            rule = new BannerRule("Custom banner", basePct / 100.0, softStart, incPct / 100.0,
                    hard, featPct / 100.0, guarEnabled);
        } catch (IllegalArgumentException ex) {
            System.out.println("Invalid rule: " + ex.getMessage());
            return;
        }
        System.out.println("Rule accepted: " + rule.describe());

        int pulls = askInt("How many pulls do you want to test? [90]: ", 90);
        int startPity = askInt("Current pity count (0 = fresh) [0]: ", 0);
        boolean startGuaranteed = askYesNo("Is your next 5-star guaranteed? (y/N) [N]: ", false);
        int target = askInt("How many featured 5-stars do you want to get? [1]: ", 1);
        try {
            showResult(rule, pulls, startPity, startGuaranteed, target);
            if (askYesNo("Show the calculation trace? (y/N) [N]: ", false)) {
                showTrace(rule, pulls, startPity, startGuaranteed);
            }
        } catch (IllegalArgumentException ex) {
            System.out.println("Invalid input: " + ex.getMessage());
        }
    }

    private static void showResult(BannerRule rule, int pulls, int startPity, boolean startGuaranteed, int target) {
        GachaEngine e = new GachaEngine(rule);
        double p = e.probabilityAtLeastKFeatured(pulls, startPity, startGuaranteed, target);
        double expected = e.expectedPullsToFirstFeatured(startPity, startGuaranteed);
        boolean possible = rule.getFeaturedRate() > 0.0 || startGuaranteed || rule.isGuaranteeEnabled();

        System.out.println();
        System.out.println("---------------- RESULT ----------------");
        System.out.println("Rule : " + rule.describe());
        System.out.println("State: startPity=" + startPity + ", guaranteed=" + startGuaranteed + ", pulls=" + pulls
                + ", target=" + target + " featured");
        System.out.printf("P(at least %d featured in %d pulls) = %.4f%%%n", target, pulls, p * 100.0);
        if (target > 1) {
            double[] dist = e.featuredCountDistribution(pulls, startPity, startGuaranteed, target);
            System.out.print("Distribution: ");
            for (int c = 0; c < target; c++) System.out.printf("P(exactly %d)=%.4f%%; ", c, dist[c] * 100.0);
            System.out.printf("P(at least %d)=%.4f%%%n", target, dist[target] * 100.0);
        }
        if (Double.isInfinite(expected)) {
            System.out.println("Expected pulls to first featured = infinite (this rule can never give a featured item)");
        } else {
            System.out.printf("Expected pulls to first featured = %.2f%n", expected);
            System.out.printf("Pulls needed for 50%% / 90%% / 99%% confidence (at least %d featured) = %d / %d / %d%n",
                    target,
                    e.pullsForKConfidence(0.50, startPity, startGuaranteed, target),
                    e.pullsForKConfidence(0.90, startPity, startGuaranteed, target),
                    e.pullsForKConfidence(0.99, startPity, startGuaranteed, target));
        }
        System.out.printf("Combined 5-star rate (1 / E[pulls to a 5-star]) = %.3f%%%n",
                e.combinedFiveStarRate() * 100.0);
        System.out.println("----------------------------------------");
        if (!possible) System.out.println("Note: featuredRate is 0 and the guarantee is off, so success is impossible.");
    }

    private static void showTrace(BannerRule rule, int pulls, int startPity, boolean startGuaranteed) {
        GachaEngine e = new GachaEngine(rule);
        double[] cum = e.cumulativeProbabilities(pulls, startPity, startGuaranteed);
        System.out.println();
        System.out.println("---------------- CALCULATION TRACE ----------------");
        System.out.println("How the DP works:");
        System.out.println("  State after i pulls (no featured yet): (pity, g), g=1 means next 5-star is guaranteed.");
        System.out.println("  p5 = rate(pity + 1); featured chance = g==1 ? 100% : featuredRate.");
        System.out.println("  next[0][1] += mass * p5 * (1 - featuredChance)   <- lost the 50/50");
        System.out.println("  next[pity+1][g] += mass * (1 - p5)               <- no 5-star");
        System.out.println("  P(at least one by i) = 1 - sum(cur after i pulls)");
        System.out.println("  Multi-target: add c = number of featured so far (0..k) to the state; a featured 5-star adds 1 to c.");
        System.out.println();
        System.out.println("   i | P(first featured at i) | P(at least one by i)");
        int step = Math.max(1, (pulls + 19) / 20);
        for (int i = 1; i <= pulls; i++) {
            if (i <= 15 || i % step == 0 || i == pulls) {
                double delta = cum[i] - cum[i - 1];
                System.out.printf("%4d | %22.6f%% | %20.6f%%%n", i, delta * 100.0, cum[i] * 100.0);
            }
        }
        System.out.println("---------------------------------------------------");
    }

    private static void showRateTable(BannerRule rule) {
        System.out.println();
        System.out.println("Per-pull 5-star rate for: " + rule.describe());
        System.out.println(" pull | 5-star rate");
        for (int t = 1; t <= rule.getHardPity(); t++) {
            System.out.printf("%5d | %8.2f%%%n", t, rule.rateAt(t) * 100.0);
        }
    }

    private static String readLine(String prompt) {
        System.out.print(prompt);
        if (!IN.hasNextLine()) return "";
        return IN.nextLine().trim();
    }

    private static int askInt(String prompt, int defaultValue) {
        while (true) {
            String s = readLine(prompt);
            if (s.isEmpty()) return defaultValue;
            try { return Integer.parseInt(s); }
            catch (NumberFormatException ex) { System.out.println("Please enter a whole number."); }
        }
    }

    private static double askDouble(String prompt, double defaultValue) {
        while (true) {
            String s = readLine(prompt);
            if (s.isEmpty()) return defaultValue;
            try { return Double.parseDouble(s.replace("%", "").replace(",", ".").trim()); }
            catch (NumberFormatException ex) { System.out.println("Please enter a number."); }
        }
    }

    private static boolean askYesNo(String prompt, boolean defaultValue) {
        String s = readLine(prompt);
        if (s.isEmpty()) return defaultValue;
        char c = s.charAt(0);
        if (c == 'y' || c == 'Y') return true;
        if (c == 'n' || c == 'N') return false;
        return defaultValue;
    }
}
