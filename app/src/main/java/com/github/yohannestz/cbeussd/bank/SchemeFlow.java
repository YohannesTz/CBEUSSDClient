package com.github.yohannestz.cbeussd.bank;

import com.github.yohannestz.cbeussd.ussd.UssdPage;

import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Follows a {@link Scheme}. Whatever the scheme says, this holds:
 * money only moves after the user saw the bank's own name and amount and typed the PIN;
 * those must match what was asked for; and no screen is answered the same way twice.
 */
final class SchemeFlow extends Flow {
    private final Scheme scheme;
    private final List<Scheme.Rule> rules;
    /** Null unless money is being sent. */
    private final String recipient;
    private final BigDecimal amount;
    private Payment payment;
    /** The pages of the bank's last message. */
    private final List<String> receipt = new ArrayList<>();
    private int at;

    SchemeFlow(Scheme scheme, List<Scheme.Rule> rules, String recipient, BigDecimal amount) {
        this.scheme = scheme;
        this.rules = rules;
        this.recipient = recipient;
        this.amount = amount;
    }

    @Override public int at() { return at; }
    @Override public boolean sends() { return amount != null; }

    @Override
    public List<String> says(boolean amharic) {
        List<String> l = new ArrayList<>();
        for (Scheme.Rule r : rules) if (r.say != null) l.add(fill(r.say.get(amharic), amount == null ? "" : new DecimalFormat("#,##0.##", DecimalFormatSymbols.getInstance(Locale.ENGLISH)).format(amount)));
        return l;
    }

    private String fill(String s, String money) { return amount == null ? s : s.replace("{recipient}", recipient).replace("{amount}", money); }

    /** Never goes back, so a screen that shows up again doesn't undo what the user saw. */
    private void reached(int rule) {
        int n = scheme.login == null ? 0 : 1;
        for (int i = 0; i <= rule; i++) if (rules.get(i).say != null) n++;
        at = Math.max(at, n);
    }

    @Override
    public Step next(UssdPage p) {
        if (at == 0 && scheme.login != null && !p.canReply) {
            // The phone's own message that the call failed.
            Result r = new Result(Result.Kind.CLOSED);
            r.message = p.text;
            return Step.done(r);
        }
        if (at == 0 && scheme.login != null) at = 1;
        if (p.canReply && p.options.isEmpty() && scheme.login != null && p.has(scheme.login)) return Step.login(!once("login"));
        for (int i = 0; i < rules.size(); i++) {
            Scheme.Rule r = rules.get(i);
            if (r.has != null && !p.has(r.has) || r.option != null && p.key(r.option) == null) continue;
            if (mayHavePaid() && r.pay == null) continue;
            Step s = apply(r, i, p);
            if (s != null) {
                reached(i);
                return s;
            }
        }
        if (payment != null && mayHavePaid()) return afterPaying(p);
        return p.canReply ? Step.show(p) : Step.done(Result.message(p.text));
    }

    private Step apply(Scheme.Rule r, int i, UssdPage p) {
        if (r.balance != null) return balance(r, p);
        if (!p.canReply) return null;
        if (r.pay != null) return amount == null ? null : pay(r, p);
        if (r.account) return account(p);
        if (r.press != null) return p.key(r.press) != null && once("rule" + i) ? Step.reply(p.key(r.press)) : null;
        // Text only goes where text is asked for, and never where a PIN is.
        if (!p.options.isEmpty() || p.asksPin() || r.type.contains("{") && amount == null || !once("rule" + i)) return null;
        return Step.reply(fill(r.type, amount == null ? "" : amount.toPlainString()));
    }

    private static Step balance(Scheme.Rule r, UssdPage p) {
        Matcher m = r.balance.matcher(flat(p));
        if (!m.find()) return null;
        Result result = new Result(Result.Kind.BALANCE);
        result.amount = m.group("amount");
        if (r.row != null) {
            Matcher row = r.row.matcher(p.raw);
            while (row.find()) result.transactions.add(new String[]{row.group("amount"), row.group("date")});
        }
        return Step.done(result);
    }

    /** Picks the account by itself when there is only one. */
    private Step account(UssdPage p) {
        int n = 0;
        String key = null;
        for (UssdPage.Option o : p.options) {
            if (o.label.equalsIgnoreCase("Back") || o.label.equalsIgnoreCase("Next")) continue;
            n++;
            key = o.key;
        }
        if (n == 0 || !once("account")) return null;
        return n == 1 && p.key("Next") == null ? Step.reply(key) : Step.choose(p);
    }

    private Step pay(Scheme.Rule r, UssdPage p) {
        Matcher m = r.pay.matcher(flat(p));
        if (!m.find()) return Step.done(mismatch(p));
        payment = new Payment(m.group("name").trim(), r.pay.pattern().contains("(?<account>") ? m.group("account") : "", new BigDecimal(m.group("amount").replace(",", "")));
        boolean phone = recipient.length() == 10;
        if (payment.amount.compareTo(amount) != 0 || !phone && !recipient.endsWith(payment.account)) return Step.done(mismatch(p));
        return Step.pay(payment, !once("pay"));
    }

    private Step afterPaying(UssdPage p) {
        if (receipt.isEmpty() && !p.has(scheme.done)) {
            // Back in the menu without a receipt.
            return Step.done(about(p.canReply && !p.options.isEmpty() ? super.closed() : Result.message(p.text)));
        }
        receipt.add(p.text.replaceAll("\\s+", " "));
        reached(rules.size() - 1);
        at++;
        String more = scheme.more == null ? null : p.key(scheme.more);
        return more != null && once("receipt") ? Step.reply(more) : Step.done(sent());
    }

    @Override
    public Result closed() { return receipt.isEmpty() ? about(super.closed()) : sent(); }

    /** Says which payment the result is about, once there is one. */
    private Result about(Result r) {
        if (payment == null) return r;
        r.name = payment.name;
        r.account = payment.account;
        r.amount = payment.amount.toPlainString();
        return r;
    }

    private Result sent() {
        Result r = about(new Result(Result.Kind.SENT));
        r.total = find(scheme.total, "amount");
        r.reference = find(scheme.reference, "reference");
        r.message = String.join(" ", receipt);
        return r;
    }

    private String find(Pattern p, String group) {
        if (p == null) return "";
        Matcher m = p.matcher(String.join(" ", receipt));
        if (m.find()) return m.group(group);
        // Banks cut long messages anywhere, also in the middle of a number.
        m = p.matcher(String.join("", receipt));
        return m.find() ? m.group(group) : "";
    }

    private static Result mismatch(UssdPage p) {
        Result r = new Result(Result.Kind.MISMATCH);
        r.message = p.text;
        return r;
    }

    private static String flat(UssdPage p) { return p.raw.replaceAll("\\s+", " "); }
}
