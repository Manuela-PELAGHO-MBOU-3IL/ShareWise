package com.sharewise.notification.api;

import com.sharewise.groups.application.GroupService;
import com.sharewise.identity.application.CurrentAccount;
import com.sharewise.notification.application.ActivityQuery;
import com.sharewise.notification.domain.ActivityRecord;
import com.sharewise.shared.GroupId;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/** Recent activity of a group, for its members only (403 for anybody else). */
@RestController
@RequestMapping("/groups/{groupId}/activity")
public class ActivityController {

    private final ActivityQuery activity;
    private final GroupService groups;

    public ActivityController(ActivityQuery activity, GroupService groups) {
        this.activity = activity;
        this.groups = groups;
    }

    public record ActivityResponse(String timestamp, String event, Map<String, Object> details) {
        static ActivityResponse from(ActivityRecord r) {
            return new ActivityResponse(r.timestamp().toString(), r.event(), r.details());
        }
    }

    @GetMapping
    public List<ActivityResponse> recent(
            @RequestAttribute(CurrentAccount.REQUEST_ATTRIBUTE) CurrentAccount me,
            @PathVariable String groupId,
            @RequestParam(defaultValue = "50") int limit
    ) {
        // Throws NotAllowedException (-> 403) if the logged-in account is not a member of this group.
        groups.memberIdOf(GroupId.of(groupId), me.accountId());
        return activity.recent(groupId, limit).stream().map(ActivityResponse::from).toList();
    }
}
