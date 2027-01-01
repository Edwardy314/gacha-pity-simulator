package gachaLab;

/**
 * GachaLab v0.2 TestSuite - run it with:  java -cp out gachaLab.TestSuite
 * Uses only the standard JDK (no JUnit).
 */
public class TestSuite {
    private static int passed = 0;
    private static int failed = 0;

    public static void main(String[] args) {
        System.out.println("============================================================");
        System.out.println(" GachaLab v0.2 - TestSuite");
        System.out.println("============================================================");

        testRateBoundaries();
        testCoreProbabilities();
        testExpectedAndCombined();
        testQuantiles();
        testStartingStates();
        testMultiTarget();
        testMonotonicity();
        testAgainstBruteForce();
        testInvalidInput();

        System.out.println();
        System.out.println("RESULT: " + passed + " passed, " + failed + " failed");
        if (failed > 0) System.exit(1);
    }

    private static void checkClose(String name, double actual, double expected, double tol) {
        if (Math.abs(actual - expected) <= tol) {
            passed++;
            System.out.println("[PASS] " + name + " = " + actual);
        } else {
            failed++;
            System.out.println("[FAIL] " + name + ": expected " + expected + ", got " + actual);
        }
    }

    private static void checkEquals(String name, long actual, long expected) {
        if (actual == expected) {
            passed++;
            System.out.println("[PASS] " + name + " = " + actual);
        } else {
            failed++;
            System.out.println("[FAIL] " + name + ": expected " + expected + ", got " + actual);
        }
    }

    private static void checkTrue(String name, boolean ok) {
        if (ok) { passed++; System.out.println("[PASS] " + name); }
        else { failed++; System.out.println("[FAIL] " + name); }
    }

    private static void testRateBoundaries() {
        System.out.println();
        System.out.println("-- rate boundary tests (Genshin-like rule) --");
        BannerRule r = BannerRule.genshinLike();
        checkClose("rateAt(1)", r.rateAt(1), 0.006, 1e-12);
        checkClose("rateAt(73)", r.rateAt(73), 0.006, 1e-12);
        checkClose("rateAt(74)", r.rateAt(74), 0.066, 1e-12);
        checkClose("rateAt(89)", r.rateAt(89), 0.966, 1e-12);
        checkClose("rateAt(90)", r.rateAt(90), 1.0, 1e-12);
    }

    private static void testCoreProbabilities() {
        System.out.println();
        System.out.println("-- exact probability tests --");
        GachaEngine e = new GachaEngine(BannerRule.genshinLike());
        checkClose("P(>=1 UP in 10 pulls, fresh)", e.probabilityAtLeastOneFeatured(10, 0, false), 0.029987309240, 1e-6);
        checkClose("P(>=1 UP in 90 pulls, fresh)", e.probabilityAtLeastOneFeatured(90, 0, false), 0.593938349423, 1e-6);
        checkClose("P(>=1 UP in 100 pulls, fresh)", e.probabilityAtLeastOneFeatured(100, 0, false), 0.634188467969, 1e-6);
        checkClose("P(>=1 UP in 180 pulls, fresh)", e.probabilityAtLeastOneFeatured(180, 0, false), 1.0, 1e-9);
        checkClose("P(>=1 UP in 0 pulls)", e.probabilityAtLeastOneFeatured(0, 0, false), 0.0, 0.0);
    }

    private static void testExpectedAndCombined() {
        System.out.println();
        System.out.println("-- expected pulls / combined rate tests --");
        GachaEngine e = new GachaEngine(BannerRule.genshinLike());
        checkClose("E[pulls to first UP]", e.expectedPullsToFirstFeatured(0, false), 93.44599805944638, 0.01);
        checkClose("E[pulls to a 5-star]", e.expectedPullsToFiveStar(), 62.29733203963095, 0.01);
        checkClose("combined 5-star rate", e.combinedFiveStarRate(), 0.01605205178552176, 1e-6);
    }

    private static void testQuantiles() {
        System.out.println();
        System.out.println("-- confidence quantile tests --");
        GachaEngine e = new GachaEngine(BannerRule.genshinLike());
        checkEquals("pulls for 50% confidence", e.pullsForConfidence(0.50, 0, false), 80);
        checkEquals("pulls for 90% confidence", e.pullsForConfidence(0.90, 0, false), 155);
        checkEquals("pulls for 99% confidence", e.pullsForConfidence(0.99, 0, false), 161);
    }

