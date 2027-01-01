package gachaLab;

/**
 * GachaEngine computes exact probabilities with dynamic programming.
 *
 * State after i pulls (still no featured item):
 *   pity = number of pulls since the last 5-star (0 .. hardPity-1)
 *   g    = whether the next 5-star is guaranteed featured (0 or 1)
 *
 * Transition for one pull:
 *   p5 = rule.rateAt(pity + 1)
 *   featured chance = g == 1 ? 1 : rule.getFeaturedRate()
 *   success mass is removed; if the 5-star is not featured, state goes to (0, 1)
 *   (only when the guarantee is enabled); a non-5-star goes to (pity + 1, g).
 */
public class GachaEngine {
    private final BannerRule rule;

    public GachaEngine(BannerRule rule) {
        if (rule == null) throw new IllegalArgumentException("rule must not be null");
        this.rule = rule;
    }

    public BannerRule getRule() { return rule; }

    private double[][] initialState(int startPity, boolean startGuaranteed) {
        if (startPity < 0 || startPity >= rule.getHardPity())
            throw new IllegalArgumentException("startPity must be in [0, hardPity-1]");
        double[][] cur = new double[rule.getHardPity()][2];
        cur[startPity][startGuaranteed ? 1 : 0] = 1.0;
        return cur;
    }

    /** One DP step: returns the distribution of states in which no featured item has been obtained yet. */
    private double[][] advance(double[][] cur) {
        int h = rule.getHardPity();
        double[][] next = new double[h][2];
        for (int p = 0; p < h; p++) {
            double p5 = rule.rateAt(p + 1);
            for (int g = 0; g < 2; g++) {
                double v = cur[p][g];
                if (v == 0.0) continue;
                double featuredChance = (g == 1) ? 1.0 : rule.getFeaturedRate();

                // A 5-star happens and is NOT featured -> state resets to pity 0.
                double lost = v * p5 * (1.0 - featuredChance);
                if (lost != 0.0) {
                    if (rule.isGuaranteeEnabled()) next[0][1] += lost;
                    else next[0][0] += lost;
                }

                // No 5-star on this pull -> pity count increases by one.
                double no5 = v * (1.0 - p5);
                if (no5 != 0.0 && p + 1 < h) next[p + 1][g] += no5;
            }
        }
        return next;
    }

    private static double sum(double[][] a) {
        double s = 0.0;
        for (double[] row : a) for (double v : row) s += v;
        return s;
    }

    /**
     * P(at least one featured item in the next 'pulls' pulls), starting from
     * startPity (pulls since last 5-star) and startGuaranteed (next 5-star guaranteed).
     */
    public double probabilityAtLeastOneFeatured(int pulls, int startPity, boolean startGuaranteed) {
        if (pulls < 0) throw new IllegalArgumentException("pulls must be >= 0");
        double[][] cur = initialState(startPity, startGuaranteed);
        for (int i = 0; i < pulls; i++) cur = advance(cur);
        double remain = sum(cur);
        double p = 1.0 - remain;
        if (p < 0.0) return 0.0;      // guard against tiny floating-point noise
        if (p > 1.0) return 1.0;
        return p;
    }

    /** Cumulative probability after 0..pulls pulls. Index i = P(at least one featured by i pulls). */
    public double[] cumulativeProbabilities(int pulls, int startPity, boolean startGuaranteed) {
        if (pulls < 0) throw new IllegalArgumentException("pulls must be >= 0");
        double[] result = new double[pulls + 1];
        double[][] cur = initialState(startPity, startGuaranteed);
        for (int i = 1; i <= pulls; i++) {
            cur = advance(cur);
            double p = 1.0 - sum(cur);
            result[i] = p < 0 ? 0 : (p > 1 ? 1 : p);
        }
        return result;
    }

