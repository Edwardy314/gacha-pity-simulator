package gachaLab;

/**
 * BannerRule describes one gacha banner's probability rules.
 * All probabilities are decimals in [0, 1]: 0.006 means 0.6%.
 */
public class BannerRule {
    private final String name;
    private final double baseRate;        // 5-star chance for a normal pull
    private final int softStart;          // first pull number (1-based) with boosted rate; 0 = disabled
    private final double softIncrement;   // added chance per pull from softStart onward
    private final int hardPity;           // pull number at which a 5-star is guaranteed
    private final double featuredRate;    // chance that a 5-star is the featured (UP) item
    private final boolean guaranteeEnabled; // after a lost 50/50, is the next 5-star guaranteed?

    public BannerRule(String name, double baseRate, int softStart, double softIncrement,
                      int hardPity, double featuredRate, boolean guaranteeEnabled) {
        this.name = (name == null || name.trim().isEmpty()) ? "Custom banner" : name;
        this.baseRate = baseRate;
        this.softStart = softStart;
        this.softIncrement = softIncrement;
        this.hardPity = hardPity;
        this.featuredRate = featuredRate;
        this.guaranteeEnabled = guaranteeEnabled;
        validate();
    }

    /** A textbook example: Genshin-style character banner. */
    public static BannerRule genshinLike() {
        return new BannerRule("Genshin-like character banner (example)",
                0.006, 74, 0.06, 90, 0.5, true);
    }

    private void validate() {
        if (Double.isNaN(baseRate) || baseRate < 0 || baseRate > 1)
            throw new IllegalArgumentException("baseRate must be in [0, 1]");
        if (hardPity < 1 || hardPity > 100000)
            throw new IllegalArgumentException("hardPity must be between 1 and 100000");
        if (softStart < 0)
            throw new IllegalArgumentException("softStart must be >= 0 (0 = no soft pity)");
        if (softStart > 0 && softStart >= hardPity)
            throw new IllegalArgumentException("softStart must be < hardPity (or 0 to disable)");
        if (Double.isNaN(softIncrement) || softIncrement < 0 || softIncrement > 1)
            throw new IllegalArgumentException("softIncrement must be in [0, 1]");
        if (Double.isNaN(featuredRate) || featuredRate < 0 || featuredRate > 1)
            throw new IllegalArgumentException("featuredRate must be in [0, 1]");
    }

    /**
     * Probability that the given pull is a 5-star.
     * pullNumber = 1 means the first pull after the last 5-star.
     */
    public double rateAt(int pullNumber) {
        if (pullNumber < 1) throw new IllegalArgumentException("pullNumber must be >= 1");
        if (pullNumber >= hardPity) return 1.0;
        if (softStart > 0 && pullNumber >= softStart) {
            return Math.min(1.0, baseRate + (pullNumber - softStart + 1) * softIncrement);
        }
        return baseRate;
    }

    public String getName() { return name; }
    public double getBaseRate() { return baseRate; }
    public int getSoftStart() { return softStart; }
    public double getSoftIncrement() { return softIncrement; }
    public int getHardPity() { return hardPity; }
    public double getFeaturedRate() { return featuredRate; }
    public boolean isGuaranteeEnabled() { return guaranteeEnabled; }

    /** Short human-readable description of this rule. */
    public String describe() {
        String s = String.format("%s | base %.3f%%", name, baseRate * 100.0);
        if (softStart > 0) {
            s += String.format(", soft pity from pull %d (+%.2f%% per pull)", softStart, softIncrement * 100.0);
        } else {
            s += ", no soft pity";
        }
        s += String.format(", hard pity %d, featured %.1f%%", hardPity, featuredRate * 100.0);
        s += guaranteeEnabled ? ", guarantee ON" : ", guarantee OFF";
        return s;
    }
}
