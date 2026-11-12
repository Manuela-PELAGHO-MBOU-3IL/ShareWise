package com.sharewise.expenses.application.port.out;

import com.sharewise.shared.GroupId;
import com.sharewise.shared.MemberId;

import java.util.Currency;
import java.util.Optional;

/**
 * Output port: what the expenses module needs to know about groups.
 * Implemented by a local copy of the members, kept up to date by the groups events
 * (GroupCreated, MemberJoined, MemberLeft), so no direct call to the groups module is needed.
 */
public interface GroupMembershipQuery {

    /** The currency of the group, or empty if the group is unknown. */
    Optional<Currency> groupCurrency(GroupId groupId);

    /** True if the person is currently a member of the group (not if they left). */
    boolean isMember(GroupId groupId, MemberId memberId);
}
