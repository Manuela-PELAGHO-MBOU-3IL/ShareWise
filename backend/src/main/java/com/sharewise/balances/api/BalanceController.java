package com.sharewise.balances.api;
import com.sharewise.balances.application.BalanceService;
import com.sharewise.balances.domain.DebtSimplifier;
import org.springframework.web.bind.annotation.*;
import java.math.BigDecimal;
import java.util.*;
@RestController
@RequestMapping("/groups/{groupId}")
public class BalanceController {
    private final BalanceService service;
    public BalanceController(BalanceService service){this.service=service;}
    @GetMapping("/balances") public Map<String,BigDecimal> balances(@PathVariable String groupId){return service.getBalances(groupId);}
    @GetMapping("/transfers") public List<DebtSimplifier.Transfer> transfers(@PathVariable String groupId){return service.getTransfers(groupId);}
}
