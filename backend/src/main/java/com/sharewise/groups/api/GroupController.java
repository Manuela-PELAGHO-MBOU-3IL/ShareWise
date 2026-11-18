package com.sharewise.groups.api;

import com.sharewise.groups.application.GroupService;
import com.sharewise.groups.domain.Group;
import com.sharewise.groups.domain.Invitation;
import com.sharewise.groups.domain.Membership;
import com.sharewise.groups.domain.Role;
import com.sharewise.identity.application.CurrentAccount;
import com.sharewise.shared.GroupId;
import com.sharewise.shared.MemberId;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.List;
import java.util.Locale;

/**
 * REST endpoints of the groups module.
 * Translates HTTP/JSON to service calls; contains no business rules.
 *
 * Every request comes from a logged-in account (see identity/AuthenticationFilter).
 * The controller finds which member of the group this account is (the actor)
 * and lets the service check what this member is allowed to do.
 */
@RestController
@RequestMapping("/groups")
public class GroupController {

    private final GroupService service;

    public GroupController(GroupService service) {
        this.service = service;
    }

    @PostMapping
    public ResponseEntity<GroupResponse> createGroup(@RequestAttribute(CurrentAccount.REQUEST_ATTRIBUTE) CurrentAccount me,
                                                     @RequestBody CreateGroupRequest request) {
        Group group = service.createGroup(request.name(), request.currency(), me.displayName(), me.accountId());
        return ResponseEntity.status(HttpStatus.CREATED).body(GroupResponse.from(group, me));
    }

    // Only the groups the logged-in account belongs to.
    @GetMapping
    public List<GroupResponse> listGroups(@RequestAttribute(CurrentAccount.REQUEST_ATTRIBUTE) CurrentAccount me) {
        return service.listGroupsOf(me.accountId()).stream().map(group -> GroupResponse.from(group, me)).toList();
    }

    @GetMapping("/{groupId}")
    public GroupResponse getGroup(@RequestAttribute(CurrentAccount.REQUEST_ATTRIBUTE) CurrentAccount me,
                                  @PathVariable String groupId) {
        GroupId id = GroupId.of(groupId);
        service.memberIdOf(id, me.accountId());
        return GroupResponse.from(service.getGroup(id), me);
    }

    @PostMapping("/{groupId}/members")
    public ResponseEntity<MemberResponse> addMember(@RequestAttribute(CurrentAccount.REQUEST_ATTRIBUTE) CurrentAccount me,
                                                    @PathVariable String groupId,
                                                    @RequestBody AddMemberRequest request) {
        GroupId id = GroupId.of(groupId);
        Membership membership = service.addMember(id, actor(id, me), request.displayName());
        return ResponseEntity.status(HttpStatus.CREATED).body(MemberResponse.from(membership));
    }

    @PutMapping("/{groupId}/members/{memberId}")
    public MemberResponse renameMember(@RequestAttribute(CurrentAccount.REQUEST_ATTRIBUTE) CurrentAccount me,
                                       @PathVariable String groupId, @PathVariable String memberId,
                                       @RequestBody RenameMemberRequest request) {
        GroupId id = GroupId.of(groupId);
        Membership membership = service.renameMember(id, actor(id, me), MemberId.of(memberId), request.displayName());
        return MemberResponse.from(membership);
    }

    @PutMapping("/{groupId}/members/{memberId}/role")
    public MemberResponse changeRole(@RequestAttribute(CurrentAccount.REQUEST_ATTRIBUTE) CurrentAccount me,
                                     @PathVariable String groupId, @PathVariable String memberId,
                                     @RequestBody ChangeRoleRequest request) {
        GroupId id = GroupId.of(groupId);
        Membership membership = service.changeRole(id, actor(id, me), MemberId.of(memberId), parseRole(request.role()));
        return MemberResponse.from(membership);
    }

