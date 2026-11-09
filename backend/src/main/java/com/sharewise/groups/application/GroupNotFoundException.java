package com.sharewise.groups.application;

import com.sharewise.shared.GroupId;

public class GroupNotFoundException extends RuntimeException {

    public GroupNotFoundException(GroupId groupId) {
        super("Group not found: " + groupId.value());
    }
}
