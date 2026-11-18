package com.sharewise.groups.api;

import com.sharewise.groups.application.GroupNotFoundException;
import com.sharewise.groups.application.GroupService;
import com.sharewise.groups.domain.Group;
import com.sharewise.groups.domain.Membership;
import com.sharewise.groups.domain.NotAllowedException;
import com.sharewise.groups.domain.Role;
import com.sharewise.shared.GroupId;
import com.sharewise.shared.MemberId;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * REST endpoints of the groups module.
 * Translates HTTP/JSON to service calls; contains no business rules.
 *
 * Member-management requests carry an X-Member-Id header: the id of the member
 * who is acting (simplified identity chosen in the frontend, no login yet).
 */
@RestController
@RequestMapping("/groups")
public class GroupController {

    static final String ACTOR_HEADER = "X-Member-Id";

    private final GroupService service;

    public GroupController(GroupService service) {
        this.service = service;
    }

    @PostMapping
    public ResponseEntity<GroupResponse> createGroup(@RequestBody CreateGroupRequest request) {
        Group group = service.createGroup(request.name(), request.currency(), request.creatorName());
        return ResponseEntity.status(HttpStatus.CREATED).body(GroupResponse.from(group));
    }

    @GetMapping
    public List<GroupResponse> listGroups() {
        return service.listGroups().stream().map(GroupResponse::from).toList();
    }

    @GetMapping("/{groupId}")
    public GroupResponse getGroup(@PathVariable String groupId) {
        return GroupResponse.from(service.getGroup(GroupId.of(groupId)));
    }

    @PostMapping("/{groupId}/members")
    public ResponseEntity<MemberResponse> addMember(@PathVariable String groupId,
                                                    @RequestHeader(value = ACTOR_HEADER, required = false) String actorId,
                                                    @RequestBody AddMemberRequest request) {
        Membership membership = service.addMember(GroupId.of(groupId), actor(actorId), request.displayName());
        return ResponseEntity.status(HttpStatus.CREATED).body(MemberResponse.from(membership));
    }

    @PutMapping("/{groupId}/members/{memberId}/role")
    public MemberResponse changeRole(@PathVariable String groupId, @PathVariable String memberId,
                                     @RequestHeader(value = ACTOR_HEADER, required = false) String actorId,
                                     @RequestBody ChangeRoleRequest request) {
        Membership membership = service.changeRole(GroupId.of(groupId), actor(actorId), MemberId.of(memberId),
                parseRole(request.role()));
        return MemberResponse.from(membership);
    }

    @DeleteMapping("/{groupId}/members/{memberId}")
    public ResponseEntity<Void> removeMember(@PathVariable String groupId, @PathVariable String memberId,
                                             @RequestHeader(value = ACTOR_HEADER, required = false) String actorId) {
        service.removeMember(GroupId.of(groupId), actor(actorId), MemberId.of(memberId));
        return ResponseEntity.noContent().build();
    }

    private static MemberId actor(String actorId) {
        if (actorId == null || actorId.isBlank()) {
            throw new NotAllowedException("Choose who you are in this group first");
        }
        return MemberId.of(actorId);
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

    // ----- Error handling -----

    @ExceptionHandler(GroupNotFoundException.class)
    public ResponseEntity<Map<String, String>> notFound(GroupNotFoundException ex) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("error", ex.getMessage()));
    }

    @ExceptionHandler(NotAllowedException.class)
    public ResponseEntity<Map<String, String>> forbidden(NotAllowedException ex) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("error", ex.getMessage()));
    }

    @ExceptionHandler(IllegalStateException.class)
    public ResponseEntity<Map<String, String>> conflict(IllegalStateException ex) {
        return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of("error", ex.getMessage()));
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, String>> badRequest(IllegalArgumentException ex) {
        return ResponseEntity.badRequest().body(Map.of("error", ex.getMessage()));
    }

    // ----- Request and response bodies -----

    public record CreateGroupRequest(String name, String currency, String creatorName) {
    }

    public record AddMemberRequest(String displayName) {
    }

    public record ChangeRoleRequest(String role) {
    }

    public record MemberResponse(String id, String displayName, String role) {
        static MemberResponse from(Membership m) {
            return new MemberResponse(m.getMemberId().value(), m.getDisplayName(), m.getRole().name());
        }
    }

    public record GroupResponse(String id, String name, String currency, List<MemberResponse> members) {
        static GroupResponse from(Group g) {
            return new GroupResponse(
                    g.getId().value(),
                    g.getName(),
                    g.getCurrency().getCurrencyCode(),
                    g.getMemberships().stream().map(MemberResponse::from).toList());
        }
    }
}
