package org.example;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

public class AccountTest {
    @Test
    void newAccountHasZeroBalance() {
        Account account = new Account("acc-1");

        assertEquals(BigDecimal.ZERO, account.getBalance());
    }

    @Test
    void withdrawReducesBalance() {
        Account account = new Account("acc-1");
        account.deposit(new BigDecimal("100"));

        account.withdraw(new BigDecimal("30"));

        assertEquals(new BigDecimal("70"), account.getBalance());
    }

    @Test
    void withdrawThrowsWhenBalanceIsInsufficient() {
        Account account = new Account("acc-1");
        account.deposit(new BigDecimal("10"));

        assertThrows(IllegalArgumentException.class, () -> account.withdraw(new BigDecimal("10.01")));
    }

    @Test
    void withdrawThrowsWhenAmountIsNotPositive() {
        Account account = new Account("acc-1");
        account.deposit(new BigDecimal("100"));

        assertThrows(IllegalArgumentException.class, () -> account.withdraw(BigDecimal.ZERO));
        assertThrows(IllegalArgumentException.class, () -> account.withdraw(new BigDecimal("-1")));
    }

    @Test
    void depositIncreasesBalance() {
        Account account = new Account("acc-1");

        account.deposit(new BigDecimal("50"));

        assertEquals(new BigDecimal("50"), account.getBalance());
    }

    @Test
    void depositThrowsWhenAmountIsNotPositive() {
        Account account = new Account("acc-1");

        assertThrows(IllegalArgumentException.class, () -> account.deposit(BigDecimal.ZERO));
        assertThrows(IllegalArgumentException.class, () -> account.deposit(new BigDecimal("-1")));
    }

    @Test
    void subsequentDepositsAndWithdrawalsAccumulate() {
        Account account = new Account("acc-1");

        account.deposit(new BigDecimal("100"));
        account.deposit(new BigDecimal("25"));
        account.withdraw(new BigDecimal("30"));
        account.withdraw(new BigDecimal("5"));

        assertEquals(new BigDecimal("90"), account.getBalance());
    }
}
