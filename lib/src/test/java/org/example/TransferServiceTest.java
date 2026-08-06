package org.example;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;

public class TransferServiceTest {
    @Test
    void transferThrowsWhenAccountDoesNotExist() {
        TransferService service = new TransferService();
        service.accounts.put("acc-1", new Account("acc-1"));

        assertThrows(IllegalArgumentException.class,
                () -> service.transfer("acc-1", "missing", new BigDecimal("10")));
        assertThrows(IllegalArgumentException.class,
                () -> service.transfer("missing", "acc-1", new BigDecimal("10")));
    }

    @Test
    void transferMovesFundsBetweenAccounts() {
        TransferService service = new TransferService();
        Account a = new Account("acc-1");
        Account b = new Account("acc-2");
        a.deposit(new BigDecimal("100"));
        b.deposit(new BigDecimal("20"));
        service.accounts.put("acc-1", a);
        service.accounts.put("acc-2", b);

        service.transfer("acc-1", "acc-2", new BigDecimal("30"));

        assertEquals(new BigDecimal("70"), a.getBalance());
        assertEquals(new BigDecimal("50"), b.getBalance());
    }

    @Test
    void transferToSelfIsANoOp() {
        TransferService service = new TransferService();
        Account account = new Account("acc-1");
        account.deposit(new BigDecimal("100"));
        service.accounts.put("acc-1", account);

        service.transfer("acc-1", "acc-1", new BigDecimal("30"));

        assertEquals(new BigDecimal("100"), account.getBalance());
    }

    @Test
    void concurrentTransfersKeepTotalBalanceConsistent() throws Exception {
        TransferService service = new TransferService();
        Account a = new Account("acc-1");
        Account b = new Account("acc-2");
        a.deposit(new BigDecimal("1000"));
        b.deposit(new BigDecimal("1000"));
        service.accounts.put("acc-1", a);
        service.accounts.put("acc-2", b);

        int threads = 8;
        int transfersPerThread = 200;
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        CountDownLatch start = new CountDownLatch(1);
        CountDownLatch done = new CountDownLatch(threads);

        for (int i = 0; i < threads; i++) {
            boolean forward = i % 2 == 0;
            pool.submit(() -> {
                try {
                    start.await();
                    for (int j = 0; j < transfersPerThread; j++) {
                        if (forward) {
                            service.transfer("acc-1", "acc-2", new BigDecimal("1"));
                        } else {
                            service.transfer("acc-2", "acc-1", new BigDecimal("1"));
                        }
                    }
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                } finally {
                    done.countDown();
                }
            });
        }

        start.countDown();
        done.await(10, TimeUnit.SECONDS);
        pool.shutdownNow();

        assertEquals(new BigDecimal("2000"), a.getBalance().add(b.getBalance()));
    }

    @Test
    void opposingTransfersDoNotDeadlock() throws Exception {
        TransferService service = new TransferService();
        Account a = new Account("acc-1");
        Account b = new Account("acc-2");
        a.deposit(new BigDecimal("1000"));
        b.deposit(new BigDecimal("1000"));
        service.accounts.put("acc-1", a);
        service.accounts.put("acc-2", b);

        ExecutorService pool = Executors.newFixedThreadPool(2);
        CountDownLatch start = new CountDownLatch(1);
        CountDownLatch done = new CountDownLatch(2);

        pool.submit(() -> runTransfers(service, "acc-1", "acc-2", 500, start, done));
        pool.submit(() -> runTransfers(service, "acc-2", "acc-1", 500, start, done));

        start.countDown();
        boolean finished = done.await(10, TimeUnit.SECONDS);
        pool.shutdownNow();

        assertTrue(finished, "transfers did not complete: likely deadlock");
    }

    @Test
    void concurrentWithdrawalsNeverDriveBalanceNegative() throws Exception {
        TransferService service = new TransferService();
        Account a = new Account("acc-1");
        Account b = new Account("acc-2");
        a.deposit(new BigDecimal("100"));
        service.accounts.put("acc-1", a);
        service.accounts.put("acc-2", b);

        int threads = 8;
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        CountDownLatch start = new CountDownLatch(1);
        CountDownLatch done = new CountDownLatch(threads);

        for (int i = 0; i < threads; i++) {
            // 8 x 50 attempts of 1 against a balance of 100: most must fail
            pool.submit(() -> runTransfers(service, "acc-1", "acc-2", 50, start, done));
        }

        start.countDown();
        done.await(10, TimeUnit.SECONDS);
        pool.shutdownNow();

        assertTrue(a.getBalance().signum() >= 0, "balance went negative: " + a.getBalance());
        assertEquals(new BigDecimal("100"), a.getBalance().add(b.getBalance()));
    }

    private void runTransfers(TransferService service, String from, String to, int count,
            CountDownLatch start, CountDownLatch done) {
        try {
            start.await();
            for (int i = 0; i < count; i++) {
                try {
                    service.transfer(from, to, new BigDecimal("1"));
                } catch (IllegalArgumentException expected) {
                    // insufficient funds is a valid outcome under contention
                }
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } finally {
            done.countDown();
        }
    }
}
