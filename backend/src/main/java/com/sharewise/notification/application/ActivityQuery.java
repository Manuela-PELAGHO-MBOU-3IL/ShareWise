package com.sharewise.notification.application;

import com.sharewise.notification.domain.ActivityRecord;

import java.util.List;

/** Read side: the most recent activity of a group (newest first). */
public interface ActivityQuery {

    List<ActivityRecord> recent(String groupId, int limit);
}
