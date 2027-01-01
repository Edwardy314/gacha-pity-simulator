package gachaLab;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.border.Border;
import javax.swing.border.EmptyBorder;
import javax.swing.border.TitledBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.HashMap;
import java.util.Map;

/**
 * GachaLab v0.2 - Swing GUI window.
 * Run:  java -cp out gachaLab.Main  (or java -cp out gachaLab.MainFrame)
 */
public class MainFrame extends JFrame {
    private final JTextField baseField = new JTextField("0.6", 8);
    private final JTextField softStartField = new JTextField("74", 8);
    private final JTextField softIncrField = new JTextField("6.0", 8);
    private final JTextField hardPityField = new JTextField("90", 8);
    private final JTextField featuredField = new JTextField("50.0", 8);
    private final JCheckBox guaranteeBox = new JCheckBox("Guarantee after losing 50/50 (da bao di)");
    private final JTextField pityField = new JTextField("0", 8);
    private final JCheckBox guaranteedNowBox = new JCheckBox("Next 5-star is guaranteed");
    private final JTextField pullsField = new JTextField("90", 8);
    private final JTextField targetField = new JTextField("1", 8);

    private final JTextArea resultArea = new JTextArea(16, 42);
    private final JTextArea traceArea = new JTextArea(24, 42);
    private final JTextArea recentArea = new JTextArea(24, 42);
    private final ChartPanel chartPanel = new ChartPanel();
    private final JLabel statusLabel = new JLabel("Ready. Press Calculate.");
    private JLabel softStartLabel;
    private JLabel pityLabel;
    private JButton computeButton;
    private final Map<JTextField, Border> originalBorders = new HashMap<JTextField, Border>();

    public MainFrame() {
        super("GachaLab v0.2 — Gacha Probability Analyzer");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1150, 800);
        setMinimumSize(new Dimension(1000, 700));
        setLocationRelativeTo(null);

        JPanel root = new JPanel(new BorderLayout(10, 10));
        root.setBorder(new EmptyBorder(10, 10, 10, 10));
        root.add(makeHeader(), BorderLayout.NORTH);
        root.add(makeBody(), BorderLayout.CENTER);
        setContentPane(root);

