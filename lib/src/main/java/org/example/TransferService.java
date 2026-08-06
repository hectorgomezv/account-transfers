package org.example;

import java.math.BigDecimal;
import java.util.HashMap;

public class TransferService {

    final HashMap<String, Account> accounts = new HashMap<>();

    public void transfer(String fromAccountId, String toAccountId, BigDecimal amount) {
        Account from = accounts.get(fromAccountId);
        Account to = accounts.get(toAccountId);

        if (from == null || to == null) {
            throw new IllegalArgumentException("Account not found");
        }

        // always lock in id order so opposing transfers cannot deadlock
        Account first = fromAccountId.compareTo(toAccountId) < 0 ? from : to;
        Account second = first == from ? to : from;

        first.lock.lock();
        second.lock.lock();
        try {
            from.withdraw(amount);
            to.deposit(amount);
        } finally {
            second.lock.unlock();
            first.lock.unlock();
        }
    }
}
