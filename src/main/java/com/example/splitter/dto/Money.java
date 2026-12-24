package com.example.splitter.dto;

public class Money {
    public static String format(long paise) {
        long abs = Math.abs(paise);
        return String.format("₹%d.%02d", abs / 100, abs % 100);
    }
}
