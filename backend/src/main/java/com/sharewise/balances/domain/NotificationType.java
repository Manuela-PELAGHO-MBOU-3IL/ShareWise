package com.sharewise.balances.domain;

/** What happened, from the point of view of the member who receives the notification. */
public enum NotificationType {
    CASH_DECLARED,    // to the creditor: "X says they paid you in cash, please confirm"
    CASH_CONFIRMED,   // to the debtor: "X confirmed they received your cash"
    CASH_REJECTED,    // to the debtor: "X says they did not receive your cash"
    CARD_PAID,        // to the creditor: "X paid you by card"
    EXPENSE_ADDED,    // to each member concerned: "your balance changed"
    EXPENSE_UPDATED   // same, after an expense was corrected
}
