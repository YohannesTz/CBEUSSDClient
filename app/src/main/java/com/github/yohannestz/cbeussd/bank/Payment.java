package com.github.yohannestz.cbeussd.bank;

import java.math.BigDecimal;

/** What the bank says it is about to do. Shown before the PIN is asked for. */
public final class Payment {
    public final String name, account;
    public final BigDecimal amount;

    Payment(String name, String account, BigDecimal amount) {
        this.name = name;
        this.account = account;
        this.amount = amount;
    }
}
