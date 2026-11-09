package com.sharewise.groups.domain.event;

import com.sharewise.shared.GroupId;
import com.sharewise.shared.MemberId;

/** Published when a member is removed from a group. Consumed by the expenses module. */
public record MemberLeft(GroupId groupId, MemberId memberId) {
}
