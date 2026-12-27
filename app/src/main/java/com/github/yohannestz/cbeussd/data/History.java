package com.github.yohannestz.cbeussd.data;

import android.content.Context;
import android.util.AtomicFile;
import android.util.Log;

import com.github.yohannestz.cbeussd.bank.Result;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/** What was done with this app, newest first, and each service's own list from the last balance check. Kept on this phone only. */
public final class History {
    private static final int LIMIT = 500;
    private static AtomicFile file;
    private static List<Result> all;

    public static void init(Context c) { file = new AtomicFile(new File(c.getFilesDir(), "history.json")); }

    /** Payments, and at most one balance check per service. */
    public static List<Result> of(String service) {
        List<Result> l = new ArrayList<>();
        for (Result r : load()) if (r.service.equals(service)) l.add(r);
        return l;
    }

    public static boolean isEmpty() { return load().isEmpty(); }

    public static void add(Result r) {
        List<Result> l = load();
        if (r.kind == Result.Kind.BALANCE) l.removeIf(x -> x.kind == Result.Kind.BALANCE && x.service.equals(r.service));
        l.add(0, r);
        while (l.size() > LIMIT) l.remove(l.size() - 1);
        save();
    }

    public static void clear() {
        load().clear();
        save();
    }

    private static List<Result> load() {
        if (all != null) return all;
        all = new ArrayList<>();
        if (!file.getBaseFile().exists()) return all;
        try {
            JSONArray a = new JSONArray(new String(file.readFully(), StandardCharsets.UTF_8));
            for (int i = 0; i < a.length(); i++) all.add(read(a.getJSONObject(i)));
        } catch (IOException | JSONException | IllegalArgumentException e) {
            Log.w("History", "Can't read it: " + e.getClass().getSimpleName());
        }
        return all;
    }

    private static void save() {
        FileOutputStream out = null;
        try {
            JSONArray a = new JSONArray();
            for (Result r : all) a.put(write(r));
            out = file.startWrite();
            out.write(a.toString().getBytes(StandardCharsets.UTF_8));
            file.finishWrite(out);
        } catch (IOException | JSONException e) {
            if (out != null) file.failWrite(out);
            Log.w("History", "Can't save it: " + e.getClass().getSimpleName());
        }
    }

    static JSONObject write(Result r) throws JSONException {
        JSONArray t = new JSONArray();
        for (String[] x : r.transactions) t.put(x[0]).put(x[1]);
        return new JSONObject().put("kind", r.kind.name()).put("service", r.service).put("time", r.time).put("name", r.name).put("number", r.number)
                .put("account", r.account).put("amount", r.amount).put("total", r.total).put("reference", r.reference).put("message", r.message).put("list", t);
    }

    static Result read(JSONObject o) throws JSONException {
        Result r = new Result(Result.Kind.valueOf(o.getString("kind")));
        r.service = o.getString("service");
        r.time = o.getLong("time");
        r.name = o.getString("name");
        r.number = o.getString("number");
        r.account = o.getString("account");
        r.amount = o.getString("amount");
        r.total = o.getString("total");
        r.reference = o.getString("reference");
        r.message = o.getString("message");
        JSONArray t = o.getJSONArray("list");
        for (int i = 0; i + 1 < t.length(); i += 2) r.transactions.add(new String[]{t.getString(i), t.getString(i + 1)});
        return r;
    }

    private History() {}
}
