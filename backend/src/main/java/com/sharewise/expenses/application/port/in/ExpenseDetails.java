package com.sharewise.expenses.application.port.in;

import com.sharewise.expenses.domain.SplitType;
import com.sharewise.shared.MemberId;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * What the user enters to record or correct an expense.
 *
 * @param currency     optional: the currency the amount is entered in; defaults to the currency of the group.
 *                     Another currency is converted into the group currency (single payer, no exact amounts)
 * @param date         optional: defaults to today
 * @param participants for EQUAL only the members count; for the other methods,
 *                     value is the exact amount, the percentage or the weight
 */
public record ExpenseDetails(
        String description,
        BigDecimal amount,
        String currency,
        LocalDate date,
        List<PaymentLine> payments,
        SplitType splitMethod,
        List<ParticipantLine> participants) {

    public record PaymentLine(MemberId memberId, BigDecimal amount) {
    }

    public record ParticipantLine(MemberId memberId, BigDecimal value) {
    }
}
