package com.sharewise.expenses.domain;

import com.sharewise.shared.MemberId;
import com.sharewise.shared.Money;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Everyone pays the same part. Leftover cents go to the first participants:
 * 100.00 for 3 people gives 33.34 + 33.33 + 33.33.
 */
public final class EqualSplit implements SplitMethod {

    private final Set<MemberId> participants;

    public EqualSplit(List<MemberId> participants) {
        SplitMethod.requireParticipants(participants);
        Set<MemberId> unique = new LinkedHashSet<>(participants);
        if (unique.size() != participants.size()) {
            throw new IllegalArgumentException("A participant appears twice");
        }
        this.participants = Collections.unmodifiableSet(unique);
    }

    @Override
    public SplitType type() {
        return SplitType.EQUAL;
    }

    @Override
    public Set<MemberId> participants() {
        return participants;
    }

    @Override
    public Map<MemberId, BigDecimal> values() {
        return Map.of();
    }

    @Override
    public List<Share> computeShares(Money total) {
        List<Money> parts = total.allocate(participants.size());
        List<Share> shares = new ArrayList<>();
        int i = 0;
        for (MemberId member : participants) {
            shares.add(new Share(member, parts.get(i++)));
        }
        return shares;
    }
}
