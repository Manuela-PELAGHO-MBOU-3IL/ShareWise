package com.sharewise.groups.api;

import com.sharewise.groups.application.GroupService;
import com.sharewise.groups.domain.Group;
import com.sharewise.groups.domain.Invitation;
import com.sharewise.identity.application.CurrentAccount;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;

/**
 * Endpoints used by the person who received an invitation link.
 * The preview is public (the person may not have an account yet); accepting requires a login.
 */
@RestController
@RequestMapping("/invitations")
public class InvitationController {

    private final GroupService service;

    public InvitationController(GroupService service) {
        this.service = service;
    }

    @GetMapping("/{code}")
    public InvitationPreview preview(@PathVariable String code) {
        Group group = service.findGroupByInvitation(code);
        return InvitationPreview.from(group, group.findInvitation(code));
    }

    @PostMapping("/{code}/accept")
    public GroupController.GroupResponse accept(@RequestAttribute(CurrentAccount.REQUEST_ATTRIBUTE) CurrentAccount me,
                                                @PathVariable String code) {
        Group group = service.acceptInvitation(code, me.accountId(), me.displayName());
        return GroupController.GroupResponse.from(group, me);
    }

    // status: PENDING, EXPIRED, ACCEPTED or REVOKED.
    public record InvitationPreview(String code, String groupId, String groupName, String currency, int memberCount,
                                    String guestName, String invitedByName, String status) {
        static InvitationPreview from(Group group, Invitation invitation) {
            Instant now = Instant.now();
            String status = invitation.isExpired(now) ? "EXPIRED" : invitation.getStatus().name();
            return new InvitationPreview(
                    invitation.getCode(),
                    group.getId().value(),
                    group.getName(),
                    group.getCurrency().getCurrencyCode(),
                    group.getMemberships().size(),
                    GroupController.nameOf(group, invitation.getGuestMemberId()),
                    GroupController.nameOf(group, invitation.getInvitedBy()),
                    status);
        }
    }
}
