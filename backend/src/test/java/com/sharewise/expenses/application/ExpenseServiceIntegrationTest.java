package com.sharewise.expenses.application;

import com.sharewise.balances.application.BalanceService;
import com.sharewise.expenses.application.port.in.ExpenseDetails;
import com.sharewise.expenses.application.port.in.ExpenseDetails.ParticipantLine;
import com.sharewise.expenses.application.port.in.ExpenseDetails.PaymentLine;
import com.sharewise.expenses.domain.Expense;
import com.sharewise.expenses.domain.SplitType;
import com.sharewise.expenses.domain.event.ExpenseCorrected;
import com.sharewise.expenses.domain.event.ExpenseDeleted;
import com.sharewise.expenses.domain.event.ExpenseRecorded;
import com.sharewise.groups.application.GroupService;
import com.sharewise.groups.domain.Group;
import com.sharewise.shared.GroupId;
import com.sharewise.shared.MemberId;
import com.sharewise.shared.Money;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.event.ApplicationEvents;
import org.springframework.test.context.event.RecordApplicationEvents;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Integration test of the first end-to-end flow of the plan:
 * create a group, add members, record an expense, see the balances.
 */
@SpringBootTest
@Transactional
@RecordApplicationEvents
class ExpenseServiceIntegrationTest {

    @Autowired
    ExpenseService expenses;

    @Autowired
    GroupService groups;

    @Autowired
    BalanceService balances;

    @Autowired
    ApplicationEvents events;

    GroupId groupId;
    MemberId alice;
    MemberId ben;
    MemberId chloe;

    @BeforeEach
    void createGroupWithThreeMembers() {
        Group group = groups.createGroup("Trip to Rome", "EUR", "Alice");
        groupId = group.getId();
        alice = group.getMemberships().get(0).getMemberId();
        ben = groups.addMember(groupId, "Ben").getMemberId();
        chloe = groups.addMember(groupId, "Chloe").getMemberId();
    }

    private ExpenseDetails aliceAdvances(String amount, MemberId... participants) {
        return new ExpenseDetails("Dinner", new BigDecimal(amount), null, LocalDate.of(2026, 11, 11),
                List.of(new PaymentLine(alice, new BigDecimal(amount))),
                SplitType.EQUAL,
                java.util.Arrays.stream(participants).map(m -> new ParticipantLine(m, null)).toList());
    }

    private BigDecimal balanceOf(MemberId member) {
        return balances.getBalances(groupId.value()).get(member.value());
    }

    @Test
    void recordingAnExpenseUpdatesTheBalances() {
        Expense expense = expenses.recordExpense(groupId, aliceAdvances("90.00", alice, ben, chloe));

        assertEquals(0, new BigDecimal("60").compareTo(balanceOf(alice)));
        assertEquals(0, new BigDecimal("-30").compareTo(balanceOf(ben)));
        assertEquals(0, new BigDecimal("-30").compareTo(balanceOf(chloe)));

        ExpenseRecorded event = events.stream(ExpenseRecorded.class).findFirst().orElseThrow();
        assertEquals(expense.getId(), event.expenseId());
        assertEquals(1, event.version());
        assertEquals(Money.of("60.00", "EUR"), event.netAmounts().get(alice));
        assertEquals(List.of(expense.getId()),
                expenses.listExpenses(groupId).stream().map(Expense::getId).toList());
    }

    @Test
    void correctingAndDeletingKeepTheBalancesRight() {
        Expense expense = expenses.recordExpense(groupId, aliceAdvances("90.00", alice, ben, chloe));

        expenses.correctExpense(expense.getId(), aliceAdvances("120.00", alice, ben, chloe));
        assertEquals(0, new BigDecimal("80").compareTo(balanceOf(alice)));
        assertEquals(0, new BigDecimal("-40").compareTo(balanceOf(ben)));
        assertEquals(2, events.stream(ExpenseCorrected.class).findFirst().orElseThrow().version());

        expenses.deleteExpense(expense.getId());
        assertTrue(balances.getBalances(groupId.value()).values().stream().allMatch(b -> b.signum() == 0));
        assertEquals(3, events.stream(ExpenseDeleted.class).findFirst().orElseThrow().version());
        assertTrue(expenses.listExpenses(groupId).isEmpty());
        assertThrows(ExpenseNotFoundException.class, () -> expenses.getActiveExpense(expense.getId()));
    }

    @Test
    void aMemberWithAnOpenBalanceCannotLeaveTheGroup() {
        expenses.recordExpense(groupId, aliceAdvances("90.00", alice, ben, chloe));

        assertThrows(IllegalStateException.class, () -> groups.removeMember(groupId, ben));
    }

    @Test
    void everyPayerAndParticipantMustBeAMemberOfTheGroup() {
        MemberId stranger = MemberId.of("not-in-the-group");

        assertThrows(IllegalArgumentException.class,
                () -> expenses.recordExpense(groupId, aliceAdvances("90.00", alice, stranger)));
        assertTrue(events.stream(ExpenseRecorded.class).findAny().isEmpty());
    }

