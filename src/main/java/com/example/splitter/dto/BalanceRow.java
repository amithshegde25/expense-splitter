package com.example.splitter.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class BalanceRow {
    private String name;
    private long netPaise;

    public String getText() {
        if (netPaise > 0) return "gets back " + Money.format(netPaise);
        if (netPaise < 0) return "owes " + Money.format(netPaise);
        return "settled up";
    }
}