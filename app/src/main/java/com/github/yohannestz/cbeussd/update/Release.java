package com.github.yohannestz.cbeussd.update;

import com.github.yohannestz.cbeussd.bank.Signed;

import org.json.JSONException;
import org.json.JSONObject;

/** The newest published version, from the signed app.json that tools/release.sh writes. */
public final class Release {
    public final int code;
    public final String version, notes, notesAm, url, sha256;
    public final long size;

    Release(String json) throws JSONException {
        JSONObject o = new JSONObject(json);
        code = o.getInt("code");
        version = o.getString("version");
        url = o.getString("url");
        sha256 = o.getString("sha256");
        size = o.getLong("size");
        notes = o.getJSONObject("notes").getString("en");
        notesAm = o.getJSONObject("notes").getString("am");
    }

    /** @return null if the file is not ours or can't be read */
    static Release open(String file) {
        String json = Signed.open(file);
        try {
            return json == null ? null : new Release(json);
        } catch (JSONException e) {
            return null;
        }
    }
}
