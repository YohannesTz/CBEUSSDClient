package com.github.yohannestz.cbeussd.ussd;

import android.Manifest;
import android.annotation.SuppressLint;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Bundle;
import android.telecom.PhoneAccountHandle;
import android.telecom.TelecomManager;
import android.telephony.SubscriptionInfo;
import android.telephony.SubscriptionManager;

import com.github.yohannestz.cbeussd.data.Prefs;

import java.util.ArrayList;
import java.util.List;

@SuppressLint("MissingPermission")
public final class Dialer {
    public static final class Sim {
        public final String id, name;
        Sim(String id, String name) { this.id = id; this.name = name; }
    }

    public static boolean allowed(Context c) {
        return c.checkSelfPermission(Manifest.permission.CALL_PHONE) == PackageManager.PERMISSION_GRANTED
                && c.checkSelfPermission(Manifest.permission.READ_PHONE_STATE) == PackageManager.PERMISSION_GRANTED;
    }

    public static List<Sim> sims(Context c) {
        List<SubscriptionInfo> cards = c.getSystemService(SubscriptionManager.class).getActiveSubscriptionInfoList();
        List<Sim> r = new ArrayList<>();
        for (PhoneAccountHandle h : c.getSystemService(TelecomManager.class).getCallCapablePhoneAccounts()) {
            if (!h.getComponentName().getPackageName().equals("com.android.phone")) continue;
            String name = "SIM " + (r.size() + 1);
            // The phone app names its accounts after the subscription, or after the card's serial on older versions.
            if (cards != null) for (SubscriptionInfo i : cards) {
                if (h.getId().equals(String.valueOf(i.getSubscriptionId())) || h.getId().equals(i.getIccId())) name = "SIM " + (i.getSimSlotIndex() + 1) + " · " + i.getDisplayName();
            }
            r.add(new Sim(h.getId(), name));
        }
        return r;
    }

    /** With two SIM cards the phone would otherwise ask, under our own screen where nobody can see it. */
    public static boolean needsSim(Context c) {
        List<Sim> sims = sims(c);
        if (sims.size() < 2) return false;
        for (Sim s : sims) if (s.id.equals(Prefs.text("sim"))) return false;
        return true;
    }

    static void dial(Context c, String code) {
        if (debug(c) && Prefs.bool("fake")) {
            c.startActivity(new Intent().setClassName("com.github.yohannestz.fakebank", "com.github.yohannestz.fakebank.UssdActivity").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            return;
        }
        TelecomManager t = c.getSystemService(TelecomManager.class);
        Bundle b = new Bundle();
        for (PhoneAccountHandle h : t.getCallCapablePhoneAccounts()) {
            if (h.getId().equals(Prefs.text("sim"))) b.putParcelable(TelecomManager.EXTRA_PHONE_ACCOUNT_HANDLE, h);
        }
        t.placeCall(Uri.fromParts("tel", code, null), b);
    }

    public static boolean debug(Context c) { return (c.getApplicationInfo().flags & ApplicationInfo.FLAG_DEBUGGABLE) != 0; }

    private Dialer() {}
}
