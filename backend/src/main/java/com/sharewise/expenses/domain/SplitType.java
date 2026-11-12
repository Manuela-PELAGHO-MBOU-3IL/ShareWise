package com.sharewise.expenses.domain;

/** The four ways of splitting an expense between its participants. */
public enum SplitType {
    /** Everyone pays the same part. */
    EQUAL,
    /** Each participant gets an exact amount; the amounts add up to the total. */
    EXACT,
    /** Each participant gets a percentage; the percentages add up to 100. */
    PERCENTAGE,
    /** Each participant gets a number of parts (e.g. 2 for a couple, 1 for a single person). */
    WEIGHTED
}