    private static void testStartingStates() {
        System.out.println();
        System.out.println("-- starting-state tests --");
        GachaEngine e = new GachaEngine(BannerRule.genshinLike());
        checkClose("1 pull from pity 73 (pull #74)", e.probabilityAtLeastOneFeatured(1, 73, false), 0.033, 1e-12);
        checkClose("1 pull, next 5-star guaranteed", e.probabilityAtLeastOneFeatured(1, 0, true), 0.006, 1e-12);
        checkClose("1 pull from pity 89, guaranteed", e.probabilityAtLeastOneFeatured(1, 89, true), 1.0, 1e-12);
        checkClose("90 pulls from pity 50", e.probabilityAtLeastOneFeatured(90, 50, false), 0.681735307775, 1e-6);
    }

    private static void testMultiTarget() {
        System.out.println();
        System.out.println("-- multi-target (k featured copies) tests --");
        GachaEngine e = new GachaEngine(BannerRule.genshinLike());
        checkClose("P(>=1) via k-version matches", e.probabilityAtLeastKFeatured(90, 0, false, 1), 0.593938349423, 1e-6);
        checkClose("P(>=3 in 230 pulls from pity 70)", e.probabilityAtLeastKFeatured(230, 70, false, 3), 0.498486432763, 1e-6);
        double[] d = e.featuredCountDistribution(230, 70, false, 3);
        checkClose("dist[1] = P(exactly 1)", d[1], 0.074053188078, 1e-6);
        checkClose("dist[2] = P(exactly 2)", d[2], 0.427460379160, 1e-6);
        checkClose("dist[3] = P(at least 3)", d[3], 0.498486432763, 1e-6);
        double s = 0.0; for (double x : d) s += x;
        checkClose("distribution sums to 1", s, 1.0, 1e-9);
        checkEquals("pulls for 50% confidence, >=3", e.pullsForKConfidence(0.50, 70, false, 3), 231);
        checkEquals("pulls for 90% confidence, >=3", e.pullsForKConfidence(0.90, 70, false, 3), 319);
        checkTrue("guaranteed state improves >=3 odds", e.probabilityAtLeastKFeatured(230, 70, true, 3) > 0.498486432763);
    }

    private static void testMonotonicity() {
        System.out.println();
        System.out.println("-- monotonicity / cumulative-array tests --");
        GachaEngine e = new GachaEngine(BannerRule.genshinLike());
        double[] c = e.cumulativeProbabilities(200, 0, false);
        boolean mono = true;
        for (int i = 1; i < c.length; i++) if (c[i] + 1e-15 < c[i-1]) mono = false;
        checkTrue("cumulative array is non-decreasing", mono);
        checkClose("cumulative[0] is 0", c[0], 0.0, 0.0);
        checkClose("cumulative[200] is 1", c[200], 1.0, 1e-9);
    }

    private static double brute(BannerRule r, int pulls, int pity, boolean g) {
        if (pulls == 0) return 0.0;
        double p5 = r.rateAt(pity + 1);
        double fc = g ? 1.0 : r.getFeaturedRate();
        double ans = p5 * fc;
        double lost = p5 * (1.0 - fc);
        if (lost > 0) ans += lost * brute(r, pulls - 1, 0, r.isGuaranteeEnabled());
        double no5 = 1.0 - p5;
        if (no5 > 0) ans += no5 * brute(r, pulls - 1, pity + 1, g);
        return ans;
    }

    private static void testAgainstBruteForce() {
        System.out.println();
        System.out.println("-- DP vs brute-force enumeration (small artificial rule) --");
        BannerRule r = new BannerRule("tiny", 0.1, 3, 0.2, 5, 0.4, true);
        GachaEngine e = new GachaEngine(r);
        boolean ok = true;
        for (int n = 1; n <= 12; n++) {
            double a = e.probabilityAtLeastOneFeatured(n, 0, false);
            double b = brute(r, n, 0, false);
            if (Math.abs(a - b) > 1e-12) { ok = false; System.out.println("  mismatch n=" + n + ": " + a + " vs " + b); }
        }
        checkTrue("DP equals brute-force for n=1..12", ok);
    }

    private static void testInvalidInput() {
        System.out.println();
        System.out.println("-- invalid input tests --");
        boolean threw = false;
        try { BannerRule.genshinLike().rateAt(0); } catch (IllegalArgumentException ex) { threw = true; }
        checkTrue("rateAt(0) throws", threw);
        threw = false;
        try { new BannerRule("bad", 0.006, 95, 0.06, 90, 0.5, true); } catch (IllegalArgumentException ex) { threw = true; }
        checkTrue("softStart >= hardPity rejects", threw);
        threw = false;
        try { new GachaEngine(BannerRule.genshinLike()).probabilityAtLeastOneFeatured(10, 90, false); } catch (IllegalArgumentException ex) { threw = true; }
        checkTrue("startPity out of range rejects", threw);
    }
}
