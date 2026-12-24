package com.example.splitter.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class Settlement {
    private String from;
    private String to;
    private long amountPaise;

    public String getAmount() {
        return Money.format(amountPaise);
    }
}