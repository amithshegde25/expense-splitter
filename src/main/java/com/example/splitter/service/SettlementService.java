package com.example.splitter.service;

import com.example.splitter.dto.Settlement;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;

@Service
public class SettlementService {

    public List<Settlement> settle(Map<Long, Long> net, Map<Long, String> names) {
        // each entry is {memberId, amount}; both heaps put the biggest amount first
        PriorityQueue<long[]> creditors = new PriorityQueue<>((a, b) -> Long.compare(b[1], a[1]));
        PriorityQueue<long[]> debtors = new PriorityQueue<>((a, b) -> Long.compare(b[1], a[1]));

        net.forEach((id, bal) -> {
            if (bal > 0) creditors.add(new long[]{id, bal});
            else if (bal < 0) debtors.add(new long[]{id, -bal});
        });

        List<Settlement> result = new ArrayList<>();
        while (!creditors.isEmpty() && !debtors.isEmpty()) {
            long[] c = creditors.poll();
            long[] d = debtors.poll();
            long pay = Math.min(c[1], d[1]);
            result.add(new Settlement(names.get(d[0]), names.get(c[0]), pay));
            c[1] -= pay;
            d[1] -= pay;
            if (c[1] > 0) creditors.add(c);
            if (d[1] > 0) debtors.add(d);
        }
        return result;
    }
}