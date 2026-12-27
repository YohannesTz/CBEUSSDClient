package com.github.yohannestz.cbeussd.bank;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.github.yohannestz.cbeussd.ussd.UssdPage;

import org.json.JSONException;
import org.json.JSONObject;
import org.junit.Test;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.Signature;
import java.util.Base64;

/** The bank's screens with made-up people and numbers. */
public class CbeTest {
    private static final String LOGIN = "Welcome to CBE Mobile Banking. Please enter your PIN to login:";
    private static final String MENU = "1:My Account\n2:Transfer to CBE Account\n3:Beneficiary\n4:Own Account Transfer\n5:CBE Fast Loan\n6:ATM Cash Out\n7:Airtime\n8:Other Transfers\n9:CBEBirr\n10:Next";
    private static final String FROM = "Transfer from CBE Account\n1:Saving Account-1111\n2:Back";
    private static final String TO = "Please enter Phone OR account you want to transfer";
    private static final String AMOUNT = "Abebe Kebede Tola ETB Saving Account-1111 to Sara M. B ETB Saving Account-2222\nEnter Amount";
    private static final String REASON = "Abebe Kebede Tola ETB Saving Account 1111 to Sara M. B ETB Saving Account 2222\nAmount:5\nEnter Reason";
    private static final String PAY = "Abebe Kebede Tola ETB Saving Account 1111 to Sara M. B ETB Saving Account 2222\nAmount:5\nRemark:Transfer\n\nEnter PIN to pay";
    private static final String DONE = "Completed ETB5.61 transfer From Abebe Kebede Tola to Sara Mamo Bekele-2222. To Transfer on 27/12/2026 FT26361ABC2D Service Charge\n#:Next";
    private static final String CHARGE = "ETB0.61\nVAT(15%)ETB0.08\n1:Back";
    private static final String ACCOUNT = "1000000002222";

    private final String json = read("src/main/assets/services.json");
    private final Scheme bank = scheme(json);

