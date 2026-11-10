package com.sharewise.groups.domain.event;

import com.sharewise.shared.GroupId;
import com.sharewise.shared.MemberId;

/** Published when a person joins a group. Consumed by the expenses and balances modules. */
public record MemberJoined(GroupId groupId, MemberId memberId, String displayName) {
}
