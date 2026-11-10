
package com.sharewise.balances.domain;

import java.math.BigDecimal;
import java.util.*;

public final class GroupLedger {

    private final String groupId;
    private final Map<String, BigDecimal> balances = new HashMap<>();
    private final Map<String, Map<String, BigDecimal>> expenses = new HashMap<>();
    private final Set<String> appliedExpenseIds = new HashSet<>();
    private final List<LedgerEntry> entries = new ArrayList<>();

    public GroupLedger(String groupId) {
        if (groupId == null || groupId.isBlank()) {
            throw new IllegalArgumentException("Invalid group ID");
        }
        this.groupId = groupId;
    }

    public void applyExpense(String expenseId, Map<String, BigDecimal> amounts) {
        validateExpense(expenseId, amounts);

        if (appliedExpenseIds.contains(expenseId)) {
            throw new IllegalArgumentException("Expense already applied");
        }

        addAmounts(amounts);

        expenses.put(expenseId, Map.copyOf(amounts));
        appliedExpenseIds.add(expenseId);
        entries.add(new LedgerEntry(expenseId, amounts, "RECORDED"));
    }

    public void correctExpense(String expenseId, Map<String, BigDecimal> newAmounts) {
        validateExpense(expenseId, newAmounts);

        if (!expenses.containsKey(expenseId)) {
            throw new IllegalArgumentException("Expense does not exist");
        }

        // Reverse the previous expense.
        Map<String, BigDecimal> oldAmounts = expenses.get(expenseId);
        Map<String, BigDecimal> reversedAmounts = reverse(oldAmounts);
        addAmounts(reversedAmounts);

        entries.add(new LedgerEntry(expenseId, reversedAmounts, "REVERSED"));

        // Apply the corrected expense.
        addAmounts(newAmounts);
        expenses.put(expenseId, Map.copyOf(newAmounts));

        entries.add(new LedgerEntry(expenseId, newAmounts, "CORRECTED"));
    }

    public void deleteExpense(String expenseId) {
        if (!expenses.containsKey(expenseId)) {
            throw new IllegalArgumentException("Expense does not exist");
        }

        Map<String, BigDecimal> oldAmounts = expenses.remove(expenseId);
        Map<String, BigDecimal> reversedAmounts = reverse(oldAmounts);

        addAmounts(reversedAmounts);

        entries.add(new LedgerEntry(expenseId, reversedAmounts, "DELETED"));
    }

    private void validateExpense(String expenseId, Map<String, BigDecimal> amounts) {
        if (expenseId == null || expenseId.isBlank()) {
            throw new IllegalArgumentException("Invalid expense ID");
        }

        Objects.requireNonNull(amounts);

        if (amounts.isEmpty()) {
            throw new IllegalArgumentException("Expense cannot be empty");
        }

        BigDecimal total = BigDecimal.ZERO;

        for (Map.Entry<String, BigDecimal> entry : amounts.entrySet()) {
            if (entry.getKey() == null || entry.getKey().isBlank()) {
                throw new IllegalArgumentException("Invalid member ID");
            }
            total = total.add(Objects.requireNonNull(entry.getValue()));
        }

        if (total.compareTo(BigDecimal.ZERO) != 0) {
            throw new IllegalArgumentException("Amounts must sum to zero");
        }
    }

    private Map<String, BigDecimal> reverse(Map<String, BigDecimal> amounts) {
        Map<String, BigDecimal> reversed = new HashMap<>();

        amounts.forEach((member, amount) ->
                reversed.put(member, amount.negate()));

        return reversed;
    }

    private void addAmounts(Map<String, BigDecimal> amounts) {
        amounts.forEach((member, amount) ->
                balances.merge(member, amount, BigDecimal::add));
    }

    public String getGroupId() {
        return groupId;
    }

    public Map<String, BigDecimal> getBalances() {
        return Collections.unmodifiableMap(new HashMap<>(balances));
    }

    public List<LedgerEntry> getEntries() {
        return Collections.unmodifiableList(new ArrayList<>(entries));
    }

    public boolean hasAppliedExpense(String expenseId) {
        return appliedExpenseIds.contains(expenseId);
    }

    public record LedgerEntry(
            String expenseId,
            Map<String, BigDecimal> netAmounts,
            String type
    ) {
        public LedgerEntry {
            netAmounts = Map.copyOf(netAmounts);
        }
    }
}