    private static String read(String file) {
        try {
            return new String(Files.readAllBytes(Paths.get(file)), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new AssertionError(e);
        }
    }
    private static Scheme scheme(String json) {
        try {
            return new Services(json).get("cbe");
        } catch (JSONException e) {
            throw new AssertionError(e);
        }
    }

    private static Step step(Flow f, String text) { return f.next(new UssdPage(text, true)); }
    private static void replies(Flow f, String screen, String answer) {
        Step s = step(f, screen);
        assertEquals(Step.Kind.REPLY, s.kind);
        assertEquals(answer, s.text);
    }
    private Flow toPin(String recipient, String amount) {
        Flow f = bank.find(Scheme.Kind.SEND).start(recipient, new BigDecimal(amount));
        assertEquals(Step.Kind.LOGIN, step(f, LOGIN).kind);
        replies(f, MENU, "2");
        replies(f, FROM, "1");
        replies(f, TO, recipient);
        replies(f, AMOUNT, amount);
        replies(f, REASON, "Transfer");
        return f;
    }

    @Test
    public void sendsMoney() {
        Flow f = toPin(ACCOUNT, "5");
        assertEquals("To: " + ACCOUNT, f.says(false).get(2));
        assertEquals(5, f.at());
        Step pay = step(f, PAY);
        assertEquals(6, f.at());
        assertEquals(Step.Kind.PAY, pay.kind);
        assertEquals("Sara M. B", pay.payment.name);
        assertEquals("2222", pay.payment.account);
        assertFalse(f.mayHavePaid());
        f.paying();
        replies(f, DONE, "#");
        assertEquals(1 + f.says(false).size() + 1, f.at());
        Result r = step(f, CHARGE).result;
        assertEquals(Result.Kind.SENT, r.kind);
        assertEquals("5", r.amount);
        assertEquals("5.61", r.total);
        assertEquals("FT26361ABC2D", r.reference);
    }

    @Test
    public void findsTheReceiptInTheBanksText() {
        String text = "Dear Abebe Kebede Tola You have successfully transferred ETB 1,500.00 from account 1********1111 to account 1********2222 (SARA MAMO BEKELE)."
                + " Your current balance is ETB 12,345.67. Thanks for Banking with CBE. https://mbreciept.cbe.com.et/a1-bcDEfGHi2j3kLMnoP4Q  for feedback: https://forms.gle/x";
        Result r = new Result(Result.Kind.SENT);
        r.account = "2222";
        r.amount = "1500";
        assertEquals("https://mbreciept.cbe.com.et/a1-bcDEfGHi2j3kLMnoP4Q", bank.receiptLink(text, r));
        r.amount = "1111";
        assertEquals(null, bank.receiptLink(text, r));
        r.amount = "1500";
        r.account = "3333";
        assertEquals(null, bank.receiptLink(text, r));
        r.account = "2222";
        assertEquals(null, bank.receiptLink(text.replace("mbreciept.cbe", "mbreciept-cbe"), r));
    }

    /** With long names the bank cuts its message in the middle of the ID. */
    @Test
    public void joinsATransactionIdFromTwoPages() {
        for (int cut = 2; cut <= 12; cut++) {
            Flow f = toPin(ACCOUNT, "5");
            step(f, PAY);
            f.paying();
            int at = DONE.indexOf("FT26") + cut;
            replies(f, DONE.substring(0, at) + "\n#:Next", "#");
            Result r = step(f, DONE.substring(at, DONE.indexOf("\n")) + CHARGE).result;
            assertEquals("FT26361ABC2D", r.reference);
            assertEquals("5.61", r.total);
        }
    }

    @Test
    public void stopsWhenTheBankShowsSomethingElse() {
        assertEquals(Result.Kind.MISMATCH, step(toPin(ACCOUNT, "5"), PAY.replace("Amount:5", "Amount:50")).result.kind);
        assertEquals(Result.Kind.MISMATCH, step(toPin("1000000003333", "5"), PAY).result.kind);
        assertEquals(Result.Kind.MISMATCH, step(toPin(ACCOUNT, "5"), "Enter PIN to pay").result.kind);
        assertEquals(Step.Kind.PAY, step(toPin("0911000000", "5"), PAY).kind);
        assertEquals(Step.Kind.PAY, step(toPin(ACCOUNT, "5"), PAY.replace("Amount:5", "Amount:5.00")).kind);
    }

    @Test
    public void neverAnswersTheSameScreenTwice() {
        Flow f = toPin(ACCOUNT, "5");
        for (String s : new String[]{MENU, FROM, TO, AMOUNT, REASON}) assertEquals(Step.Kind.SHOW, step(f, s).kind);
        assertFalse(step(f, PAY).again);
        f.paying();
        assertTrue(step(f, PAY).again);
        assertTrue(step(f, LOGIN).again);
    }

    @Test
    public void tellsWhetherMoneyMayHaveMoved() {
        Flow f = toPin(ACCOUNT, "5");
        step(f, PAY);
        assertEquals(Result.Kind.CLOSED, f.closed().kind);
        f.paying();
        assertEquals(Result.Kind.UNKNOWN, f.closed().kind);
        assertEquals("Sara M. B", f.closed().name);
        assertEquals(Result.Kind.UNKNOWN, step(f, MENU).result.kind);
        assertEquals("Insufficient balance", f.next(new UssdPage("Insufficient balance", false)).result.message);
        step(f, DONE);
        assertEquals(Result.Kind.SENT, f.closed().kind);
    }

    @Test
    public void readsTheBalance() {
        Flow f = bank.find(Scheme.Kind.BALANCE).start(null, null);
        step(f, LOGIN);
        replies(f, MENU, "1");
        replies(f, "Select Account\n1:Saving Account-1111\n2:Back", "1");
        Result r = step(f, "Abebe Kebede\nAvailable Balance is ETB 1,234.50\nTransactions\n1:-5.0 on 27/12\n2:+1.0 on 27/12\n3:Back\n4:Next").result;
        assertEquals("1,234.50", r.amount);
        assertEquals(2, r.transactions.size());
        assertEquals("+1.0", r.transactions.get(1)[0]);
    }

    @Test
    public void letsTheUserPickBetweenAccounts() {
        Flow f = bank.find(Scheme.Kind.BALANCE).start(null, null);
        assertEquals(Step.Kind.CHOOSE, step(f, "Select Account\n1:Saving Account-1111\n2:Saving Account-3333\n3:Back").kind);
    }

    @Test
    public void readsOptions() {
        assertEquals(10, new UssdPage(MENU, true).options.size());
        assertEquals("#", new UssdPage(DONE, true).key("Next"));
        assertTrue(new UssdPage("Closes at\n12:30 today", true).options.isEmpty());
        assertTrue(new UssdPage(MENU, false).options.isEmpty());
    }

    @Test
    public void checksRecipients() {
        assertEquals("0911000000", bank.recipient("+251 911 000 000"));
        assertEquals("0711000000", bank.recipient("711000000"));
        assertEquals(ACCOUNT, bank.recipient("1000 0000 02222"));
        for (String bad : new String[]{"", "911", "0811000000", "100000000222", "10000000022222"}) assertNull(bank.recipient(bad));
    }

    @Test
    public void followsAChangedMenu() {
        Flow f = scheme(json.replace("Transfer to CBE Account\"", "Send to CBE\"")).find(Scheme.Kind.SEND).start(ACCOUNT, new BigDecimal(5));
        replies(f, MENU.replace("Transfer to CBE Account", "Send to CBE"), "2");
    }

    @Test
    public void refusesUnsafeSchemes() {
        for (String[] c : new String[][]{{"*889#", "*806*0911000000*500#"}, {"\"format\": 1", "\"format\": 2"}, {"(?<name>", "(?:"}, {"\"press\": \"Airtime\"", "\"x\": 1"}}) {
            assertTrue(json.contains(c[0]));
            try {
                new Services(json.replace(c[0], c[1]));
            } catch (JSONException e) {
                continue;
            }
            throw new AssertionError(c[1]);
        }
    }

    /** Even a scheme gone wrong can't type into a PIN screen or pay without the user. */
    @Test
    public void schemeCannotAnswerAPin() {
        Flow f = scheme(json.replace("\"Enter Reason\"", "\"PIN\"").replace("Enter PIN to pay\"", "never\"")).find(Scheme.Kind.SEND).start(ACCOUNT, new BigDecimal(5));
        assertEquals(Step.Kind.SHOW, step(f, PAY).kind);
    }

    @Test
    public void opensOnlySignedFiles() throws Exception {
        KeyPairGenerator g = KeyPairGenerator.getInstance("EC");
        g.initialize(256);
        KeyPair k = g.generateKeyPair();
        Signature s = Signature.getInstance("SHA256withECDSA");
        s.initSign(k.getPrivate());
        s.update(json.trim().getBytes(StandardCharsets.UTF_8));
        String file = "{\"signature\":\"" + Base64.getEncoder().encodeToString(s.sign()) + "\",\"scheme\":" + json.trim() + "}";
        String key = Base64.getEncoder().encodeToString(k.getPublic().getEncoded());
        new JSONObject(file);
        assertEquals(json.trim(), Signed.open(file, key));
        assertNull(Signed.open(file.replace("Airtime", "airtime"), key));
        assertNull(Signed.open(file)); // Signed, but not with our key.
        assertNull(Signed.open(json));
        assertNull(Signed.open(""));
    }

    /** A second service needs nothing but JSON, and may have no PIN and nothing to send. */
    @Test
    public void takesAnotherService() throws JSONException {
        JSONObject o = new JSONObject(json);
        o.getJSONArray("services").put(new JSONObject("{\"id\":\"demo\",\"name\":{\"en\":\"Demo\",\"am\":\"Demo\"},\"code\":\"*999#\",\"actions\":["
                + "{\"kind\":\"balance\",\"name\":{\"en\":\"A\",\"am\":\"A\"},\"steps\":[{\"has\":\"Your credit\",\"balance\":\"credit is (?<amount>[\\\\d.]+)\"},{\"option\":\"Balance\",\"press\":\"Balance\"}]}]}"));
        Services all = new Services(o.toString());
        assertEquals(2, all.all.size());
        assertEquals("cbe", all.get("gone").id);
        Scheme demo = all.get("demo");
        assertNull(demo.login);
        Flow f = demo.find(Scheme.Kind.BALANCE).start(null, null);
        replies(f, "Welcome\n1:Buy\n2:Balance", "2");
        assertEquals("12.50", f.next(new UssdPage("Your credit is 12.50 birr", false)).result.amount);
    }

    @Test
    public void tellsAFailedCallFromAnAnswer() {
        Flow f = bank.find(Scheme.Kind.BALANCE).start(null, null);
        assertEquals(0, f.at());
        assertEquals(Result.Kind.CLOSED, f.next(new UssdPage("Connection problem or invalid MMI code.", false)).result.kind);
        assertEquals(0, f.at());
        step(f, LOGIN);
        assertEquals(1, f.at());
        assertEquals(Result.Kind.MESSAGE, f.next(new UssdPage("Your account is locked", false)).result.kind);
    }
}