    @Test
    void aMemberWhoLeftCannotTakePartInNewExpenses() {
        groups.removeMember(groupId, chloe);

        assertThrows(IllegalArgumentException.class,
                () -> expenses.recordExpense(groupId, aliceAdvances("90.00", alice, chloe)));
    }

    private ExpenseDetails inDollars(String amount, SplitType split, PaymentLine... payers) {
        return new ExpenseDetails("Taxi", new BigDecimal(amount), "USD", null,
                List.of(payers), split,
                List.of(new ParticipantLine(alice, split == SplitType.EXACT ? new BigDecimal(amount) : null)));
    }

    @Test
    void anExpenseInAnotherCurrencyIsConvertedIntoTheCurrencyOfTheGroup() {
        // Fixed demo rates: 1 EUR = 1.08 USD, so 108.00 USD = 100.00 EUR (rate 0.9259259259).
        ExpenseDetails details = new ExpenseDetails("Taxi", new BigDecimal("108.00"), "USD", null,
                List.of(new PaymentLine(alice, new BigDecimal("108.00"))), SplitType.EQUAL,
                List.of(new ParticipantLine(alice, null), new ParticipantLine(ben, null)));

        Expense expense = expenses.recordExpense(groupId, details);

        assertEquals(Money.of("100.00", "EUR"), expense.getTotal());
        assertEquals(Money.of("108.00", "USD"), expense.getOriginal().orElseThrow().amount());
        assertEquals(0, new BigDecimal("0.9259259259").compareTo(expense.getOriginal().orElseThrow().rate()));
        // The balances and the event only know the group currency.
        assertEquals(0, new BigDecimal("50").compareTo(balanceOf(alice)));
        assertEquals(0, new BigDecimal("-50").compareTo(balanceOf(ben)));
        assertEquals(Money.of("50.00", "EUR"),
                events.stream(ExpenseRecorded.class).findFirst().orElseThrow().netAmounts().get(alice));
    }

    @Test
    void anExpenseInAnotherCurrencyCanBeCorrectedBackToTheGroupCurrency() {
        Expense expense = expenses.recordExpense(groupId,
                inDollars("108.00", SplitType.EQUAL, new PaymentLine(alice, new BigDecimal("108.00"))));

        Expense corrected = expenses.correctExpense(expense.getId(), aliceAdvances("100.00", alice));

        assertTrue(corrected.getOriginal().isEmpty());
        assertEquals(Money.of("100.00", "EUR"), corrected.getTotal());
    }

    @Test
    void anExpenseInAnotherCurrencyNeedsASinglePayerAndNoExactAmounts() {
        assertThrows(IllegalArgumentException.class, () -> expenses.recordExpense(groupId,
                inDollars("10.00", SplitType.EQUAL,
                        new PaymentLine(alice, new BigDecimal("5.00")), new PaymentLine(ben, new BigDecimal("5.00")))));
        assertThrows(IllegalArgumentException.class, () -> expenses.recordExpense(groupId,
                inDollars("10.00", SplitType.EXACT, new PaymentLine(alice, new BigDecimal("10.00")))));
        assertTrue(events.stream(ExpenseRecorded.class).findAny().isEmpty());
    }

    @Test
    void anExpenseInAnUnsupportedCurrencyIsRefused() {
        ExpenseDetails inWon = new ExpenseDetails("Taxi", new BigDecimal("10.00"), "KRW", null,
                List.of(new PaymentLine(alice, new BigDecimal("10.00"))), SplitType.EQUAL,
                List.of(new ParticipantLine(alice, null)));

        assertThrows(IllegalArgumentException.class, () -> expenses.recordExpense(groupId, inWon));
    }

    @Test
    void anExpenseNeedsAnExistingGroup() {
        assertThrows(ExpenseNotFoundException.class,
                () -> expenses.recordExpense(GroupId.of("unknown-group"), aliceAdvances("10.00", alice)));
    }

    @Test
    void previewComputesTheSharesWithoutSavingAnything() {
        var shares = expenses.previewSplit(new BigDecimal("100"), "EUR", SplitType.PERCENTAGE, List.of(
                new ParticipantLine(alice, new BigDecimal("50")),
                new ParticipantLine(ben, new BigDecimal("25")),
                new ParticipantLine(chloe, new BigDecimal("25"))));

        assertEquals(Map.of(alice, Money.of("50.00", "EUR"), ben, Money.of("25.00", "EUR"),
                        chloe, Money.of("25.00", "EUR")),
                shares.stream().collect(java.util.stream.Collectors.toMap(s -> s.member(), s -> s.amount())));
        assertTrue(expenses.listExpenses(groupId).isEmpty());
    }
}
