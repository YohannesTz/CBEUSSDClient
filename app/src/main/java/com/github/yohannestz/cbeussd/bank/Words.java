package com.github.yohannestz.cbeussd.bank;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/** The bank's English in Amharic, from its {@link Scheme}. Anything not listed stays as the bank wrote it. */
public final class Words {
    private final Map<String, String> am = new HashMap<>();

    void add(String english, String amharic) { am.put(english.toLowerCase(Locale.ROOT), amharic); }

    public String of(String text, boolean amharic) {
        if (!amharic) return text;
        StringBuilder b = new StringBuilder();
        for (String line : text.split("\n")) {
            if (b.length() > 0) b.append('\n');
            b.append(line(line.trim()));
        }
        return b.toString();
    }

    private String line(String s) {
        String word = am.get(s.toLowerCase(Locale.ROOT));
        if (word != null) return word;
        // "Saving Account-1111"
        int dash = s.lastIndexOf('-');
        word = dash > 0 ? am.get(s.substring(0, dash).trim().toLowerCase(Locale.ROOT)) : null;
        return word == null ? s : word + " " + s.substring(dash + 1).trim();
    }
}
