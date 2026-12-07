package com.sharewise.notification.application.port.out;

import com.sharewise.notification.domain.ActivityRecord;

/**
 * Outgoing port: one way of delivering an activity record (standard output, in-memory history,
 * later e-mail, push...). Adding a channel = adding a bean that implements this interface.
 */
public interface ActivityChannel {

    void send(ActivityRecord record);
}
