package com.github.yohannestz.fakebank;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.ProgressDialog;
import android.os.Bundle;
import android.os.Handler;
import android.text.InputType;
import android.util.Log;
import android.widget.EditText;

/** PIN 1234. Recipient 0900000000 closes the session after the payment PIN; 0900000001 shows a different amount. */
public class UssdActivity extends Activity {
    private static final String MENU = "1:My Account\n2:Transfer to CBE Account\n3:Beneficiary\n4:Own Account Transfer\n5:CBE Fast Loan\n6:ATM Cash Out\n7:Airtime\n8:Other Transfers\n9:CBEBirr\n10:Next";
    private static final String ME = "Abebe Kebede Tola ETB Saving Account", TO = "Sara M. B ETB Saving Account";
    private final Handler h = new Handler();
    private String at, to, amount;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        go("login");
    }

    @Override
    protected void onNewIntent(android.content.Intent i) {
        super.onNewIntent(i);
        go("login");
    }

    /** The first calls fail: adb shell settings put global fake_fail 1 */
    private static int failed;

    private void go(String next) {
        at = next.equals("login") && failed < android.provider.Settings.Global.getInt(getContentResolver(), "fake_fail", 0) ? "fail" : next;
        if (at.equals("fail")) failed++;
        ProgressDialog p = new ProgressDialog(this);
        p.setMessage("USSD code running…");
        p.setCancelable(false);
        p.show();
        h.postDelayed(() -> { p.dismiss(); show(); }, 700);
    }

    /** Cuts the ID in two, as the bank does when names are long. */
    private boolean split() { return "0900000002".equals(to); }

    private String text() {
        String end = to == null ? "" : to.substring(to.length() - 4);
        switch (at) {
            case "fail": return "Connection problem or invalid MMI code.";
            case "login": return "Welcome to CBE Mobile Banking.\nPlease enter your PIN to login:";
            case "wrong": return "Wrong PIN. Please enter your PIN to login:";
            case "menu": return MENU;
            case "accounts": return "Select Account\n1:Saving Account-1111\n2:Back";
            case "balance": return "Abebe Kebede\nAvailable Balance is ETB 12,345.67\nTransactions\n1:-5.0 on 27/12\n2:+1000.0 on 27/12\n3:-250.0 on 26/12\n4:-700.0 on 26/12\n5:-900.0 on 25/12\n6:Back\n7:Next";
            case "from": return "Transfer from CBE Account\n1:Saving Account-1111\n2:Back";
            case "to": return "Please enter Phone OR account you want to transfer";
            case "amount": return ME + "-1111 to " + TO + "-" + end + "\nEnter Amount";
            case "reason": return ME + " 1111 to " + TO + " " + end + "\nAmount:" + amount + "\nEnter Reason";
            case "pay": return ME + " 1111 to " + TO + " " + end + "\nAmount:" + ("0900000001".equals(to) ? amount + "0" : amount) + "\nRemark:Transfer\n\nEnter PIN to pay";
            case "done": return "Completed ETB" + amount + ".61 transfer From Abebe Kebede Tola to Sara Mamo Bekele-" + end + ". To Transfer on 27/12/2026 FT2636" + (split() ? "" : "1ABC2D Service Charge") + "\n#:Next";
            case "charge": return (split() ? "1ABC2D Service Charge" : "") + "ETB0.61\nVAT(15%)ETB0.08\n1:Back";
            case "airtime": return "Airtime\n1:For Self\n2:For Others\n3:Back";
            case "topup": return "Enter Amount";
            default: return "Invalid input";
        }
    }

    private void show() {
        boolean last = at.equals("end") || at.equals("fail");
        AlertDialog.Builder b = new AlertDialog.Builder(this).setMessage(text()).setCancelable(false);
        if (last) {
            b.setPositiveButton(android.R.string.ok, (d, w) -> finish()).show();
            return;
        }
        EditText e = new EditText(this);
        e.setInputType(InputType.TYPE_CLASS_TEXT);
        b.setView(e).setPositiveButton("Send", (d, w) -> answer(e.getText().toString())).setNegativeButton("Cancel", (d, w) -> finish()).show();
    }

    private void answer(String s) {
        Log.i("FakeBank", at + " <- " + s);
        switch (at) {
            case "login": case "wrong": go(s.equals("1234") ? "menu" : "wrong"); break;
            case "menu": go(s.equals("1") ? "accounts" : s.equals("2") ? "from" : s.equals("7") ? "airtime" : "end"); break;
            case "accounts": go(s.equals("1") ? "balance" : "menu"); break;
            case "balance": go("accounts"); break;
            case "from": go(s.equals("1") ? "to" : "menu"); break;
            case "to": to = s; go("amount"); break;
            case "amount": amount = s; go("reason"); break;
            case "reason": go("pay"); break;
            case "pay": if (to.equals("0900000000")) finish(); else go(s.equals("1234") ? "done" : "pay"); break;
            case "done": go("charge"); break;
            case "charge": go("menu"); break;
            case "airtime": go(s.equals("3") ? "menu" : "topup"); break;
            default: go("end");
        }
    }
}
