# GachaLab v0.2 — Gacha Probability Analyzer (Swing GUI + console prototype)

AP Computer Science A · Vibe Coding Innovation Project
Milestone: **v0.2 — Improved Version**

## What this prototype does

- Lets the user define ANY gacha rule set: base 5-star rate, soft-pity start and
  per-pull increase, hard pity, featured (UP) chance, guarantee on/off.
- Lets the user enter a current state: pity count since last 5-star and
  whether the next 5-star is guaranteed.
- Computes with exact dynamic programming:
  - P(at least one featured item in n pulls)
  - expected pulls to the first featured item
  - pulls needed for 50% / 90% / 99% confidence
  - the "combined 5-star rate" = 1 / E[pulls to a 5-star]
  - a step-by-step calculation trace (per-pull table + recurrence)
- Multi-target: enter how many featured 5-stars you want (e.g. 3) and get
  P(at least k featured), the full count distribution, and confidence quantiles.
  Example (Genshin-like rule): 230 pulls, 70 current pity, target 3 -> 49.8486%;
  50%/90% confidence needs 231 / 319 pulls.
- Validation: every field shows its valid range; invalid fields get a red border and the Calculate button is disabled.
- Remembers the last used banner via java.util.prefs.Preferences, and keeps a "Recent calculations" list (last 15).
- Built-in TestSuite with 36 assertions (boundary cases, known values, DP vs brute force).

## Files

    src/gachaLab/BannerRule.java     rule model, validation, rateAt(t)
    src/gachaLab/GachaEngine.java    DP probability engine, expected value, quantiles
    src/gachaLab/MainFrame.java      Swing GUI window
    src/gachaLab/ChartPanel.java     Java2D cumulative-probability chart
    src/gachaLab/PrefsStore.java     Preferences: last banner + recent calculations
    src/gachaLab/TestSuite.java      self-tests
    src/gachaLab/Main.java           entry point (GUI by default; --console for old menu)
    run.bat / run_console.bat        double-click to compile + run GUI / console (Windows)
    run_tests.bat                    double-click to compile + run the tests (Windows)
    run.sh                           same for macOS / Linux

## How to run (Windows, JDK only — no libraries)

1. Open PowerShell in this folder (or double-click run.bat).
2. Compile:  javac -encoding UTF-8 -d out src\gachaLab\*.java
3. Run:      java -cp out gachaLab.Main        (opens the Swing window)
4. Console:  java -cp out gachaLab.Main --console
5. Tests:    java -cp out gachaLab.TestSuite

If javac is not found: install a JDK (e.g. Adoptium Temurin 17/21) — a JRE alone is not enough.

## Console menu

    1) Quick calculation - Genshin-like example rule
    2) Custom rule (you type the rule)
    3) Show the example rule's per-pull 5-star rate table
    4) Run self-tests (TestSuite)
    0) Exit

Default example rule: base 0.6%, soft pity from pull 74 (+6% per pull), hard pity 90,
50/50 featured chance, guarantee enabled.
With 90 pulls from a fresh state this gives P(at least one UP) = 59.39%.

## v0.2 scope

The v0.2 improved version has a Swing GUI (rule inputs, state inputs, target copies,
result panel, calculation trace, cumulative-probability chart), field-level validation,
Preferences-based persistence (last banner + Recent calculations list) and the old console menu (run_console.bat).
