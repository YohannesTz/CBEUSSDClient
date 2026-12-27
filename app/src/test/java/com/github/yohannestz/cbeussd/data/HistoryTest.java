package com.github.yohannestz.cbeussd.data;

import static org.junit.Assert.assertEquals;

import com.github.yohannestz.cbeussd.bank.Result;

import org.json.JSONException;
import org.json.JSONObject;
import org.junit.Test;

public class HistoryTest {
    @Test
    public void keepsEverything() throws JSONException {
        Result r = new Result(Result.Kind.SENT);
        r.service = "cbe";
        r.number = "0911000000";
        r.time = 1234567890123L;
        r.name = "Sara \"M\"";
        r.amount = "1500";
        r.reference = "FT26361ABC2D";
        r.transactions.add(new String[]{"-5.0", "27/12"});
        String saved = History.write(r).toString();
        assertEquals(saved, History.write(History.read(new JSONObject(saved))).toString());
        assertEquals(r.time, History.read(new JSONObject(saved)).time);
    }
}
