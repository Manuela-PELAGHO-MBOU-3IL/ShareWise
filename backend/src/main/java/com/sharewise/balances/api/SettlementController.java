package com.sharewise.balances.api;

import com.sharewise.balances.application.SettlementService;
import com.sharewise.balances.domain.Settlement;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.web.bind.annotation.*;
import java.math.BigDecimal;

@RestController
public class SettlementController {
    private final SettlementService service;
    public SettlementController(SettlementService service){this.service=service;}
    public record DeclareRequest(@NotBlank String debtorId,@NotBlank String creditorId,@NotNull @DecimalMin("0.01") BigDecimal amount){}
    public record DecisionRequest(@NotBlank String actorId){}
    public record SettlementResponse(String id,String groupId,String debtorId,String creditorId,BigDecimal amount,String status){static SettlementResponse from(Settlement s){return new SettlementResponse(s.getId(),s.getGroupId(),s.getDebtorId(),s.getCreditorId(),s.getAmount(),s.getStatus().name());}}
    @PostMapping("/groups/{groupId}/settlements")
    public SettlementResponse declare(@PathVariable String groupId,@Valid @RequestBody DeclareRequest request){return SettlementResponse.from(service.declare(groupId,request.debtorId(),request.creditorId(),request.amount()));}
    @PostMapping("/settlements/{id}/confirm")
    public SettlementResponse confirm(@PathVariable String id,@Valid @RequestBody DecisionRequest request){return SettlementResponse.from(service.confirm(id,request.actorId()));}
    @PostMapping("/settlements/{id}/reject")
    public SettlementResponse reject(@PathVariable String id,@Valid @RequestBody DecisionRequest request){return SettlementResponse.from(service.reject(id,request.actorId()));}
}