    /**
     * Distribution of the number of featured (UP) 5-stars obtained in the next
     * 'pulls' pulls, starting from startPity / startGuaranteed.
     * result[c] = P(exactly c) for c < maxCount; result[maxCount] = P(at least maxCount).
     */
    public double[] featuredCountDistribution(int pulls, int startPity,
                                               boolean startGuaranteed, int maxCount) {
        if (pulls < 0) throw new IllegalArgumentException("pulls must be >= 0");
        if (maxCount < 1 || maxCount > 200) throw new IllegalArgumentException("maxCount must be in [1, 200]");
        if (startPity < 0 || startPity >= rule.getHardPity())
            throw new IllegalArgumentException("startPity must be in [0, hardPity-1]");
        int h = rule.getHardPity();
        double[][][] cur = new double[maxCount + 1][h][2];
        cur[0][startPity][startGuaranteed ? 1 : 0] = 1.0;
        for (int i = 0; i < pulls; i++) {
            double[][][] next = new double[maxCount + 1][h][2];
            for (int c = 0; c <= maxCount; c++) {
                for (int p = 0; p < h; p++) {
                    for (int g = 0; g < 2; g++) {
                        double v = cur[c][p][g];
                        if (v == 0.0) continue;
                        double p5 = rule.rateAt(p + 1);
                        double featuredChance = (g == 1) ? 1.0 : rule.getFeaturedRate();

                        double got = v * p5 * featuredChance;
                        if (got != 0.0) next[Math.min(maxCount, c + 1)][0][0] += got;

                        double lost = v * p5 * (1.0 - featuredChance);
                        if (lost != 0.0) {
                            if (rule.isGuaranteeEnabled()) next[c][0][1] += lost;
                            else next[c][0][0] += lost;
                        }

                        double no5 = v * (1.0 - p5);
                        if (no5 != 0.0 && p + 1 < h) next[c][p + 1][g] += no5;
                    }
                }
            }
            cur = next;
        }
        double[] result = new double[maxCount + 1];
        for (int c = 0; c <= maxCount; c++) {
            double s = 0.0;
            for (int p = 0; p < h; p++) for (int g = 0; g < 2; g++) s += cur[c][p][g];
            result[c] = s;
        }
        return result;
    }

    /** P(at least k featured (UP) 5-stars in the next 'pulls' pulls). */
    public double probabilityAtLeastKFeatured(int pulls, int startPity, boolean startGuaranteed, int k) {
        if (k <= 0) return 1.0;
        double[] d = featuredCountDistribution(pulls, startPity, startGuaranteed, k);
        return d[k];
    }

    /** Smallest n such that P(at least k featured in n pulls) >= target. */
    public int pullsForKConfidence(double target, int startPity, boolean startGuaranteed, int k) {
        if (target <= 0.0) return 0;
        if (target > 1.0) throw new IllegalArgumentException("target must be in (0, 1]");
        int hi = 1;
        while (hi <= 1000000 && probabilityAtLeastKFeatured(hi, startPity, startGuaranteed, k) < target) hi *= 2;
        if (hi > 1000000) return -1;
        int lo = 1;
        while (lo < hi) {
            int mid = lo + (hi - lo) / 2;
            if (probabilityAtLeastKFeatured(mid, startPity, startGuaranteed, k) >= target) hi = mid;
            else lo = mid + 1;
        }
        return lo;
    }

    /**
     * Expected number of pulls needed to get the first featured item.
     * E[T] = sum_{i >= 0} P(T > i): we add the probability mass that is still
     * without a featured item before each step.
     */
    public double expectedPullsToFirstFeatured(int startPity, boolean startGuaranteed) {
        boolean possible = rule.getFeaturedRate() > 0.0 || startGuaranteed || rule.isGuaranteeEnabled();
        if (!possible) return Double.POSITIVE_INFINITY;
        double[][] cur = initialState(startPity, startGuaranteed);
        double expected = 0.0;
        for (int i = 0; i < 2000000; i++) {
            double mass = sum(cur);
            if (mass < 1e-14) break;
            expected += mass;
            cur = advance(cur);
        }
        return expected;
    }

    /**
     * Smallest n such that P(at least one featured in n pulls) >= target.
     * Binary search (the probability is non-decreasing in n).
     * Returns -1 if no such n was found below the search limit.
     */
    public int pullsForConfidence(double target, int startPity, boolean startGuaranteed) {
        if (target <= 0.0) return 0;
        if (target > 1.0) throw new IllegalArgumentException("target must be in (0, 1]");
        int hi = 1;
        while (hi <= 1000000 && probabilityAtLeastOneFeatured(hi, startPity, startGuaranteed) < target) hi *= 2;
        if (hi > 1000000) return -1;
        int lo = 1;
        while (lo < hi) {
            int mid = lo + (hi - lo) / 2;
            if (probabilityAtLeastOneFeatured(mid, startPity, startGuaranteed) >= target) hi = mid;
            else lo = mid + 1;
        }
        return lo;
    }

    /** Expected number of pulls to the next 5-star, starting from 0 pity. */
    public double expectedPullsToFiveStar() {
        double survival = 1.0;
        double expected = 0.0;
        for (int t = 1; t <= rule.getHardPity(); t++) {
            expected += survival;
            survival *= (1.0 - rule.rateAt(t));
        }
        return expected;
    }

    /** "Combined probability including pity" = 1 / E[pulls to a 5-star]. */
    public double combinedFiveStarRate() {
        return 1.0 / expectedPullsToFiveStar();
    }
}
