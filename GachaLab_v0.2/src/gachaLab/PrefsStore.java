package gachaLab;

import java.util.ArrayList;
import java.util.List;
import java.util.prefs.Preferences;

/**
 * Small wrapper around java.util.prefs.Preferences (standard JDK, no files needed).
 * Stores (a) the last form values ("last banner") and (b) a list of recent calculations.
 */
public class PrefsStore {
    private static final Preferences P = Preferences.userNodeForPackage(PrefsStore.class);
    private static final String[] KEYS = {
            "base", "softStart", "softInc", "hard", "featured",
            "guarantee", "pity", "guaranteedNow", "pulls", "target"
    };
    private static final String RECENT = "recent";
    private static final int MAX_RECENT = 15;

    public static String[] loadLast() {
        try {
            String[] v = new String[KEYS.length];
            for (int i = 0; i < KEYS.length; i++) v[i] = P.get("last." + KEYS[i], null);
            if (v[0] == null) return null;
            return v;
        } catch (Exception ex) {
            return null;
        }
    }

    public static void saveLast(String[] v) {
        try {
            for (int i = 0; i < KEYS.length && i < v.length; i++) P.put("last." + KEYS[i], v[i]);
            P.flush();
        } catch (Exception ex) {
            // preferences are optional - ignore failure
        }
    }

    public static List<String> getRecent() {
        List<String> out = new ArrayList<String>();
        try {
            String raw = P.get(RECENT, "");
            if (raw == null || raw.isEmpty()) return out;
            String[] lines = raw.split("\\n");
            for (String l : lines) if (!l.trim().isEmpty()) out.add(l);
        } catch (Exception ex) {
            // ignore
        }
        return out;
    }

    public static void addRecent(String record) {
        try {
            List<String> list = getRecent();
            list.add(0, record);
            while (list.size() > MAX_RECENT) list.remove(list.size() - 1);
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < list.size(); i++) {
                if (i > 0) sb.append("\n");
                sb.append(list.get(i));
            }
            P.put(RECENT, sb.toString());
            P.flush();
        } catch (Exception ex) {
            // ignore
        }
    }

    public static void clearRecent() {
        try { P.remove(RECENT); P.flush(); } catch (Exception ex) { }
    }
}
