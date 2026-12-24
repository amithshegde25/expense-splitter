package com.example.splitter.controller;

import com.example.splitter.dto.BalanceRow;
import com.example.splitter.model.ExpenseGroup;
import com.example.splitter.model.Member;
import com.example.splitter.repository.ExpenseGroupRepository;
import com.example.splitter.repository.ExpenseRepository;
import com.example.splitter.repository.MemberRepository;
import com.example.splitter.service.ExpenseService;
import com.example.splitter.service.SettlementService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Controller
public class GroupController {

    private final ExpenseGroupRepository groupRepo;
    private final MemberRepository memberRepo;
    private final ExpenseRepository expenseRepo;
    private final ExpenseService expenseService;
    private final SettlementService settlementService;

    public GroupController(ExpenseGroupRepository groupRepo,
                           MemberRepository memberRepo,
                           ExpenseRepository expenseRepo,
                           ExpenseService expenseService,
                           SettlementService settlementService) {
        this.groupRepo = groupRepo;
        this.memberRepo = memberRepo;
        this.expenseRepo = expenseRepo;
        this.expenseService = expenseService;
        this.settlementService = settlementService;
    }

    @GetMapping("/")
    public String index(Model model) {
        model.addAttribute("groups", groupRepo.findAll());
        return "index";
    }

    @PostMapping("/groups")
    public String createGroup(@RequestParam String name) {
        ExpenseGroup g = new ExpenseGroup();
        g.setName(name.trim());
        groupRepo.save(g);
        return "redirect:/groups/" + g.getId();
    }

    @GetMapping("/groups/{id}")
        public String viewGroup(@PathVariable Long id,
                            @RequestParam(required = false) String error,
                            Model model) {
        ExpenseGroup group = groupRepo.findById(id).orElseThrow();

        Map<Long, Long> net = expenseService.netBalances(group);
        Map<Long, String> names = new HashMap<>();
        for (Member m : group.getMembers()) {
            names.put(m.getId(), m.getName());
        }
        List<BalanceRow> balances = group.getMembers().stream()
                .map(m -> new BalanceRow(m.getName(), net.get(m.getId())))
                .toList();

        model.addAttribute("group", group);
        model.addAttribute("balances", balances);
        model.addAttribute("settlements", settlementService.settle(net, names));
        model.addAttribute("expenses", expenseRepo.findByGroupIdOrderByDateDescIdDesc(id));
        model.addAttribute("error", error);
        return "group";
    }

    @PostMapping("/groups/{id}/members")
    public String addMember(@PathVariable Long id, @RequestParam String name) {
        ExpenseGroup g = groupRepo.findById(id).orElseThrow();
        Member m = new Member();
        m.setName(name.trim());
        m.setGroup(g);
        memberRepo.save(m);
        return "redirect:/groups/" + id;
    }
}