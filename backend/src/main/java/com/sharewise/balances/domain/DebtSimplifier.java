package com.sharewise.balances.domain;

import java.math.BigDecimal;
import java.util.*;

/** Calculates a minimal set of transfers for a group's current balances. */
public final class DebtSimplifier {
    private DebtSimplifier() {}

    public record Transfer(String debtorId, String creditorId, BigDecimal amount) {}

    public static List<Transfer> simplify(Map<String, BigDecimal> balances) {
        Objects.requireNonNull(balances, "balances");
        List<Map.Entry<String, BigDecimal>> debtors = new ArrayList<>();
        List<Map.Entry<String, BigDecimal>> creditors = new ArrayList<>();
        BigDecimal total = balances.values().stream().reduce(BigDecimal.ZERO, BigDecimal::add);
        if (total.compareTo(BigDecimal.ZERO) != 0)
            throw new IllegalArgumentException("Group balances must sum to zero");
        balances.forEach((member, amount) -> {
            if (member == null || member.isBlank() || amount == null)
                throw new IllegalArgumentException("Invalid balance entry");
            if (amount.signum() < 0) debtors.add(Map.entry(member, amount.abs()));
            else if (amount.signum() > 0) creditors.add(Map.entry(member, amount));
        });
        debtors.sort(Map.Entry.comparingByKey());
        creditors.sort(Map.Entry.comparingByKey());
        List<Transfer> result = new ArrayList<>();
        int d = 0, c = 0;
        while (d < debtors.size() && c < creditors.size()) {
            var debtor = debtors.get(d);
            var creditor = creditors.get(c);
            BigDecimal amount = debtor.getValue().min(creditor.getValue());
            result.add(new Transfer(debtor.getKey(), creditor.getKey(), amount));
            BigDecimal debtLeft = debtor.getValue().subtract(amount);
            BigDecimal creditLeft = creditor.getValue().subtract(amount);
            if (debtLeft.signum() == 0) d++;
            else debtors.set(d, Map.entry(debtor.getKey(), debtLeft));
            if (creditLeft.signum() == 0) c++;
            else creditors.set(c, Map.entry(creditor.getKey(), creditLeft));
        }
        return List.copyOf(result);
    }
}