    @DeleteMapping("/{groupId}/members/{memberId}")
    public ResponseEntity<Void> removeMember(@RequestAttribute(CurrentAccount.REQUEST_ATTRIBUTE) CurrentAccount me,
                                             @PathVariable String groupId, @PathVariable String memberId) {
        GroupId id = GroupId.of(groupId);
        service.removeMember(id, actor(id, me), MemberId.of(memberId));
        return ResponseEntity.noContent().build();
    }

    // ----- Invitations of a group -----

    @PostMapping("/{groupId}/invitations")
    public ResponseEntity<InvitationResponse> invite(@RequestAttribute(CurrentAccount.REQUEST_ATTRIBUTE) CurrentAccount me,
                                                     @PathVariable String groupId,
                                                     @RequestBody(required = false) InviteRequest request) {
        GroupId id = GroupId.of(groupId);
        MemberId guest = request == null || request.memberId() == null || request.memberId().isBlank()
                ? null
                : MemberId.of(request.memberId());
        Invitation invitation = service.invite(id, actor(id, me), guest);
        return ResponseEntity.status(HttpStatus.CREATED).body(InvitationResponse.from(invitation, service.getGroup(id)));
    }

    @GetMapping("/{groupId}/invitations")
    public List<InvitationResponse> pendingInvitations(@RequestAttribute(CurrentAccount.REQUEST_ATTRIBUTE) CurrentAccount me,
                                                       @PathVariable String groupId) {
        GroupId id = GroupId.of(groupId);
        service.memberIdOf(id, me.accountId());
        Group group = service.getGroup(id);
        return group.pendingInvitations(Instant.now()).stream()
                .map(invitation -> InvitationResponse.from(invitation, group))
                .toList();
    }

    @DeleteMapping("/{groupId}/invitations/{code}")
    public ResponseEntity<Void> revokeInvitation(@RequestAttribute(CurrentAccount.REQUEST_ATTRIBUTE) CurrentAccount me,
                                                 @PathVariable String groupId, @PathVariable String code) {
        GroupId id = GroupId.of(groupId);
        service.revokeInvitation(id, actor(id, me), code);
        return ResponseEntity.noContent().build();
    }

    private MemberId actor(GroupId groupId, CurrentAccount me) {
        return service.memberIdOf(groupId, me.accountId());
    }

    private static Role parseRole(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("Role must not be blank");
        }
        try {
            return Role.valueOf(value.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Unknown role: " + value);
        }
    }

    // ----- Request and response bodies -----

    public record CreateGroupRequest(String name, String currency) {
    }

    public record AddMemberRequest(String displayName) {
    }

    public record RenameMemberRequest(String displayName) {
    }

    public record ChangeRoleRequest(String role) {
    }

    public record InviteRequest(String memberId) {
    }

    public record MemberResponse(String id, String displayName, String role, boolean hasAccount) {
        static MemberResponse from(Membership m) {
            return new MemberResponse(m.getMemberId().value(), m.getDisplayName(), m.getRole().name(), m.hasAccount());
        }
    }

    // myMemberId: which member the logged-in account is in this group.
    public record GroupResponse(String id, String name, String currency, List<MemberResponse> members,
                                String myMemberId) {
        static GroupResponse from(Group g, CurrentAccount me) {
            return new GroupResponse(
                    g.getId().value(),
                    g.getName(),
                    g.getCurrency().getCurrencyCode(),
                    g.getMemberships().stream().map(MemberResponse::from).toList(),
                    g.memberIdOf(me.accountId()).map(MemberId::value).orElse(null));
        }
    }

    public record InvitationResponse(String code, String guestMemberId, String guestName, String invitedByName,
                                     Instant expiresAt) {
        static InvitationResponse from(Invitation invitation, Group group) {
            MemberId guest = invitation.getGuestMemberId();
            return new InvitationResponse(
                    invitation.getCode(),
                    guest == null ? null : guest.value(),
                    nameOf(group, guest),
                    nameOf(group, invitation.getInvitedBy()),
                    invitation.getExpiresAt());
        }
    }

    static String nameOf(Group group, MemberId memberId) {
        if (memberId == null || !group.isMember(memberId)) {
            return null;
        }
        return group.getMembership(memberId).getDisplayName();
    }
}
