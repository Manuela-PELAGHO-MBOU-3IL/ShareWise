package com.sharewise.balances.domain.event;
import java.math.BigDecimal;
public record SettlementConfirmed(String id, String groupId, String debtorId, String creditorId, BigDecimal amount) {}
