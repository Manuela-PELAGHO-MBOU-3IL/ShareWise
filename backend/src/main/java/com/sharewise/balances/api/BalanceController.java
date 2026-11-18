package com.sharewise.balances.api;
import com.sharewise.balances.application.BalanceService;
import com.sharewise.balances.domain.DebtSimplifier;
import com.sharewise.groups.application.GroupService;
import com.sharewise.identity.application.CurrentAccount;
import com.sharewise.shared.GroupId;
import org.springframework.web.bind.annotation.*;
import java.math.BigDecimal;
import java.util.*;

// Balances are only shown to the members of the group (checked through the groups module).
@RestController
@RequestMapping("/groups/{groupId}")
public class BalanceController {
    private final BalanceService service;
    private final GroupService groups;
    public BalanceController(BalanceService service, GroupService groups){this.service=service;this.groups=groups;}
    @GetMapping("/balances") public Map<String,BigDecimal> balances(@RequestAttribute(CurrentAccount.REQUEST_ATTRIBUTE) CurrentAccount me, @PathVariable String groupId){
        groups.memberIdOf(GroupId.of(groupId), me.accountId());
        return service.getBalances(groupId);
    }
    @GetMapping("/transfers") public List<DebtSimplifier.Transfer> transfers(@RequestAttribute(CurrentAccount.REQUEST_ATTRIBUTE) CurrentAccount me, @PathVariable String groupId){
        groups.memberIdOf(GroupId.of(groupId), me.accountId());
        return service.getTransfers(groupId);
    }
}
