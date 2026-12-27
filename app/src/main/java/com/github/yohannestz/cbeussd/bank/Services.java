package com.github.yohannestz.cbeussd.bank;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Everything in one services.json. A file is taken whole or not at all. */
public final class Services {
    /** Raise this when a file needs something older apps don't understand. */
    private static final int FORMAT = 1;

    public final int version;
    public final List<Scheme> all = new ArrayList<>();

    public Services(String json) throws JSONException {
        try {
            JSONObject o = new JSONObject(json);
            if (o.getInt("format") > FORMAT) throw new JSONException("Needs a newer app");
            version = o.getInt("version");
            JSONArray a = o.getJSONArray("services");
            Set<String> ids = new HashSet<>();
            for (int i = 0; i < a.length(); i++) {
                Scheme s = new Scheme(a.getJSONObject(i));
                if (!ids.add(s.id)) throw new JSONException("Twice: " + s.id);
                all.add(s);
            }
            if (all.isEmpty()) throw new JSONException("No services");
        } catch (IllegalArgumentException e) { // Bad patterns
            throw new JSONException(e.getMessage());
        }
    }

    /** The service with this id, or the first one. */
    public Scheme get(String id) {
        for (Scheme s : all) if (s.id.equals(id)) return s;
        return all.get(0);
    }
}
