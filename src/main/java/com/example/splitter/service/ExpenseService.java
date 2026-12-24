package com.example.splitter.service;

import com.example.splitter.dto.Money;
import com.example.splitter.model.*;
import com.example.splitter.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class ExpenseService {

    private final ExpenseGroupRepository groupRepo;
    private final MemberRepository memberRepo;
    private final ExpenseRepository expenseRepo;

    public ExpenseService(ExpenseGroupRepository groupRepo,
                          MemberRepository memberRepo,
                          ExpenseRepository expenseRepo) {
        this.groupRepo = groupRepo;
        this.memberRepo = memberRepo;
        this.expenseRepo = expenseRepo;
    }

    @Transactional
    public void addExpense(Long groupId, String description, long amountPaise, Long paidById,
                           String splitType, List<Long> participantIds, Map<Long, String> values) {
        if (amountPaise <= 0) {
            throw new IllegalArgumentException("Amount must be more than zero");
        }
        ExpenseGroup group = groupRepo.findById(groupId).orElseThrow();
        Member payer = memberRepo.findById(paidById).orElseThrow();
        if (!payer.getGroup().getId().equals(groupId)) {
            throw new IllegalArgumentException("Payer is not in this group");
        }

        // memberId -> share in paise; the shares always add up to amountPaise
        Map<Long, Long> shares = switch (splitType) {
            case "EXACT" -> exactShares(amountPaise, values);
            case "PERCENT" -> percentShares(amountPaise, values);
            default -> equalShares(amountPaise, participantIds);
        };

        List<Member> members = memberRepo.findAllById(shares.keySet());
        if (members.size() != shares.size()) {
            throw new IllegalArgumentException("Unknown member selected");
        }

        Expense expense = new Expense();
        expense.setDescription(description.trim());
        expense.setAmountPaise(amountPaise);
        expense.setPaidBy(payer);
        expense.setGroup(group);

        for (Member m : members) {
            if (!m.getGroup().getId().equals(groupId)) {
                throw new IllegalArgumentException("Member is not in this group");
            }
            ExpenseSplit split = new ExpenseSplit();
            split.setExpense(expense);
            split.setMember(m);
            split.setSharePaise(shares.get(m.getId()));
            expense.getSplits().add(split);
        }
        expenseRepo.save(expense);
    }

    private Map<Long, Long> equalShares(long amountPaise, List<Long> participantIds) {
        if (participantIds == null || participantIds.isEmpty()) {
            throw new IllegalArgumentException("Pick at least one person to split between");
        }
        List<Long> ids = participantIds.stream().distinct().toList();
        int n = ids.size();
        long base = amountPaise / n;
        long remainder = amountPaise % n;
        Map<Long, Long> shares = new LinkedHashMap<>();
        for (int i = 0; i < n; i++) {
            shares.put(ids.get(i), base + (i < remainder ? 1 : 0));
        }
        return shares;
    }

    private Map<Long, Long> exactShares(long amountPaise, Map<Long, String> values) {
        Map<Long, Long> shares = new LinkedHashMap<>();
        long total = 0;
        for (Map.Entry<Long, String> e : values.entrySet()) {
            long paise = new BigDecimal(e.getValue())
                    .movePointRight(2).setScale(0, RoundingMode.HALF_UP).longValueExact();
            if (paise < 0) {
                throw new IllegalArgumentException("Amounts cannot be negative");
            }
            if (paise > 0) {
                shares.put(e.getKey(), paise);
                total += paise;
            }
        }
        if (shares.isEmpty()) {
            throw new IllegalArgumentException("Enter an amount for at least one person");
        }
        if (total != amountPaise) {
            throw new IllegalArgumentException("The shares add up to " + Money.format(total)
                    + " but the expense is " + Money.format(amountPaise));
        }
        return shares;
    }

    private Map<Long, Long> percentShares(long amountPaise, Map<Long, String> values) {
        Map<Long, BigDecimal> percents = new LinkedHashMap<>();
        BigDecimal totalPercent = BigDecimal.ZERO;
        for (Map.Entry<Long, String> e : values.entrySet()) {
            BigDecimal p = new BigDecimal(e.getValue());
            if (p.signum() < 0) {
                throw new IllegalArgumentException("Percentages cannot be negative");
            }
            if (p.signum() > 0) {
                percents.put(e.getKey(), p);
                totalPercent = totalPercent.add(p);
            }
        }
        if (percents.isEmpty()) {
            throw new IllegalArgumentException("Enter a percentage for at least one person");
        }
        if (totalPercent.compareTo(new BigDecimal("100")) != 0) {
            throw new IllegalArgumentException("The percentages add up to "
                    + totalPercent.stripTrailingZeros().toPlainString() + "% but must be 100%");
        }

        // Round every share down, then give the leftover paise out one each
        Map<Long, Long> shares = new LinkedHashMap<>();
        long assigned = 0;
        for (Map.Entry<Long, BigDecimal> e : percents.entrySet()) {
            long share = BigDecimal.valueOf(amountPaise).multiply(e.getValue())
                    .divide(BigDecimal.valueOf(100), 0, RoundingMode.DOWN).longValueExact();
            shares.put(e.getKey(), share);
            assigned += share;
        }
        long left = amountPaise - assigned;
        for (Long id : new ArrayList<>(shares.keySet())) {
            if (left == 0) break;
            shares.merge(id, 1L, Long::sum);
            left--;
        }
        return shares;
    }

    @Transactional
    public void deleteExpense(Long groupId, Long expenseId) {
        Expense expense = expenseRepo.findById(expenseId).orElseThrow();
        if (!expense.getGroup().getId().equals(groupId)) {
            throw new IllegalArgumentException("Expense is not in this group");
        }
        expenseRepo.delete(expense); // its splits are deleted too (cascade)
    }

    // net > 0 means the person is owed money, net < 0 means they owe money
    @Transactional(readOnly = true)
    public Map<Long, Long> netBalances(ExpenseGroup group) {
        Map<Long, Long> net = new LinkedHashMap<>();
        for (Member m : group.getMembers()) {
            net.put(m.getId(), 0L);
        }
        for (Expense e : expenseRepo.findByGroupIdOrderByDateDescIdDesc(group.getId())) {
            net.merge(e.getPaidBy().getId(), e.getAmountPaise(), Long::sum);
            for (ExpenseSplit s : e.getSplits()) {
                net.merge(s.getMember().getId(), -s.getSharePaise(), Long::sum);
            }
        }
        return net;
    }
}