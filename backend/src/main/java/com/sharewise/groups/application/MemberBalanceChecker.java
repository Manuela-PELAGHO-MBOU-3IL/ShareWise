package com.sharewise.groups.application;

import com.sharewise.shared.GroupId;
import com.sharewise.shared.MemberId;

/**
 * Port (hexagonal architecture): asks whether a member still owes or is owed money in a group.
 * The groups module only defines this interface; the balances module provides the implementation.
 * Until an implementation exists, GroupService assumes every balance is settled.
 */
public interface MemberBalanceChecker {

    boolean hasOpenBalance(GroupId groupId, MemberId memberId);
}
