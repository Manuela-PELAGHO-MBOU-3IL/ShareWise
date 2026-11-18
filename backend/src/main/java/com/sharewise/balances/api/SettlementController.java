package com.sharewise.balances.api;

import com.sharewise.balances.application.SettlementService;
import com.sharewise.balances.domain.Settlement;
import com.sharewise.groups.application.GroupService;
import com.sharewise.identity.application.CurrentAccount;
import com.sharewise.shared.GroupId;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;

/**
 * Repayments between two members.
 * The acting member is the logged-in account's member in the group (never taken from the request body):
 * the debtor declares a repayment, the creditor confirms or rejects it.
 */
@RestController
public class SettlementController {

    private final SettlementService service;
    private final GroupService groups;

    public SettlementController(SettlementService service, GroupService groups) {
        this.service = service;
        this.groups = groups;
    }

    public record DeclareRequest(
            @NotBlank String debtorId,
            @NotBlank String creditorId,
            @NotNull
            @DecimalMin("0.01")
            BigDecimal amount
    ) {}

    public record SettlementResponse(
            String id,
            String groupId,
            String debtorId,
            String creditorId,
            BigDecimal amount,
            String status
    ) {
        public static SettlementResponse from(Settlement settlement) {
            return new SettlementResponse(
                    settlement.getId(),
                    settlement.getGroupId(),
                    settlement.getDebtorId(),
                    settlement.getCreditorId(),
                    settlement.getAmount(),
                    settlement.getStatus().name()
            );
        }
    }

    /**
     * Repayments waiting for the creditor's decision.
     */
    @GetMapping("/groups/{groupId}/settlements")
    public List<SettlementResponse> pending(
            @RequestAttribute(CurrentAccount.REQUEST_ATTRIBUTE) CurrentAccount me,
            @PathVariable String groupId
    ) {
        actor(groupId, me);
        return service.pending(groupId).stream().map(SettlementResponse::from).toList();
    }

    /**
     * Declare a repayment: only the debtor can do it.
     */
    @PostMapping("/groups/{groupId}/settlements")
    public SettlementResponse declare(
            @RequestAttribute(CurrentAccount.REQUEST_ATTRIBUTE) CurrentAccount me,
            @PathVariable String groupId,
            @Valid @RequestBody DeclareRequest request
    ) {
        Settlement settlement = service.declareAs(
                actor(groupId, me),
                groupId,
                request.debtorId(),
                request.creditorId(),
                request.amount()
        );

        return SettlementResponse.from(settlement);
    }

    /**
     * Confirm a repayment: only the creditor can do it.
     */
    @PostMapping("/settlements/{id}/confirm")
    public SettlementResponse confirm(
            @RequestAttribute(CurrentAccount.REQUEST_ATTRIBUTE) CurrentAccount me,
            @PathVariable String id
    ) {
        String groupId = service.get(id).getGroupId();
        return SettlementResponse.from(service.confirm(id, actor(groupId, me)));
    }

    /**
     * Reject a repayment: only the creditor can do it.
     */
    @PostMapping("/settlements/{id}/reject")
    public SettlementResponse reject(
            @RequestAttribute(CurrentAccount.REQUEST_ATTRIBUTE) CurrentAccount me,
            @PathVariable String id
    ) {
        String groupId = service.get(id).getGroupId();
        return SettlementResponse.from(service.reject(id, actor(groupId, me)));
    }

    // The member id of the logged-in account in this group (403 if not a member).
    private String actor(String groupId, CurrentAccount me) {
        return groups.memberIdOf(GroupId.of(groupId), me.accountId()).value();
    }
}
