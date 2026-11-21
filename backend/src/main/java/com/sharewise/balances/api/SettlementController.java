package com.sharewise.balances.api;

import com.sharewise.balances.application.CardPayment;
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
 * Two ways to repay:
 *  - CASH: the debtor declares it, then the creditor confirms (or rejects) that the cash was received;
 *  - CARD: the debtor pays in the app by bank card, the repayment is confirmed immediately.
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

    // Card details are validated by CardPayment (clear error messages), not by annotations.
    public record CardPaymentRequest(
            @NotBlank String debtorId,
            @NotBlank String creditorId,
            @NotNull
            @DecimalMin("0.01")
            BigDecimal amount,
            String cardHolder,
            String cardNumber,
            String expiry,
            String cvc
    ) {
        // The card must never end up in a log through the default record toString().
        @Override public String toString() { return "CardPaymentRequest[debtorId=" + debtorId + ", creditorId=" + creditorId + ", amount=" + amount + "]"; }
    }

    public record SettlementResponse(
            String id,
            String groupId,
            String debtorId,
            String creditorId,
            BigDecimal amount,
            String status,
            String method
    ) {
        public static SettlementResponse from(Settlement settlement) {
            return new SettlementResponse(
                    settlement.getId(),
                    settlement.getGroupId(),
                    settlement.getDebtorId(),
                    settlement.getCreditorId(),
                    settlement.getAmount(),
                    settlement.getStatus().name(),
                    settlement.getMethod().name()
            );
        }
    }

    public record HistoryResponse(SettlementResponse settlement, String createdAt) {}

    /**
     * All repayments of the group with their status (WAITING = PENDING, CONFIRMED, REJECTED), newest first.
     */
    @GetMapping("/groups/{groupId}/settlements/history")
    public List<HistoryResponse> history(
            @RequestAttribute(CurrentAccount.REQUEST_ATTRIBUTE) CurrentAccount me,
            @PathVariable String groupId
    ) {
        actor(groupId, me);
        return service.history(groupId).stream()
                .map(v -> new HistoryResponse(SettlementResponse.from(v.settlement()),
                        v.createdAt() == null ? null : v.createdAt().toString()))
                .toList();
    }

    /**
     * Cash repayments waiting for the creditor's confirmation.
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
     * Declare a cash repayment: only the debtor can do it.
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
     * Pay a debt by bank card: only the debtor can do it. The repayment is confirmed immediately.
     */
    @PostMapping("/groups/{groupId}/settlements/card")
    public SettlementResponse payByCard(
            @RequestAttribute(CurrentAccount.REQUEST_ATTRIBUTE) CurrentAccount me,
            @PathVariable String groupId,
            @Valid @RequestBody CardPaymentRequest request
    ) {
        String actor = actor(groupId, me);
        CardPayment card = CardPayment.of(request.cardHolder(), request.cardNumber(), request.expiry(), request.cvc());
        Settlement settlement = service.payByCard(
                actor,
                groupId,
                request.debtorId(),
                request.creditorId(),
                request.amount(),
                card
        );

        return SettlementResponse.from(settlement);
    }

    /**
     * The creditor ticks "I received the cash": only the creditor can do it, confirmed immediately.
     */
    @PostMapping("/groups/{groupId}/settlements/cash-received")
    public SettlementResponse cashReceived(
            @RequestAttribute(CurrentAccount.REQUEST_ATTRIBUTE) CurrentAccount me,
            @PathVariable String groupId,
            @Valid @RequestBody DeclareRequest request
    ) {
        Settlement settlement = service.receiveCash(
                actor(groupId, me),
                groupId,
                request.debtorId(),
                request.creditorId(),
                request.amount()
        );

        return SettlementResponse.from(settlement);
    }

    /**
     * Confirm that a cash repayment was received: only the creditor can do it.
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
     * Reject a cash repayment (the cash was not received): only the creditor can do it.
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
