package com.example.splitter.service;

import com.example.splitter.dto.Settlement;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SettlementServiceTest {

    private final SettlementService service = new SettlementService();

    private Map<Long, String> names(int n) {
        Map<Long, String> names = new HashMap<>();
        for (long i = 1; i <= n; i++) {
            names.put(i, "P" + i);
        }
        return names;
    }

    // Applies every payment and checks that everybody ends at exactly zero
    private void assertEveryoneSettled(Map<Long, Long> net, Map<Long, String> names,
                                       List<Settlement> result) {
        Map<String, Long> balance = new HashMap<>();
        net.forEach((id, bal) -> balance.put(names.get(id), bal));

        for (Settlement s : result) {
            assertTrue(s.getAmountPaise() > 0, "payments must be positive");
            balance.merge(s.getFrom(), s.getAmountPaise(), Long::sum); // payer owes less
            balance.merge(s.getTo(), -s.getAmountPaise(), Long::sum);  // receiver is owed less
        }
        balance.forEach((name, bal) -> assertEquals(0L, bal, name + " is not settled"));
    }

    @Test
    void oneCreditorTwoDebtors() {
        Map<Long, Long> net = new LinkedHashMap<>();
        net.put(1L, 60000L);   // paid 900, share 300
        net.put(2L, -30000L);
        net.put(3L, -30000L);

        List<Settlement> result = service.settle(net, names(3));

        assertEquals(2, result.size());
        assertEveryoneSettled(net, names(3), result);
    }

    @Test
    void everyoneAlreadySettled() {
        Map<Long, Long> net = new LinkedHashMap<>();
        net.put(1L, 0L);
        net.put(2L, 0L);

        assertTrue(service.settle(net, names(2)).isEmpty());
    }

    @Test
    void twoPeopleOneDebt() {
        Map<Long, Long> net = new LinkedHashMap<>();
        net.put(1L, 5050L);
        net.put(2L, -5050L);

        List<Settlement> result = service.settle(net, names(2));

        assertEquals(1, result.size());
        assertEquals("P2", result.get(0).getFrom());
        assertEquals("P1", result.get(0).getTo());
        assertEquals(5050L, result.get(0).getAmountPaise());
    }

    @Test
    void paiseRemaindersStillBalance() {
        // 100.00 split three ways: shares 3334, 3333, 3333. Rahul (id 2) paid.
        Map<Long, Long> net = new LinkedHashMap<>();
        net.put(1L, -3334L);
        net.put(2L, 10000L - 3333L);
        net.put(3L, -3333L);

        List<Settlement> result = service.settle(net, names(3));

        assertEveryoneSettled(net, names(3), result);
    }

    @Test
    void manyPeopleNeverNeedMoreThanNMinusOnePayments() {
        Random random = new Random(42);
        for (int round = 0; round < 200; round++) {
            int n = 2 + random.nextInt(9); // 2 to 10 people
            Map<Long, Long> net = new LinkedHashMap<>();
            long sum = 0;
            for (long id = 1; id < n; id++) {
                long bal = random.nextInt(200001) - 100000;
                net.put(id, bal);
                sum += bal;
            }
            net.put((long) n, -sum); // all balances add up to zero

            List<Settlement> result = service.settle(net, names(n));

            assertTrue(result.size() <= n - 1, "too many payments for n=" + n);
            assertEveryoneSettled(net, names(n), result);
        }
    }
}
