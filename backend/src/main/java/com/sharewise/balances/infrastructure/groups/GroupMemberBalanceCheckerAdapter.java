package com.sharewise.balances.infrastructure.groups;

import com.sharewise.balances.application.BalanceService;
import com.sharewise.groups.application.MemberBalanceChecker;
import com.sharewise.shared.GroupId;
import com.sharewise.shared.MemberId;
import org.springframework.stereotype.Component;

/**
 * Adapter that lets the Groups module enforce its open-balance removal rule
 * using the balance information owned by the Balances module.
 */
@Component
public class GroupMemberBalanceCheckerAdapter implements MemberBalanceChecker {

    private final BalanceService balances;

    public GroupMemberBalanceCheckerAdapter(BalanceService balances) {
        this.balances = balances;
    }

    @Override
    public boolean hasOpenBalance(GroupId groupId, MemberId memberId) {
        return !balances.isBalanceZero(groupId.value(), memberId.value());
    }
}
