package com.example.splitter.controller;

import com.example.splitter.service.ExpenseService;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Controller
public class ExpenseController {

    private final ExpenseService expenseService;

    public ExpenseController(ExpenseService expenseService) {
        this.expenseService = expenseService;
    }

    @PostMapping("/groups/{id}/expenses")
    public String addExpense(@PathVariable Long id,
                             @RequestParam String description,
                             @RequestParam BigDecimal amount,
                             @RequestParam Long paidBy,
                             @RequestParam(defaultValue = "EQUAL") String splitType,
                             @RequestParam(required = false) List<Long> participants,
                             @RequestParam Map<String, String> params) {
        try {
            long paise = amount.movePointRight(2).setScale(0, RoundingMode.HALF_UP).longValueExact();

            // collect the per-person boxes: share_<memberId> = value
            Map<Long, String> values = new LinkedHashMap<>();
            params.forEach((key, value) -> {
                if (key.startsWith("share_") && value != null && !value.isBlank()) {
                    values.put(Long.parseLong(key.substring(6)), value.trim());
                }
            });

            expenseService.addExpense(id, description, paise, paidBy, splitType, participants, values);
        } catch (IllegalArgumentException | ArithmeticException e) {
            String message = e instanceof NumberFormatException ? "Please enter valid numbers" : e.getMessage();
            return "redirect:/groups/" + id + "?error="
                    + URLEncoder.encode(message, StandardCharsets.UTF_8);
        }
        return "redirect:/groups/" + id;
    }

    @PostMapping("/groups/{groupId}/expenses/{expenseId}/delete")
    public String deleteExpense(@PathVariable Long groupId,
                                @PathVariable Long expenseId) {
        expenseService.deleteExpense(groupId, expenseId);
        return "redirect:/groups/" + groupId;
    }
}