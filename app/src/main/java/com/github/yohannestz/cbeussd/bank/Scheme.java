package com.github.yohannestz.cbeussd.bank;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.math.BigDecimal;
import java.util.regex.Matcher;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.regex.Pattern;

/**
 * One service with a USSD menu, as described in services.json: its name, code, and what can be done with it, step by step.
 * It only says which screen gets which answer. What protects money is in {@link SchemeFlow} and can't be switched off from here.
 */
public final class Scheme {
    /** A name in both languages. */
    public static final class Text {
        private final String en, am;

        Text(JSONObject o) throws JSONException {
            en = o.getString("en");
            am = o.getString("am");
        }

        public String get(boolean amharic) { return amharic ? am : en; }
    }

    public enum Kind {
        /** Reads one amount and maybe a list. */ BALANCE,
        /** Asks for a recipient and an amount, and shows both again before the PIN that pays. */ SEND,
        /** Walks to a menu and leaves the rest to the user. */ MENU
    }

    /** Something the service can do: one button on the home screen. */
    public final class Action {
        public final Kind kind;
        public final Text name;
        /** May be null. */
        public final Text detail;
        public final String icon;
        public final boolean big;
        final List<Rule> steps = new ArrayList<>();

        private Action(JSONObject o) throws JSONException {
            String k = o.getString("kind");
            if (k.equals("balance")) kind = Kind.BALANCE;
            else if (k.equals("send")) kind = Kind.SEND;
            else if (k.equals("menu")) kind = Kind.MENU;
            else throw new JSONException("Unknown kind " + k);
            name = new Text(o.getJSONObject("name"));
            detail = o.has("detail") ? new Text(o.getJSONObject("detail")) : null;
            icon = o.optString("icon");
            big = o.optBoolean("big");
            JSONArray a = o.getJSONArray("steps");
            boolean reads = false, pays = false;
            for (int i = 0; i < a.length(); i++) {
                Rule r = new Rule(a.getJSONObject(i));
                reads |= r.balance != null;
                pays |= r.pay != null;
                steps.add(r);
            }
            if (reads != (kind == Kind.BALANCE) || pays != (kind == Kind.SEND)) throw new JSONException("Steps don't fit " + k);
        }

        /** @param recipient null, like the amount, unless this sends money */
        public Flow start(String recipient, BigDecimal amount) { return new SchemeFlow(Scheme.this, steps, recipient, amount); }
    }

    /** One known screen and its answer. */
    static final class Rule {
        /** Words on the screen, and the name of an option it must have. Either may be null. */
        final String has, option;
        final String press, type;
        final boolean account;
        /** What the user reads while this happens, or null to say nothing. */
        final Text say;
        final Pattern balance, row, pay;

        Rule(JSONObject o) throws JSONException {
            has = text(o, "has");
            option = text(o, "option");
            press = text(o, "press");
            type = text(o, "type");
            account = o.optBoolean("account");
            say = o.has("say") ? new Text(o.getJSONObject("say")) : null;
            balance = pattern(o, "balance", "amount");
            row = pattern(o, "row", "amount", "date");
            pay = pattern(o, "pay", "name", "amount");
            int answers = (press != null ? 1 : 0) + (type != null ? 1 : 0) + (account ? 1 : 0) + (balance != null ? 1 : 0) + (pay != null ? 1 : 0);
            if (has == null && option == null || answers != 1) throw new JSONException("Unclear step " + o);
        }
    }

    public final String id, code;
    public final Text name;
    /** Words of the screen that wants the PIN before the menu, or null if the service opens without one. */
    public final String login;
    /** What a recipient looks like. Null if nothing can be sent. */
    public final Text hint;
    public final Words words = new Words();
    public final List<Action> actions = new ArrayList<>();
    final String done, more;
    final Pattern total, reference;
    /** Who texts the link to a receipt, and how that link starts. Both null if there is none. */
    public final String sms, link;
    private final List<Pattern> recipients = new ArrayList<>();

    Scheme(JSONObject o) throws JSONException {
        id = o.getString("id");
        name = new Text(o.getJSONObject("name"));
        code = o.getString("code");
        // Longer codes can pay or send airtime without asking anything.
        if (!code.matches("\\*\\d{3,4}#")) throw new JSONException("Not a menu code: " + code);
        login = text(o, "login");
        JSONObject to = o.optJSONObject("recipient"), receipt = o.optJSONObject("receipt"), w = o.optJSONObject("words");
        hint = to == null ? null : new Text(to.getJSONObject("hint"));
        if (to != null) for (int i = 0; i < to.getJSONArray("patterns").length(); i++) recipients.add(Pattern.compile(to.getJSONArray("patterns").getString(i)));
        done = receipt == null ? null : receipt.getString("has");
        more = receipt == null ? null : text(receipt, "more");
        total = receipt == null ? null : pattern(receipt, "total", "amount");
        reference = receipt == null ? null : pattern(receipt, "reference", "reference");
        link = receipt == null ? null : text(receipt, "link");
        sms = link == null ? null : receipt.getString("sms");
        if (link != null && !link.matches("https://[a-z0-9.-]+/([a-z0-9/]*/)?")) throw new JSONException("Bad link " + link);
        JSONArray a = o.getJSONArray("actions");
        for (int i = 0; i < a.length(); i++) {
            Action x = new Action(a.getJSONObject(i));
            if (x.kind == Kind.SEND && (to == null || receipt == null)) throw new JSONException(id + " can't send without recipient and receipt");
            actions.add(x);
        }
        if (w != null) for (Iterator<String> k = w.keys(); k.hasNext(); ) {
            String english = k.next();
            words.add(english, w.getString(english));
        }
    }

    /** The link in the service's text about this payment, or null if the text is about something else. */
    public String receiptLink(String body, Result r) {
        Matcher m = Pattern.compile(Pattern.quote(link) + "[A-Za-z0-9_-]{6,64}").matcher(body);
        if (!m.find() || r.amount.isEmpty() || !body.contains(r.account)) return null;
        BigDecimal amount = new BigDecimal(r.amount.replace(",", ""));
        Matcher n = Pattern.compile("(?<![\\d*])\\d[\\d,]*(?:\\.\\d+)?").matcher(body);
        while (n.find()) if (new BigDecimal(n.group().replace(",", "")).compareTo(amount) == 0) return m.group();
        return null;
    }

    private static String text(JSONObject o, String key) throws JSONException { return o.has(key) ? o.getString(key) : null; }

    private static Pattern pattern(JSONObject o, String key, String... groups) throws JSONException {
        String s = text(o, key);
        if (s == null) return null;
        for (String g : groups) if (!s.contains("(?<" + g + ">")) throw new JSONException(key + " lacks " + g);
        return Pattern.compile(s, Pattern.CASE_INSENSITIVE);
    }

    /** The first action of a kind, or null. */
    public Action find(Kind kind) {
        for (Action a : actions) if (a.kind == kind) return a;
        return null;
    }

    /** Tidies a phone or account number, or returns null if it can't be one. */
    public String recipient(String typed) {
        String d = typed.replaceAll("[^\\d]", "");
        if (d.matches("251[79]\\d{8}")) d = "0" + d.substring(3);
        if (d.matches("[79]\\d{8}")) d = "0" + d;
        for (Pattern p : recipients) if (p.matcher(d).matches()) return d;
        return null;
    }
}
