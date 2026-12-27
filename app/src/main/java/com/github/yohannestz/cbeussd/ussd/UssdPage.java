package com.github.yohannestz.cbeussd.ussd;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** One USSD screen: what it says and what can be answered. */
public final class UssdPage {
    public static final class Option {
        public final String key, label;
        Option(String key, String label) { this.key = key; this.label = label; }
    }

    private static final Pattern OPTION = Pattern.compile("(\\d{1,2}|[#*])\\s*[:.)]\\s*(\\S.*)");

    public final String raw, text;
    public final List<Option> options = new ArrayList<>();
    /** False for the last screen of a session, which only has an OK button. */
    public final boolean canReply;

    public UssdPage(String raw, boolean canReply) {
        this.raw = raw.trim();
        this.canReply = canReply;
        StringBuilder rest = new StringBuilder();
        int last = 0;
        for (String part : this.raw.split("\\R")) {
            String line = part.trim();
            Matcher m = OPTION.matcher(line);
            // Menu numbers only go up, which keeps a line such as "12:30 today" out of the list.
            if (canReply && m.matches() && (!Character.isDigit(m.group(1).charAt(0)) || Integer.parseInt(m.group(1)) == last + 1)) {
                options.add(new Option(m.group(1), m.group(2).trim()));
                if (Character.isDigit(m.group(1).charAt(0))) last++;
            } else if (!line.isEmpty()) {
                if (rest.length() > 0) rest.append('\n');
                rest.append(line);
            }
        }
        text = rest.toString();
    }

    /** Ignores case and line breaks, which phones put in different places. */
    public boolean has(String words) {
        return raw.replaceAll("\\s+", " ").toLowerCase(Locale.ROOT).contains(words.toLowerCase(Locale.ROOT));
    }

    /** The key to press for an option with exactly this name, or null. */
    public String key(String label) {
        for (Option o : options) if (o.label.equalsIgnoreCase(label)) return o.key;
        return null;
    }

    public boolean asksPin() { return canReply && options.isEmpty() && has("pin"); }
}
