package com.sharewise.balances.application;

import com.sharewise.balances.domain.DebtSimplifier;
import com.sharewise.balances.infrastructure.persistence.MemberBalanceRepository;
import org.springframework.stereotype.Service;
import java.math.BigDecimal;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class BalanceService {
    private final MemberBalanceRepository balances;
    public BalanceService(MemberBalanceRepository balances){this.balances=balances;}
    public Map<String,BigDecimal> getBalances(String groupId){
        if(groupId==null || groupId.isBlank()) throw new IllegalArgumentException("Invalid group ID");
        return balances.findByGroupId(groupId).stream().collect(Collectors.toMap(e->e.getMemberId(), e->e.getAmount()));
    }
    public List<DebtSimplifier.Transfer> getTransfers(String groupId){return DebtSimplifier.simplify(getBalances(groupId));}
    public boolean isBalanceZero(String groupId,String memberId){return getBalances(groupId).getOrDefault(memberId,BigDecimal.ZERO).compareTo(BigDecimal.ZERO)==0;}
}
