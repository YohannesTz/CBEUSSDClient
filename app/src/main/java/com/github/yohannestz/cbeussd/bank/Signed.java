package com.github.yohannestz.cbeussd.bank;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.KeyFactory;
import java.security.PublicKey;
import java.security.Signature;
import java.security.spec.X509EncodedKeySpec;
import java.util.Base64;

/**
 * Opens a published file: {"signature":"...","scheme":{...}}. The signature covers the exact text of what is inside.
 * The matching private key is on the developer's computer, so nobody who gets into the web host can change what this app answers.
 */
public final class Signed {
    private static final String KEY = "MFkwEwYHKoZIzj0CAQYIKoZIzj0DAQcDQgAE1+I/Dxhi19EaKE64ICvkrZLeXJnKb7saha7m76LAaz9HriG1joAh1p3Zmd9HMXarQBbim+UpgpLK0tNA3GrwOw==";
    private static final String START = "{\"signature\":\"", MIDDLE = "\",\"scheme\":";

    /** @return the JSON inside, or null if it was not signed by us */
    public static String open(String file) { return open(file, KEY); }

    static String open(String file, String key) {
        file = file.trim();
        int middle = file.indexOf(MIDDLE);
        if (!file.startsWith(START) || middle < 0 || !file.endsWith("}")) return null;
        String scheme = file.substring(middle + MIDDLE.length(), file.length() - 1);
        try {
            PublicKey k = KeyFactory.getInstance("EC").generatePublic(new X509EncodedKeySpec(Base64.getDecoder().decode(key)));
            Signature s = Signature.getInstance("SHA256withECDSA");
            s.initVerify(k);
            s.update(scheme.getBytes(StandardCharsets.UTF_8));
            return s.verify(Base64.getDecoder().decode(file.substring(START.length(), middle))) ? scheme : null;
        } catch (GeneralSecurityException | IllegalArgumentException e) {
            return null;
        }
    }

    private Signed() {}
}