        captureBorders();
        installValidationListeners();
        loadInitialState();
        refreshRecentArea();
        if (computeButton != null) getRootPane().setDefaultButton(computeButton);
        addWindowListener(new WindowAdapter() {
            @Override public void windowClosing(WindowEvent e) { saveStateToPrefs(); }
        });
    }

    private JPanel makeHeader() {
        JPanel h = new JPanel(new BorderLayout());
        JLabel title = new JLabel("GachaLab v0.2 — Gacha Probability Analyzer");
        title.setFont(new Font("SansSerif", Font.BOLD, 22));
        title.setForeground(new Color(31, 56, 100));
        JLabel sub = new JLabel("Enter a rule set, current state and goal -> exact probability by dynamic programming.");
        h.add(title, BorderLayout.NORTH);
        h.add(sub, BorderLayout.SOUTH);
        return h;
    }

    private JPanel makeBody() {
        JPanel left = new JPanel();
        left.setLayout(new javax.swing.BoxLayout(left, javax.swing.BoxLayout.Y_AXIS));
        left.add(makeRulePanel());
        left.add(javax.swing.Box.createVerticalStrut(8));
        left.add(makeStatePanel());
        left.add(javax.swing.Box.createVerticalStrut(8));
        left.add(makeGoalPanel());
        left.add(javax.swing.Box.createVerticalStrut(8));
        left.add(makeButtons());
        left.add(statusLabel);

        JScrollPane leftScroll = new JScrollPane(left);
        leftScroll.setPreferredSize(new Dimension(450, 600));
        leftScroll.setBorder(null);

        resultArea.setEditable(false);
        resultArea.setFont(new Font("Monospaced", Font.PLAIN, 13));
        traceArea.setEditable(false);
        traceArea.setFont(new Font("Monospaced", Font.PLAIN, 12));
        recentArea.setEditable(false);
        recentArea.setFont(new Font("Monospaced", Font.PLAIN, 12));

        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("Result", new JScrollPane(resultArea));
        tabs.addTab("Calculation trace", new JScrollPane(traceArea));
        tabs.addTab("Cumulative curve", chartPanel);
        tabs.addTab("Recent calculations", makeRecentPanel());

        JPanel body = new JPanel(new BorderLayout(10, 10));
        body.add(leftScroll, BorderLayout.WEST);
        body.add(tabs, BorderLayout.CENTER);
        return body;
    }

    private JPanel makeRecentPanel() {
        JPanel p = new JPanel(new BorderLayout(4, 4));
        p.add(new JScrollPane(recentArea), BorderLayout.CENTER);
        JButton clear = new JButton("Clear recent");
        clear.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) { PrefsStore.clearRecent(); refreshRecentArea(); }
        });
        p.add(clear, BorderLayout.SOUTH);
        return p;
    }

    private JPanel makeRulePanel() {
        JPanel p = new JPanel(new GridLayout(0, 1, 4, 2));
        p.setBorder(new TitledBorder("1) Banner rule — percent fields: 0.6 means 0.6%"));
        addRow(p, "Base 5-star rate (%)", baseField, "0–100");
        softStartLabel = addRow(p, "Soft-pity start pull number (0 = off)", softStartField, "0 or 1–89 (hardPity−1)");
        addRow(p, "Soft-pity increase per pull (percentage points)", softIncrField, "0–100");
        addRow(p, "Hard-pity pull number", hardPityField, "1–1000");
        addRow(p, "Featured (UP) chance when 5-star appears (%)", featuredField, "0–100");
        p.add(guaranteeBox);
        return p;
    }

    private JPanel makeStatePanel() {
        JPanel p = new JPanel(new GridLayout(0, 1, 4, 2));
        p.setBorder(new TitledBorder("2) Current state"));
        pityLabel = addRow(p, "Current pity count (pulls since last 5-star)", pityField, "0–89 (hardPity−1)");
        p.add(guaranteedNowBox);
        return p;
    }

    private JPanel makeGoalPanel() {
        JPanel p = new JPanel(new GridLayout(0, 1, 4, 2));
        p.setBorder(new TitledBorder("3) Goal"));
        addRow(p, "Pulls available (not counting pity)", pullsField, "0–5000");
        addRow(p, "How many featured 5-stars to get (target)", targetField, "1–20");
        return p;
    }

    private JLabel addRow(JPanel panel, String label, JTextField field, String rangeText) {
        JLabel l = new JLabel(label + "  [" + rangeText + "]");
        JPanel row = new JPanel(new BorderLayout(4, 2));
        row.add(l, BorderLayout.CENTER);
        field.setColumns(8);
        row.add(field, BorderLayout.EAST);
        panel.add(row);
        return l;
    }

    private JPanel makeButtons() {
        JPanel bp = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 4));
        computeButton = new JButton("Calculate");
        JButton resetButton = new JButton("Reset to Genshin example");
        computeButton.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) { compute(); }
        });
        resetButton.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) { resetToExample(); validateInputs(); }
        });
        bp.add(computeButton);
        bp.add(resetButton);
        return bp;
    }

    private JTextField[] inputFields() {
        return new JTextField[]{baseField, softStartField, softIncrField, hardPityField,
                featuredField, pityField, pullsField, targetField};
    }

    private void captureBorders() {
        for (JTextField f : inputFields()) originalBorders.put(f, f.getBorder());
    }

    private void installValidationListeners() {
        DocumentListener dl = new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { validateInputs(); }
            public void removeUpdate(DocumentEvent e) { validateInputs(); }
            public void changedUpdate(DocumentEvent e) { validateInputs(); }
        };
        for (JTextField f : inputFields()) f.getDocument().addDocumentListener(dl);
        guaranteeBox.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) { validateInputs(); }
        });
        guaranteedNowBox.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) { validateInputs(); }
        });
    }

    private void setFieldError(JTextField f, boolean error) {
        if (error) f.setBorder(BorderFactory.createLineBorder(new Color(190, 30, 30), 2));
        else f.setBorder(originalBorders.get(f));
    }

    private static double parseOrNaN(String s) {
        try { return parseDoubleText(s); } catch (Exception ex) { return Double.NaN; }
    }

    private static int parseIntOrMin(String s) {
        try { return Integer.parseInt(s.trim()); } catch (Exception ex) { return Integer.MIN_VALUE; }
    }

    private static boolean inRange(double v, double lo, double hi) {
        return !Double.isNaN(v) && v >= lo && v <= hi;
    }

    /** Checks every field, paints invalid fields red, disables the Calculate button. */
    private boolean validateInputs() {
        boolean ok = true;
        StringBuilder msg = new StringBuilder();

        double base = parseOrNaN(baseField.getText());
        boolean baseOk = inRange(base, 0, 100);
        if (!baseOk) msg.append(" base rate 0–100;");
        ok &= baseOk; setFieldError(baseField, !baseOk);

        int hard = parseIntOrMin(hardPityField.getText());
        boolean hardOk = hard >= 1 && hard <= 1000;
        if (!hardOk) msg.append(" hard pity 1–1000;");
        ok &= hardOk; setFieldError(hardPityField, !hardOk);

        int softStart = parseIntOrMin(softStartField.getText());
        boolean softStartOk = softStart >= 0 && (softStart == 0 || (hardOk && softStart < hard));
        if (!softStartOk) msg.append(" soft start 0 or 1–hardPity−1;");
        ok &= softStartOk; setFieldError(softStartField, !softStartOk);

        double inc = parseOrNaN(softIncrField.getText());
        boolean incOk = inRange(inc, 0, 100);
        if (!incOk) msg.append(" soft increment 0–100;");
        ok &= incOk; setFieldError(softIncrField, !incOk);

        double feat = parseOrNaN(featuredField.getText());
        boolean featOk = inRange(feat, 0, 100);
        if (!featOk) msg.append(" featured chance 0–100;");
        ok &= featOk; setFieldError(featuredField, !featOk);

        int pity = parseIntOrMin(pityField.getText());
        boolean pityOk = hardOk && pity >= 0 && pity < hard;
        if (!pityOk) msg.append(" current pity 0–hardPity−1;");
        ok &= pityOk; setFieldError(pityField, !pityOk);

        int pulls = parseIntOrMin(pullsField.getText());
        boolean pullsOk = pulls >= 0 && pulls <= 5000;
        if (!pullsOk) msg.append(" pulls 0–5000;");
        ok &= pullsOk; setFieldError(pullsField, !pullsOk);

        int target = parseIntOrMin(targetField.getText());
        boolean targetOk = target >= 1 && target <= 20;
        if (!targetOk) msg.append(" target 1–20;");
        ok &= targetOk; setFieldError(targetField, !targetOk);

        if (hardOk) {
            softStartLabel.setText("Soft-pity start pull number (0 = off)  [0 or 1–" + (hard - 1) + " (hardPity−1)]");
            pityLabel.setText("Current pity count (pulls since last 5-star)  [0–" + (hard - 1) + "]");
        }
        if (computeButton != null) computeButton.setEnabled(ok);
        if (ok) {
            statusLabel.setForeground(new Color(0, 110, 0));
            statusLabel.setText("Input OK. Press Calculate.");
        } else {
            statusLabel.setForeground(new Color(190, 30, 30));
            statusLabel.setText("Invalid input - fix red fields:" + msg);
        }
        return ok;
    }

    private void resetToExample() {
        baseField.setText("0.6");
        softStartField.setText("74");
        softIncrField.setText("6.0");
        hardPityField.setText("90");
        featuredField.setText("50.0");
        guaranteeBox.setSelected(true);
        pityField.setText("0");
        guaranteedNowBox.setSelected(false);
        pullsField.setText("90");
        targetField.setText("1");
        resultArea.setText("Enter numbers, then press Calculate.\nThe Genshin-like example rules are filled in by default.");
        traceArea.setText("The calculation trace will appear here after Calculate.");
        chartPanel.clear();
        statusLabel.setForeground(Color.DARK_GRAY);
        statusLabel.setText("Ready.");
        validateInputs();
    }

    private void loadInitialState() {
        String[] v = PrefsStore.loadLast();
        if (v == null || v.length < 10) {
            resetToExample();
            return;
        }
        try {
            baseField.setText(v[0]);
            softStartField.setText(v[1]);
            softIncrField.setText(v[2]);
            hardPityField.setText(v[3]);
            featuredField.setText(v[4]);
            guaranteeBox.setSelected(Boolean.parseBoolean(v[5]));
            pityField.setText(v[6]);
            guaranteedNowBox.setSelected(Boolean.parseBoolean(v[7]));
            pullsField.setText(v[8]);
            targetField.setText(v[9]);
            statusLabel.setForeground(Color.DARK_GRAY);
            statusLabel.setText("Restored last used banner.");
            validateInputs();
        } catch (Exception ex) {
            resetToExample();
        }
    }

    private void saveStateToPrefs() {
        String[] v = new String[]{
                baseField.getText().trim(), softStartField.getText().trim(), softIncrField.getText().trim(),
                hardPityField.getText().trim(), featuredField.getText().trim(),
                Boolean.toString(guaranteeBox.isSelected()), pityField.getText().trim(),
                Boolean.toString(guaranteedNowBox.isSelected()), pullsField.getText().trim(),
                targetField.getText().trim()
        };
        PrefsStore.saveLast(v);
    }

    private void refreshRecentArea() {
        java.util.List<String> list = PrefsStore.getRecent();
        if (list == null || list.isEmpty()) {
            recentArea.setText("(no recent calculations yet)");
            return;
        }
        StringBuilder sb = new StringBuilder();
        for (String s : list) sb.append(s).append("\n");
        recentArea.setText(sb.toString());
    }

    private static double parseDoubleText(String s) {
        return Double.parseDouble(s.trim().replace("%", "").replace(",", "."));
    }

    private void compute() {
        if (!validateInputs()) return;
        try {
            double basePct = parseDoubleText(baseField.getText());
            int softStart = Integer.parseInt(softStartField.getText().trim());
            double incPct = parseDoubleText(softIncrField.getText());
            int hard = Integer.parseInt(hardPityField.getText().trim());
            double featPct = parseDoubleText(featuredField.getText());
            boolean guaranteeOn = guaranteeBox.isSelected();
            int startPity = Integer.parseInt(pityField.getText().trim());
            boolean startGuaranteed = guaranteedNowBox.isSelected();
            int pulls = Integer.parseInt(pullsField.getText().trim());
            int target = Integer.parseInt(targetField.getText().trim());

            BannerRule rule = new BannerRule("GUI custom banner", basePct / 100.0, softStart,
                    incPct / 100.0, hard, featPct / 100.0, guaranteeOn);
            GachaEngine e = new GachaEngine(rule);

            double p = e.probabilityAtLeastKFeatured(pulls, startPity, startGuaranteed, target);
            double expected = e.expectedPullsToFirstFeatured(startPity, startGuaranteed);
            double[] dist = e.featuredCountDistribution(pulls, startPity, startGuaranteed, target);

            StringBuilder sb = new StringBuilder();
            sb.append("---------------- RESULT ----------------\n");
            sb.append("Rule : ").append(rule.describe()).append("\n");
            sb.append("State: startPity=").append(startPity).append(", guaranteed=").append(startGuaranteed)
              .append(", pulls=").append(pulls).append(", target=").append(target).append(" featured\n");
            sb.append(String.format("P(at least %d featured in %d pulls) = %.4f%%%n", target, pulls, p * 100.0));
            sb.append("Distribution: ");
            for (int c = 0; c < target; c++) sb.append(String.format("P(exactly %d)=%.4f%%; ", c, dist[c] * 100.0));
            sb.append(String.format("P(at least %d)=%.4f%%%n", target, dist[target] * 100.0));
            if (Double.isInfinite(expected)) {
                sb.append("Expected pulls to first featured = infinite\n");
            } else {
                sb.append(String.format("Expected pulls to first featured = %.2f%n", expected));
                sb.append(String.format("Pulls for 50%% / 90%% / 99%% confidence: %d / %d / %d%n",
                        e.pullsForKConfidence(0.50, startPity, startGuaranteed, target),
                        e.pullsForKConfidence(0.90, startPity, startGuaranteed, target),
                        e.pullsForKConfidence(0.99, startPity, startGuaranteed, target)));
            }
            sb.append(String.format("Combined 5-star rate = %.3f%%%n", e.combinedFiveStarRate() * 100.0));
            sb.append("----------------------------------------");
            resultArea.setText(sb.toString());

            double[] cum = new double[pulls + 1];
            for (int i = 0; i <= pulls; i++) cum[i] = e.probabilityAtLeastKFeatured(i, startPity, startGuaranteed, target);
            chartPanel.setData(cum, "P(at least " + target + " featured by pull i)");
            traceArea.setText(buildTrace(e, rule, pulls, startPity, startGuaranteed, target, cum));

            saveStateToPrefs();
            String time = new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm").format(new java.util.Date());
            String record = time + " | " + rule.describe() + " | pulls=" + pulls + ", pity=" + startPity
                    + ", target=" + target + " | P=" + String.format("%.2f%%", p * 100.0);
            PrefsStore.addRecent(record);
            refreshRecentArea();

            statusLabel.setForeground(new Color(0, 110, 0));
            statusLabel.setText("Calculated OK.");
        } catch (NumberFormatException ex) {
            statusLabel.setForeground(new Color(190, 30, 30));
            statusLabel.setText("Invalid input: " + ex.getMessage());
        } catch (IllegalArgumentException ex) {
            statusLabel.setForeground(new Color(190, 30, 30));
            statusLabel.setText("Invalid input: " + ex.getMessage());
        }
    }

    private String buildTrace(GachaEngine e, BannerRule rule, int pulls, int startPity, boolean startGuaranteed, int target, double[] cumTarget) {
        StringBuilder tb = new StringBuilder();
        tb.append("---------------- CALCULATION TRACE ----------------\n");
        tb.append("State: (pity count, guarantee flag, copies obtained) -> DP.\n");
        tb.append("  p5(t) = rate of a 5-star at pull t (t = 1 is the first pull after the last 5-star)\n");
        tb.append("  featured chance = g==1 ? 100% : featuredRate\n");
        tb.append("  next[0][1] += mass * p5 * (1 - featuredChance)   <- lost the 50/50\n");
        tb.append("  next[pity+1][g] += mass * (1 - p5)               <- no 5-star\n");
        tb.append("  P(at least k by i) = sum of state mass with c=k after i pulls\n");
        tb.append("  Multi-target: add c = number of featured so far (0..").append(target).append(") to the state.\n\n");
        tb.append("    i | P(at least ").append(target).append(" by i)\n");
        int step = Math.max(1, pulls / 20);
        for (int i = 1; i <= pulls; i++) {
            if (i <= 10 || i % step == 0 || i == pulls)
                tb.append(String.format("%5d | %14.4f%%%n", i, cumTarget[i] * 100.0));
        }
        tb.append("\nCount distribution at n = ").append(pulls).append(":\n");
        tb.append("  c = number of featured 5-stars obtained (c=").append(target).append(" means at least ").append(target).append(")\n");
        double[] dist = e.featuredCountDistribution(pulls, startPity, startGuaranteed, target);
        for (int c = 0; c < target; c++) tb.append(String.format("  c=%d (exactly): %.4f%%%n", c, dist[c] * 100.0));
        tb.append(String.format("  c=%d (at least): %.4f%%%n", target, dist[target] * 100.0));
        tb.append("---------------------------------------------------");
        return tb.toString();
    }

    public static void main(String[] args) {
        javax.swing.SwingUtilities.invokeLater(new Runnable() {
            public void run() { new MainFrame().setVisible(true); }
        });
    }
}
