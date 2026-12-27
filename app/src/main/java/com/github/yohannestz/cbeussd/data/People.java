package com.github.yohannestz.cbeussd.data;

import org.json.JSONArray;
import org.json.JSONException;

import java.util.ArrayList;
import java.util.List;

/** People money was sent to with one service, latest first. Saved on this phone only. */
public final class People {
    public static final class Person {
        /** As the bank spells it. */
        public final String name;
        /** Account or phone number. */
        public final String number;
        Person(String name, String number) { this.name = name; this.number = number; }
    }

    public static List<Person> all(String service) {
        List<Person> r = new ArrayList<>();
        try {
            JSONArray a = new JSONArray(Prefs.text("people." + service).isEmpty() ? "[]" : Prefs.text("people." + service));
            for (int i = 0; i + 1 < a.length(); i += 2) r.add(new Person(a.getString(i), a.getString(i + 1)));
        } catch (JSONException e) {
            return new ArrayList<>();
        }
        return r;
    }

    public static void used(String service, String name, String number) {
        List<Person> l = all(service);
        l.removeIf(p -> p.number.equals(number));
        l.add(0, new Person(name, number));
        save(service, l);
    }

    public static void remove(String service, String number) {
        List<Person> l = all(service);
        l.removeIf(p -> p.number.equals(number));
        save(service, l);
    }

    private static void save(String service, List<Person> l) {
        JSONArray a = new JSONArray();
        for (Person p : l) a.put(p.name).put(p.number);
        Prefs.put("people." + service, a.toString());
    }

    private People() {}
}
