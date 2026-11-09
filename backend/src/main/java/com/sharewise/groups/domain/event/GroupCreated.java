package com.sharewise.groups.domain.event;

import com.sharewise.shared.GroupId;

/** Published when a group is created. */
public record GroupCreated(GroupId groupId, String name, String currency) {
}
