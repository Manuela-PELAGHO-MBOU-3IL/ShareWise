package com.sharewise.balances.api;

import com.sharewise.balances.application.NotificationService;
import com.sharewise.balances.infrastructure.persistence.NotificationEntity;
import com.sharewise.groups.application.GroupService;
import com.sharewise.identity.application.CurrentAccount;
import com.sharewise.shared.GroupId;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;

/** Notifications of the logged-in member in a group (the member is taken from the session, never from the request). */
@RestController
@RequestMapping("/groups/{groupId}/notifications")
public class NotificationController {

    private final NotificationService service;
    private final GroupService groups;

    public NotificationController(NotificationService service, GroupService groups) {
        this.service = service;
        this.groups = groups;
    }

    public record NotificationResponse(String id, String type, String otherId, BigDecimal amount, String createdAt, boolean read) {
        static NotificationResponse from(NotificationEntity n) {
            return new NotificationResponse(n.getId(), n.getType().name(), n.getOtherId(), n.getAmount(),
                    n.getCreatedAt().toString(), n.isSeen());
        }
    }

    @GetMapping
    public List<NotificationResponse> list(
            @RequestAttribute(CurrentAccount.REQUEST_ATTRIBUTE) CurrentAccount me,
            @PathVariable String groupId
    ) {
        return service.list(groupId, actor(groupId, me)).stream().map(NotificationResponse::from).toList();
    }

    @PostMapping("/read-all")
    public void readAll(
            @RequestAttribute(CurrentAccount.REQUEST_ATTRIBUTE) CurrentAccount me,
            @PathVariable String groupId
    ) {
        service.markAllRead(groupId, actor(groupId, me));
    }

    @PostMapping("/{id}/read")
    public void read(
            @RequestAttribute(CurrentAccount.REQUEST_ATTRIBUTE) CurrentAccount me,
            @PathVariable String groupId,
            @PathVariable String id
    ) {
        service.markRead(groupId, actor(groupId, me), id);
    }

    // The member id of the logged-in account in this group (403 if not a member).
    private String actor(String groupId, CurrentAccount me) {
        return groups.memberIdOf(GroupId.of(groupId), me.accountId()).value();
    }
}
