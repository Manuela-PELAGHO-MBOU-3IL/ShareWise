package com.sharewise.groups.domain.event;

import com.sharewise.shared.GroupId;
import com.sharewise.shared.MemberId;

/** Domain event: a member got a new display name in a group. */
public record MemberRenamed(GroupId groupId, MemberId memberId, String displayName) {
}
