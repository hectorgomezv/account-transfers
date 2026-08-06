package org.example;

import java.math.BigDecimal;
import java.util.concurrent.locks.ReentrantLock;

public class Account {
    private final String id;
    private BigDecimal balance;
    final ReentrantLock lock = new ReentrantLock();

    public Account(String id) {
        this.id = id;
        this.balance = BigDecimal.ZERO;
    }

    public String getId() {
        return id;
    }

    public BigDecimal getBalance() {
        return balance;
    }

    public void withdraw(BigDecimal amount) {
        this.checkPositiveAmount(amount);
        if (balance.compareTo(amount) < 0) {
            throw new IllegalArgumentException("Insufficient funds");
        }
        this.balance = balance.subtract(amount);
    }

    public void deposit(BigDecimal amount) {
        this.checkPositiveAmount(amount);
        this.balance = balance.add(amount);
    }

    private void checkPositiveAmount(BigDecimal amount) {
        if (amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Amount must be positive");
        }
    }
}
