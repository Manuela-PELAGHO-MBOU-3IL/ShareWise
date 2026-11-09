package com.sharewise.groups.api;

import com.sharewise.groups.application.GroupNotFoundException;
import com.sharewise.groups.application.GroupService;
import com.sharewise.groups.domain.Group;
import com.sharewise.groups.domain.Membership;
import com.sharewise.shared.GroupId;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * REST endpoints of the groups module.
 * Translates HTTP/JSON to service calls; contains no business rules.
 */
@RestController
@RequestMapping("/groups")
public class GroupController {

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
    public ResponseEntity<MemberResponse> addMember(@PathVariable String groupId, @RequestBody AddMemberRequest request) {
        Membership membership = service.addMember(GroupId.of(groupId), request.displayName());
        return ResponseEntity.status(HttpStatus.CREATED).body(MemberResponse.from(membership));
    }

    // ----- Error handling -----

    @ExceptionHandler(GroupNotFoundException.class)
    public ResponseEntity<Map<String, String>> notFound(GroupNotFoundException ex) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("error", ex.getMessage()));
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
