
package com.sharewise.balances.api;

import com.sharewise.balances.application.SettlementService;
import com.sharewise.balances.domain.Settlement;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;

@RestController
public class SettlementController {

    private final SettlementService service;

    public SettlementController(SettlementService service) {
        this.service = service;
    }

    public record DeclareRequest(
            @NotBlank String debtorId,
            @NotBlank String creditorId,
            @NotNull
            @DecimalMin("0.01")
            BigDecimal amount
    ) {}

    public record DecisionRequest(
            @NotBlank String actorId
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
     * Declare a repayment.
     */
    @PostMapping("/groups/{groupId}/settlements")
    public SettlementResponse declare(
            @PathVariable String groupId,
            @Valid @RequestBody DeclareRequest request
    ) {
        Settlement settlement = service.declare(
                groupId,
                request.debtorId(),
                request.creditorId(),
                request.amount()
        );

        return SettlementResponse.from(settlement);
    }

    /**
     * Confirm a repayment.
     * Only the creditor should be allowed to confirm it.
     */
    @PostMapping("/settlements/{id}/confirm")
    public SettlementResponse confirm(
            @PathVariable String id,
            @Valid @RequestBody DecisionRequest request
    ) {
        Settlement settlement = service.confirm(
                id,
                request.actorId()
        );

        return SettlementResponse.from(settlement);
    }

    /**
     * Reject a repayment.
     * Only the creditor should be allowed to reject it.
     */
    @PostMapping("/settlements/{id}/reject")
    public SettlementResponse reject(
            @PathVariable String id,
            @Valid @RequestBody DecisionRequest request
    ) {
        Settlement settlement = service.reject(
                id,
                request.actorId()
        );

        return SettlementResponse.from(settlement);
    }
}
