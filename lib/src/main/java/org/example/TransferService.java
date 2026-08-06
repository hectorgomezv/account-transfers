package org.example;

import java.math.BigDecimal;

public class TransferService {
    public void transfer(Account from, Account to, BigDecimal amount) {
        if (from.getBalance().compareTo(amount) < 0) {
            throw new IllegalArgumentException("Insufficient funds");
        }
        from.withdraw(amount);
        to.deposit(amount);
    }
}
